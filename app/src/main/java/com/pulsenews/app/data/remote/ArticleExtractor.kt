package com.pulsenews.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URI
import kotlin.math.max

data class ExtractedArticle(
    val fullText: String,
    val heroImageUrl: String?,
    val author: String?,
    val readTimeMinutes: Int,
    val mediaVideoUrl: String? = null
)

/**
 * Readability-style full-article HTML extractor designed for in-app distraction-free reading.
 * Combines DOM container scoring, boilerplate stripping, structured block formatting
 * (headings, blockquotes, lists, inline images), restrained video detection, and JSON-LD fallback.
 */
class ArticleExtractor(
    private val client: OkHttpClient = RssNetworkService.defaultOkHttpClient()
) {
    companion object {
        private const val READER_UA = "Folio/15.0 (Android; RSS Reader)"

        private val UNLIKELY_PATTERN = Regex(
            "combx|comment|community|disqus|extra|foot|header|menu|remark|rss|shoutbox|sidebar|sponsor|ad-break|agegate|pagination|pager|popup|newsletter|promo|related|social|share|cookie|consent|breadcrumb|tag-list|links-block|sign-in|subscribe|paywall|outbrain|taboola",
            RegexOption.IGNORE_CASE
        )

        private val POSITIVE_PATTERN = Regex(
            "article|body|content|entry|hentry|h-entry|main|page|post|text|blog|story|narrative|editorial",
            RegexOption.IGNORE_CASE
        )

        // Preserve copyright notices and publisher/photo attributions; strip only navigation/promo clutter
        private val BOILERPLATE_SENTENCE_PATTERN = Regex(
            "^(sign up for|subscribe to|follow us on|read more:|also read:|watch:|listen:|advertisement|share this article|more on this story|published\\s*[-–—:]|updated\\s*[-–—:])",
            RegexOption.IGNORE_CASE
        )
    }

    suspend fun extractFromUrl(articleUrl: String): ExtractedArticle? = withContext(Dispatchers.IO) {
        if (!UrlSecurity.isSafeNetworkTarget(articleUrl)) return@withContext null
        runCatching {
            val request = Request.Builder()
                .url(articleUrl)
                .header("User-Agent", READER_UA)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val finalUrl = response.request.url.toString()
                if (!UrlSecurity.isSafeNetworkTarget(finalUrl)) return@withContext null
                val html = UrlSecurity.readBoundedString(response.body, UrlSecurity.MAX_ARTICLE_BYTES)
                if (html.length < 200) return@withContext null
                extractFromHtml(html, finalUrl)
            }
        }.getOrNull()
    }

    fun extractFromHtml(html: String, baseUrl: String): ExtractedArticle? {
        val doc = Jsoup.parse(html, baseUrl)

        val jsonLd = extractJsonLdInfo(doc)
        // Respect publisher paywalls: never extract or bypass subscriber-only content
        if (jsonLd.isPaywalled) return null

        val heroImage = extractHeroImage(doc, baseUrl)
        val embeddedVideo = extractEmbeddedVideoUrl(doc, baseUrl)
        val author = extractAuthor(doc) ?: jsonLd.author

        // Clone before mutating DOM so metadata extraction stays intact
        val cleanDoc = doc.clone()
        stripNoiseElements(cleanDoc)

        val domText = extractBestDomContent(cleanDoc, baseUrl, heroImage)
        val jsonLdBody = jsonLd.articleBody

        val chosenBody = when {
            domText.length >= 260 && domText.length >= (jsonLdBody?.length ?: 0) * 0.65 -> domText
            !jsonLdBody.isNullOrBlank() && jsonLdBody.length > domText.length -> formatPlainBodyToParagraphs(jsonLdBody)
            domText.isNotBlank() -> domText
            else -> return null
        }

        val cleaned = chosenBody.trim()
        if (cleaned.length < 80) return null

        val plainWordText = cleaned
            .lines()
            .filterNot { it.startsWith("[IMG]") }
            .joinToString(" ")
        val readMinutes = RssParser.estimateReadTimeMinutes(plainWordText)

        return ExtractedArticle(
            fullText = cleaned,
            heroImageUrl = heroImage,
            author = author?.takeIf { it.isNotBlank() },
            readTimeMinutes = max(1, readMinutes),
            mediaVideoUrl = embeddedVideo
        )
    }

    /**
     * Detects YouTube, Vimeo, og:video, or HTML5 <video> links without auto-loading any media players.
     */
    private fun extractEmbeddedVideoUrl(doc: Document, baseUrl: String): String? {
        val ogVideo = doc.selectFirst("meta[property=og:video:secure_url], meta[property=og:video:url], meta[property=og:video]")
            ?.attr("content")?.trim()
        if (!ogVideo.isNullOrBlank()) {
            val resolved = resolveUrl(baseUrl, ogVideo)
            if (UrlSecurity.isSafeExternalWebUrl(resolved)) return resolved
        }

        for (iframe in doc.select("iframe[src], iframe[data-src]")) {
            val src = iframe.attr("src").ifBlank { iframe.attr("data-src") }.trim()
            if (src.isBlank()) continue
            val lower = src.lowercase()
            if (lower.contains("youtube.com/embed/") || lower.contains("youtube-nocookie.com/embed/") || lower.contains("player.vimeo.com/video/")) {
                val resolved = resolveUrl(baseUrl, src)
                val normalized = when {
                    resolved.contains("youtube.com/embed/") || resolved.contains("youtube-nocookie.com/embed/") -> {
                        val id = resolved.substringAfter("/embed/").substringBefore("?").substringBefore("/")
                        if (id.isNotBlank()) "https://www.youtube.com/watch?v=$id" else resolved
                    }
                    resolved.contains("player.vimeo.com/video/") -> {
                        val id = resolved.substringAfter("/video/").substringBefore("?").substringBefore("/")
                        if (id.isNotBlank()) "https://vimeo.com/$id" else resolved
                    }
                    else -> resolved
                }
                if (UrlSecurity.isSafeExternalWebUrl(normalized)) return normalized
            }
        }

        val videoSrc = doc.selectFirst("article video[src], article video source[src], main video source[src]")
            ?.attr("src")?.trim()
        if (!videoSrc.isNullOrBlank()) {
            val resolved = resolveUrl(baseUrl, videoSrc)
            if (UrlSecurity.isSafeExternalWebUrl(resolved)) return resolved
        }
        return null
    }

    private fun stripNoiseElements(doc: Document) {
        doc.select(
            "script, style, noscript, iframe, svg, canvas, form, button, input, select, textarea, nav, footer, aside, dialog, figcaption, [aria-hidden=true], [hidden], [role=navigation], [role=banner], [role=contentinfo], [role=complementary], [data-component=links-block], [data-component=tag-list], [data-component=related-stories], [data-testid=related-content], .caption, .publish-time, .update-publish-time"
        ).remove()

        // Remove elements whose class/id strongly indicate ads/nav/related widgets (while protecting main/article)
        val toRemove = mutableListOf<Element>()
        for (el in doc.allElements) {
            val tag = el.tagName().lowercase()
            if (tag in setOf("html", "body", "main", "article")) continue
            val sig = "${el.className()} ${el.id()}"
            if (sig.isNotBlank() && UNLIKELY_PATTERN.containsMatchIn(sig) && !POSITIVE_PATTERN.containsMatchIn(sig)) {
                toRemove.add(el)
            }
        }
        toRemove.forEach { it.remove() }
    }

    private fun extractBestDomContent(doc: Document, baseUrl: String, heroImage: String?): String {
        // Check high-confidence explicit article containers first
        val explicitSelectors = listOf(
            "[itemprop=articleBody]",
            "article",
            "[role=main]",
            "main"
        )

        val candidates = linkedSetOf<Element>()
        for (sel in explicitSelectors) {
            doc.select(sel).forEach { candidates.add(it) }
        }
        // Also score all parents of substantial <p> elements (classic Readability heuristic)
        for (p in doc.select("p")) {
            val text = p.text().trim()
            if (text.length >= 45) {
                p.parent()?.let { candidates.add(it) }
                p.parent()?.parent()?.let { candidates.add(it) }
            }
        }

        var bestElement: Element? = null
        var bestScore = 0.0

        for (candidate in candidates) {
            val score = scoreCandidate(candidate)
            if (score > bestScore) {
                bestScore = score
                bestElement = candidate
            }
        }

        val target = bestElement ?: doc.body() ?: return ""
        return renderStructuredReaderBlocks(target, baseUrl, heroImage)
    }

    private fun scoreCandidate(element: Element): Double {
        val paragraphs = element.select("p")
        if (paragraphs.isEmpty()) return 0.0

        var score = 0.0
        val tag = element.tagName().lowercase()
        if (tag == "article") score += 40.0
        if (tag == "main") score += 20.0
        val sig = "${element.className()} ${element.id()}"
        if (POSITIVE_PATTERN.containsMatchIn(sig)) score += 25.0
        if (UNLIKELY_PATTERN.containsMatchIn(sig)) score -= 35.0

        var totalTextLen = 0
        var goodParagraphs = 0
        for (p in paragraphs) {
            val text = p.text().trim()
            if (text.length < 30) continue
            if (BOILERPLATE_SENTENCE_PATTERN.containsMatchIn(text)) continue
            goodParagraphs++
            totalTextLen += text.length
            score += 12.0 + (text.length / 25.0).coerceAtMost(35.0) + text.count { it == ',' } * 2.5
        }
        if (goodParagraphs == 0) return 0.0

        val linkTextLen = element.select("a").sumOf { it.text().length }
        val linkDensity = if (totalTextLen > 0) linkTextLen.toDouble() / totalTextLen.toDouble() else 1.0
        score *= (1.0 - linkDensity.coerceIn(0.0, 0.85))
        return score
    }

    private fun renderStructuredReaderBlocks(root: Element, baseUrl: String, heroImage: String?): String {
        val blocks = mutableListOf<String>()
        val seenText = mutableSetOf<String>()
        val seenImages = mutableSetOf<String>()
        heroImage?.let { seenImages.add(it.substringBefore('?')) }

        val elements = root.select("h2, h3, h4, p, blockquote, li, figure img, img")
        for (el in elements) {
            when (el.tagName().lowercase()) {
                "img" -> {
                    val rawSrc = el.attr("src").ifBlank { el.attr("data-src") }.trim()
                    val resolved = resolveUrl(baseUrl, rawSrc)
                    if (isUsefulContentImage(el, resolved)) {
                        val key = resolved.substringBefore('?')
                        if (seenImages.add(key)) {
                            blocks.add("[IMG]$resolved")
                        }
                    }
                }
                "h2", "h3", "h4" -> {
                    val text = el.text().replace(Regex("\\s+"), " ").trim()
                    if (text.length in 6..140 && !BOILERPLATE_SENTENCE_PATTERN.containsMatchIn(text)) {
                        if (seenText.add(text)) {
                            blocks.add("## $text")
                        }
                    }
                }
                "blockquote" -> {
                    val text = el.text().replace(Regex("\\s+"), " ").trim()
                    if (text.length >= 20 && seenText.add(text)) {
                        blocks.add("> $text")
                    }
                }
                "li" -> {
                    // Avoid nav lists with mostly links
                    if (el.parents().any { it.tagName().equals("blockquote", true) }) continue
                    val text = el.text().replace(Regex("\\s+"), " ").trim()
                    val linkLen = el.select("a").sumOf { it.text().length }
                    if (text.length >= 25 && linkLen < text.length * 0.7 && !BOILERPLATE_SENTENCE_PATTERN.containsMatchIn(text)) {
                        if (seenText.add(text)) {
                            blocks.add("• $text")
                        }
                    }
                }
                "p" -> {
                    if (el.parents().any { it.tagName().equals("blockquote", true) || it.tagName().equals("li", true) }) {
                        continue
                    }
                    val text = el.text().replace(Regex("\\s+"), " ").trim()
                    if (text.length < 25) continue
                    if (BOILERPLATE_SENTENCE_PATTERN.containsMatchIn(text)) continue
                    val linkLen = el.select("a").sumOf { it.text().length }
                    if (text.length < 80 && linkLen > text.length * 0.75) continue
                    if (seenText.add(text)) {
                        blocks.add(text)
                    }
                }
            }
        }

        // Remove trailing standalone headings with no paragraph underneath
        while (blocks.isNotEmpty() && blocks.last().startsWith("## ")) {
            blocks.removeAt(blocks.lastIndex)
        }
        return blocks.joinToString("\n\n")
    }

    private fun isUsefulContentImage(img: Element, url: String): Boolean {
        if (url.isBlank() || !url.startsWith("http", ignoreCase = true)) return false
        val lower = url.lowercase()
        if (lower.endsWith(".svg") || lower.contains("sprite") || lower.contains("logo") ||
            lower.contains("avatar") || lower.contains("icon") || lower.contains("pixel") ||
            lower.contains("1x1") || lower.contains("doubleclick")
        ) return false
        val w = img.attr("width").toIntOrNull()
        val h = img.attr("height").toIntOrNull()
        if ((w != null && w < 180) || (h != null && h < 120)) return false
        return true
    }

    private fun extractHeroImage(doc: Document, baseUrl: String): String? {
        val candidates = listOfNotNull(
            doc.selectFirst("meta[property=og:image]")?.attr("content"),
            doc.selectFirst("meta[name=twitter:image]")?.attr("content"),
            doc.selectFirst("meta[property=og:image:secure_url]")?.attr("content"),
            doc.selectFirst("link[rel=image_src]")?.attr("href")
        )
        for (c in candidates) {
            val resolved = resolveUrl(baseUrl, c)
            if (resolved.startsWith("http", true)) return resolved
        }
        return null
    }

    private fun extractAuthor(doc: Document): String? {
        val meta = doc.selectFirst("meta[name=author]")?.attr("content")
            ?: doc.selectFirst("meta[property=article:author]")?.attr("content")
            ?: doc.selectFirst("meta[name=byl]")?.attr("content")
            ?: doc.selectFirst("[rel=author]")?.text()
        return meta?.trim()?.removePrefix("By ")?.removePrefix("by ")
            ?.takeIf { it.length in 2..80 && !it.startsWith("http", true) }
    }

    private data class JsonLdInfo(
        val articleBody: String?,
        val author: String?,
        val isPaywalled: Boolean = false
    )

    private fun extractJsonLdInfo(doc: Document): JsonLdInfo {
        var bestBody: String? = null
        var foundAuthor: String? = null
        var isPaywalled = false
        for (script in doc.select("script[type=application/ld+json]")) {
            val raw = script.data().trim()
            if (raw.isBlank()) continue
            runCatching {
                val objects = mutableListOf<JSONObject>()
                if (raw.startsWith("[")) {
                    val arr = JSONArray(raw)
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let(objects::add)
                } else {
                    val root = JSONObject(raw)
                    objects.add(root)
                    val graph = root.optJSONArray("@graph")
                    if (graph != null) {
                        for (i in 0 until graph.length()) graph.optJSONObject(i)?.let(objects::add)
                    }
                }
                for (obj in objects) {
                    if (isMarkedPaywalled(obj.opt("isAccessibleForFree"))) {
                        isPaywalled = true
                    }
                    val hasPart = obj.opt("hasPart")
                    when (hasPart) {
                        is JSONObject -> if (isMarkedPaywalled(hasPart.opt("isAccessibleForFree"))) isPaywalled = true
                        is JSONArray -> {
                            for (i in 0 until hasPart.length()) {
                                val part = hasPart.optJSONObject(i)
                                if (part != null && isMarkedPaywalled(part.opt("isAccessibleForFree"))) {
                                    isPaywalled = true
                                }
                            }
                        }
                    }
                    val body = obj.optString("articleBody", "").trim()
                    if (body.length > (bestBody?.length ?: 0)) {
                        bestBody = body
                    }
                    if (foundAuthor == null) {
                        foundAuthor = parseJsonLdAuthor(obj.opt("author"))
                    }
                }
            }
        }
        return JsonLdInfo(bestBody, foundAuthor, isPaywalled)
    }

    private fun isMarkedPaywalled(value: Any?): Boolean {
        return when (value) {
            is Boolean -> !value
            is String -> value.trim().equals("false", ignoreCase = true)
            else -> false
        }
    }

    private fun parseJsonLdAuthor(rawAuthor: Any?): String? {
        return when (rawAuthor) {
            is String -> rawAuthor.trim().takeIf { it.isNotBlank() && !it.startsWith("http", true) }
            is JSONObject -> rawAuthor.optString("name", "").trim().takeIf { it.isNotBlank() }
            is JSONArray -> (0 until rawAuthor.length()).firstNotNullOfOrNull { idx ->
                parseJsonLdAuthor(rawAuthor.opt(idx))
            }
            else -> null
        }
    }

    private fun formatPlainBodyToParagraphs(raw: String): String {
        val cleaned = Jsoup.parse(raw).text().replace(Regex("\\s+"), " ").trim()
        if (cleaned.contains("\n\n")) return cleaned
        // Break long wall-of-text JSON-LD bodies into clean 3-sentence editorial paragraphs
        val sentences = cleaned.split(Regex("(?<=[.!?])\\s+"))
        return sentences.chunked(3).joinToString("\n\n") { it.joinToString(" ") }
    }

    private fun resolveUrl(baseUrl: String, url: String): String {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) return trimmed
        if (trimmed.startsWith("//")) return "https:$trimmed"
        return runCatching { URI(baseUrl).resolve(trimmed).toString() }.getOrDefault(trimmed)
    }
}
