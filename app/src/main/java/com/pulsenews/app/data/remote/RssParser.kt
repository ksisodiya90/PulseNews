package com.pulsenews.app.data.remote

import com.pulsenews.app.domain.model.ParsedArticle
import com.pulsenews.app.domain.model.ParsedFeed
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.net.URI
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale
import kotlin.math.max

/**
 * Production-grade RSS 2.0, RSS 1.0 (RDF), and Atom 1.0 parser built on Jsoup's forgiving XML parser.
 * Gracefully handles malformed entities, CDATA sections, mixed namespaces, and HTML descriptions.
 */
object RssParser {

    private val rfcDateFormatters: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.RFC_1123_DATE_TIME,
        DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern("EEE, dd MMM yyyy HH:mm:ss zzz")
            .toFormatter(Locale.ENGLISH),
        DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern("EEE, d MMM yyyy HH:mm:ss Z")
            .toFormatter(Locale.ENGLISH),
        DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern("EEE, d MMM yyyy HH:mm:ss zzz")
            .toFormatter(Locale.ENGLISH),
        DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern("dd MMM yyyy HH:mm:ss Z")
            .toFormatter(Locale.ENGLISH),
        DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern("yyyy-MM-dd HH:mm:ss")
            .toFormatter(Locale.ENGLISH)
    )

    fun parse(xml: String, feedUrl: String): ParsedFeed? {
        val trimmed = xml.trim()
        if (trimmed.isEmpty()) return null

        // Open standard: JSON Feed 1.0 / 1.1 (https://jsonfeed.org/version/1.1)
        if (trimmed.startsWith("{")) {
            val jsonFeed = parseJsonFeed(trimmed, feedUrl)
            if (jsonFeed != null) return jsonFeed
        }

        val doc = Jsoup.parse(trimmed, feedUrl, Parser.xmlParser())

        val isAtom = doc.selectFirst("feed") != null && doc.selectFirst("rss") == null
        val isRss = doc.selectFirst("rss") != null || doc.selectFirst("channel") != null
        val isRdf = doc.selectFirst("rdf\\:RDF, RDF") != null

        return when {
            isAtom -> parseAtom(doc, feedUrl)
            isRss || isRdf -> parseRss(doc, feedUrl)
            else -> null
        }
    }

    private fun parseJsonFeed(jsonText: String, feedUrl: String): ParsedFeed? {
        return runCatching {
            val root = org.json.JSONObject(jsonText)
            val version = root.optString("version", "")
            val items = root.optJSONArray("items") ?: return null
            if (!version.contains("jsonfeed.org", ignoreCase = true) && items.length() == 0) {
                return null
            }
            val title = cleanPlainText(root.optString("title", "")).ifBlank { hostLabel(feedUrl) }
            val description = cleanPlainText(root.optString("description", ""))
            val siteUrl = root.optString("home_page_url", "").ifBlank { extractOrigin(feedUrl) }
            val iconUrl = root.optString("icon", "").ifBlank {
                root.optString("favicon", "").ifBlank { faviconUrl(siteUrl.ifBlank { feedUrl }).orEmpty() }
            }.takeIf { it.isNotBlank() }

            val articles = mutableListOf<ParsedArticle>()
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val itemTitle = cleanPlainText(obj.optString("title", ""))
                val itemUrl = resolveUrl(siteUrl.ifBlank { feedUrl }, obj.optString("url", obj.optString("external_url", "")))
                if (itemTitle.isBlank() && itemUrl.isBlank()) continue

                val contentHtml = obj.optString("content_html", "")
                val contentTextRaw = obj.optString("content_text", "")
                val summaryRaw = obj.optString("summary", "")

                val bodyText = when {
                    contentHtml.isNotBlank() -> extractReadableParagraphs(contentHtml)
                    contentTextRaw.isNotBlank() -> contentTextRaw.trim()
                    summaryRaw.isNotBlank() -> cleanPlainText(summaryRaw)
                    else -> ""
                }
                val summary = when {
                    summaryRaw.isNotBlank() -> buildSummary(cleanPlainText(summaryRaw))
                    bodyText.isNotBlank() -> buildSummary(bodyText)
                    else -> itemTitle
                }
                val image = obj.optString("image", "").ifBlank {
                    obj.optString("banner_image", "")
                }.takeIf { it.isNotBlank() }?.let { resolveUrl(siteUrl.ifBlank { feedUrl }, it) }

                val author = obj.optJSONArray("authors")?.optJSONObject(0)?.optString("name", "")
                    ?.takeIf { it.isNotBlank() }
                    ?: obj.optJSONObject("author")?.optString("name", "")?.takeIf { it.isNotBlank() }

                val publishedStr = obj.optString("date_published", obj.optString("date_modified", ""))
                val publishedAt = parseDateMillis(publishedStr)
                val guid = obj.optString("id", "").ifBlank { itemUrl.ifBlank { "$feedUrl#$itemTitle" } }

                articles.add(
                    ParsedArticle(
                        guid = guid,
                        title = itemTitle.ifBlank { summary.take(90) },
                        link = itemUrl,
                        summary = summary,
                        contentText = bodyText.ifBlank { summary },
                        author = author,
                        imageUrl = image,
                        publishedAt = publishedAt,
                        readTimeMinutes = estimateReadTimeMinutes(bodyText.ifBlank { summary })
                    )
                )
            }
            ParsedFeed(
                title = title,
                description = description,
                siteUrl = siteUrl,
                iconUrl = iconUrl,
                articles = articles
            )
        }.getOrNull()
    }

    private fun parseRss(doc: Document, feedUrl: String): ParsedFeed {
        val channel = doc.selectFirst("channel") ?: doc
        val feedTitle = channel.directChildText("title").ifBlank { hostLabel(feedUrl) }
        val feedDescription = cleanPlainText(channel.directChildText("description"))
        val siteUrl = channel.directChildText("link").ifBlank { extractOrigin(feedUrl) }
        val channelImage = channel.selectFirst("image > url")?.text()?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: channel.selectFirst("itunes\\:image")?.attr("href")?.trim()?.takeIf { it.isNotBlank() }
            ?: faviconUrl(siteUrl.ifBlank { feedUrl })

        val itemElements = doc.select("item")
        val articles = itemElements.mapNotNull { item ->
            parseRssItem(item, siteUrl.ifBlank { feedUrl })
        }

        return ParsedFeed(
            title = feedTitle,
            description = feedDescription,
            siteUrl = siteUrl,
            iconUrl = channelImage,
            articles = articles
        )
    }

    private fun parseRssItem(item: Element, baseUrl: String): ParsedArticle? {
        val title = cleanPlainText(item.directChildText("title"))
        val link = item.directChildText("link").ifBlank {
            item.selectFirst("guid[isPermaLink=true]")?.text()?.trim().orEmpty()
        }.let { resolveUrl(baseUrl, it) }

        if (title.isBlank() && link.isBlank()) return null

        val rawDescription = item.directChildText("description")
        val rawEncoded = item.selectFirst("content\\:encoded, encoded")?.text().orEmpty()
        val richHtml = if (rawEncoded.length >= rawDescription.length) rawEncoded else rawDescription

        val contentText = extractReadableParagraphs(richHtml).ifBlank {
            cleanPlainText(rawDescription)
        }
        val summary = buildSummary(
            cleanPlainText(rawDescription).ifBlank { contentText }
        )

        val author = item.selectFirst("dc\\:creator, creator")?.text()?.trim()?.takeIf { it.isNotBlank() }
            ?: item.directChildText("author").takeIf { it.isNotBlank() }

        val pubDateRaw = item.directChildText("pubDate")
            .ifBlank { item.selectFirst("dc\\:date, date")?.text()?.trim().orEmpty() }
        val publishedAt = parseDateMillis(pubDateRaw)

        val imageUrl = extractImageUrl(item, richHtml, rawDescription, baseUrl)
        val guid = item.directChildText("guid").ifBlank {
            link.ifBlank { "${baseUrl}#${title.hashCode()}" }
        }

        return ParsedArticle(
            guid = guid,
            title = title.ifBlank { "Untitled story" },
            link = link,
            summary = summary,
            contentText = contentText,
            author = author?.let { cleanPlainText(it) },
            imageUrl = imageUrl,
            publishedAt = publishedAt,
            readTimeMinutes = estimateReadTimeMinutes(contentText.ifBlank { summary })
        )
    }

    private fun parseAtom(doc: Document, feedUrl: String): ParsedFeed {
        val feed = doc.selectFirst("feed") ?: doc
        val feedTitle = cleanPlainText(feed.directChildText("title")).ifBlank { hostLabel(feedUrl) }
        val feedSubtitle = cleanPlainText(feed.directChildText("subtitle"))
        val siteUrl = feed.children()
            .firstOrNull { it.tagName() == "link" && (it.attr("rel").isBlank() || it.attr("rel") == "alternate") }
            ?.attr("href")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: extractOrigin(feedUrl)

        val iconUrl = feed.directChildText("icon").takeIf { it.isNotBlank() }
            ?: feed.directChildText("logo").takeIf { it.isNotBlank() }
            ?: faviconUrl(siteUrl.ifBlank { feedUrl })

        val entries = feed.select("entry")
        val articles = entries.mapNotNull { entry ->
            parseAtomEntry(entry, siteUrl.ifBlank { feedUrl })
        }

        return ParsedFeed(
            title = feedTitle,
            description = feedSubtitle,
            siteUrl = siteUrl,
            iconUrl = iconUrl,
            articles = articles
        )
    }

    private fun parseAtomEntry(entry: Element, baseUrl: String): ParsedArticle? {
        val title = cleanPlainText(entry.directChildText("title"))
        val link = entry.children()
            .firstOrNull { it.tagName() == "link" && (it.attr("rel").isBlank() || it.attr("rel") == "alternate") }
            ?.attr("href")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: entry.selectFirst("link")?.attr("href")?.trim().orEmpty()
        val resolvedLink = resolveUrl(baseUrl, link)

        if (title.isBlank() && resolvedLink.isBlank()) return null

        val rawSummary = entry.directChildText("summary")
        val rawContent = entry.directChildText("content")
        val richHtml = if (rawContent.length >= rawSummary.length) rawContent else rawSummary

        val contentText = extractReadableParagraphs(richHtml).ifBlank {
            cleanPlainText(rawSummary)
        }
        val summary = buildSummary(
            cleanPlainText(rawSummary).ifBlank { contentText }
        )

        val author = entry.selectFirst("author > name")?.text()?.trim()?.takeIf { it.isNotBlank() }
            ?: entry.selectFirst("author")?.text()?.trim()?.takeIf { it.isNotBlank() }

        val dateRaw = entry.directChildText("published")
            .ifBlank { entry.directChildText("updated") }
        val publishedAt = parseDateMillis(dateRaw)

        val imageUrl = extractImageUrl(entry, richHtml, rawSummary, baseUrl)
        val guid = entry.directChildText("id").ifBlank {
            resolvedLink.ifBlank { "${baseUrl}#${title.hashCode()}" }
        }

        return ParsedArticle(
            guid = guid,
            title = title.ifBlank { "Untitled story" },
            link = resolvedLink,
            summary = summary,
            contentText = contentText,
            author = author?.let { cleanPlainText(it) },
            imageUrl = imageUrl,
            publishedAt = publishedAt,
            readTimeMinutes = estimateReadTimeMinutes(contentText.ifBlank { summary })
        )
    }

    /**
     * Auto-discovers RSS/Atom feed links embedded inside an HTML page's <head>.
     */
    fun discoverFeedLinksFromHtml(html: String, pageUrl: String): List<Pair<String, String>> {
        val doc = Jsoup.parse(html, pageUrl)
        val links = doc.select(
            "link[rel~=alternate][type*=rss], link[rel~=alternate][type*=atom], link[rel~=alternate][type*=xml], link[rel~=alternate][type*=json]"
        )
        val results = mutableListOf<Pair<String, String>>()
        val seen = mutableSetOf<String>()
        for (el in links) {
            val href = el.absUrl("href").ifBlank { resolveUrl(pageUrl, el.attr("href")) }
            if (href.isNotBlank() && seen.add(href)) {
                val title = el.attr("title").trim().ifBlank { doc.title().trim().ifBlank { hostLabel(pageUrl) } }
                results.add(title to href)
            }
        }
        return results
    }

    private fun extractImageUrl(
        item: Element,
        primaryHtml: String,
        secondaryHtml: String,
        baseUrl: String
    ): String? {
        // 1. media:content / media:thumbnail
        val mediaContent = item.select("media\\:content, content")
            .firstOrNull { el ->
                val url = el.attr("url")
                val medium = el.attr("medium")
                val type = el.attr("type")
                url.isNotBlank() && (medium.equals("image", true) || type.startsWith("image/", true) || looksLikeImageUrl(url))
            }?.attr("url")
        if (!mediaContent.isNullOrBlank()) return resolveUrl(baseUrl, mediaContent)

        val mediaThumb = item.selectFirst("media\\:thumbnail, thumbnail")?.attr("url")
        if (!mediaThumb.isNullOrBlank()) return resolveUrl(baseUrl, mediaThumb)

        // 2. RSS enclosure
        val enclosure = item.select("enclosure")
            .firstOrNull { el ->
                val type = el.attr("type")
                val url = el.attr("url")
                url.isNotBlank() && (type.startsWith("image/", true) || looksLikeImageUrl(url))
            }?.attr("url")
        if (!enclosure.isNullOrBlank()) return resolveUrl(baseUrl, enclosure)

        // 3. Atom link rel="enclosure"
        val atomEnclosure = item.select("link[rel=enclosure]")
            .firstOrNull { el ->
                val type = el.attr("type")
                val href = el.attr("href")
                href.isNotBlank() && (type.startsWith("image/", true) || looksLikeImageUrl(href))
            }?.attr("href")
        if (!atomEnclosure.isNullOrBlank()) return resolveUrl(baseUrl, atomEnclosure)

        // 4. First valid <img> inside HTML content/description (ignoring 1x1 tracking pixels)
        val combinedHtml = "$primaryHtml\n$secondaryHtml"
        if (combinedHtml.contains("<img", ignoreCase = true)) {
            val htmlDoc = Jsoup.parseBodyFragment(combinedHtml, baseUrl)
            for (img in htmlDoc.select("img")) {
                val src = img.attr("src").ifBlank { img.attr("data-src") }.trim()
                if (src.isBlank() || src.startsWith("data:", ignoreCase = true)) continue
                val width = img.attr("width").toIntOrNull()
                val height = img.attr("height").toIntOrNull()
                if ((width != null && width <= 5) || (height != null && height <= 5)) continue
                if (src.contains("feedburner", ignoreCase = true) || src.contains("pixel", ignoreCase = true)) continue
                return resolveUrl(baseUrl, src)
            }
        }
        return null
    }

    private fun looksLikeImageUrl(url: String): Boolean {
        val lower = url.substringBefore('?').lowercase(Locale.ENGLISH)
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
            lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".gif")
    }

    fun cleanPlainText(raw: String): String {
        if (raw.isBlank()) return ""
        return Jsoup.parse(raw).text()
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun extractReadableParagraphs(rawHtml: String): String {
        if (rawHtml.isBlank()) return ""
        val doc = Jsoup.parseBodyFragment(rawHtml)
        doc.select("script, style, noscript, iframe, form, nav").remove()
        val blocks = doc.select("p, h1, h2, h3, h4, li, blockquote")
        val paragraphs = if (blocks.isNotEmpty()) {
            blocks.mapNotNull { el ->
                val text = el.text().replace(Regex("\\s+"), " ").trim()
                if (text.length >= 2) {
                    if (el.tagName() == "li") "• $text" else text
                } else null
            }.distinct()
        } else {
            val text = doc.text().replace(Regex("\\s+"), " ").trim()
            if (text.isNotBlank()) listOf(text) else emptyList()
        }
        return paragraphs.joinToString("\n\n")
    }

    private fun buildSummary(text: String, maxLen: Int = 220): String {
        val compact = text.replace(Regex("\\s+"), " ").trim()
        if (compact.length <= maxLen) return compact
        val cut = compact.take(maxLen)
        val lastSpace = cut.lastIndexOf(' ')
        return (if (lastSpace > 120) cut.substring(0, lastSpace) else cut).trimEnd('.', ',', ';') + "…"
    }

    fun parseDateMillis(raw: String): Long {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return System.currentTimeMillis()

        // Try ISO-8601 / RFC 3339 first
        runCatching { return Instant.parse(cleaned).toEpochMilli() }
        runCatching { return OffsetDateTime.parse(cleaned).toInstant().toEpochMilli() }
        runCatching { return ZonedDateTime.parse(cleaned).toInstant().toEpochMilli() }

        // Try RFC 822 / RFC 1123 variants
        for (formatter in rfcDateFormatters) {
            runCatching {
                return ZonedDateTime.parse(cleaned, formatter).toInstant().toEpochMilli()
            }
            runCatching {
                return LocalDateTime.parse(cleaned, formatter).toInstant(ZoneOffset.UTC).toEpochMilli()
            }
        }

        // Date-only ISO fallback (yyyy-MM-dd)
        runCatching {
            return LocalDate.parse(cleaned.take(10)).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        }

        return System.currentTimeMillis()
    }

    fun estimateReadTimeMinutes(text: String): Int {
        val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
        return max(1, (words + 180) / 200)
    }

    fun faviconUrl(url: String): String? {
        val host = runCatching { URI(url).host }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
        return "https://www.google.com/s2/favicons?sz=128&domain=$host"
    }

    fun hostLabel(url: String): String {
        val host = runCatching { URI(url).host }.getOrNull().orEmpty()
        return host.removePrefix("www.").ifBlank { url }
    }

    private fun extractOrigin(url: String): String {
        return runCatching {
            val uri = URI(url)
            if (uri.scheme != null && uri.host != null) "${uri.scheme}://${uri.host}" else url
        }.getOrDefault(url)
    }

    private fun resolveUrl(baseUrl: String, relativeOrAbsolute: String): String {
        val trimmed = relativeOrAbsolute.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) return trimmed
        if (trimmed.startsWith("//")) return "https:$trimmed"
        return runCatching { URI(baseUrl).resolve(trimmed).toString() }.getOrDefault(trimmed)
    }

    private fun Element.directChildText(tagName: String): String {
        return children().firstOrNull { it.tagName().equals(tagName, ignoreCase = true) }?.text()?.trim().orEmpty()
    }
}
