package com.pulsenews.app.data.sync

import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.data.local.RssSourceEntity
import com.pulsenews.app.data.remote.UrlSecurity
import com.pulsenews.app.domain.model.DiscoveredFeed
import com.pulsenews.app.domain.model.MarketWatchItem
import com.pulsenews.app.domain.model.NewsRegion
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.parser.Parser

data class SyncSnapshot(
    val exportedAt: Long,
    val selectedLocalEdition: String,
    val followedTopics: Set<String>,
    val mutedKeywords: Set<String>,
    val marketWatchlist: List<MarketWatchItem>,
    val sources: List<DiscoveredFeed>,
    val savedBookmarks: List<SyncedBookmark>
)

data class SyncedBookmark(
    val title: String,
    val link: String,
    val sourceTitle: String,
    val readingList: String,
    val summary: String
)

/**
 * Privacy-first Cross-Device Sync & Backup engine supporting:
 * 1. Standard OPML 2.0 export & import (compatible with Feedly, Inoreader, NetNewsWire)
 * 2. Complete PulseNews Sync Snapshot JSON (sources, reading lists, bookmarks, topics, mutes, watchlist, local edition)
 */
object PulseSyncManager {

    fun exportOpml(sources: List<RssSourceEntity>): String {
        val grouped = sources.groupBy { it.category.ifBlank { "General" } }
        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<opml version="2.0">""")
            appendLine("  <head>")
            appendLine("    <title>PulseNews Subscriptions</title>")
            appendLine("  </head>")
            appendLine("  <body>")
            grouped.forEach { (category, list) ->
                val safeCat = escapeXml(category)
                appendLine("""    <outline text="$safeCat" title="$safeCat">""")
                list.forEach { src ->
                    val safeTitle = escapeXml(src.title)
                    val safeFeed = escapeXml(src.feedUrl)
                    val safeSite = escapeXml(src.siteUrl)
                    appendLine("""      <outline type="rss" text="$safeTitle" title="$safeTitle" xmlUrl="$safeFeed" htmlUrl="$safeSite"/>""")
                }
                appendLine("    </outline>")
            }
            appendLine("  </body>")
            appendLine("</opml>")
        }
    }

    fun parseOpml(opmlXml: String): List<DiscoveredFeed> {
        if (opmlXml.isBlank()) return emptyList()
        val doc = Jsoup.parse(opmlXml, "", Parser.xmlParser())
        val out = mutableListOf<DiscoveredFeed>()
        val seen = mutableSetOf<String>()

        for (outline in doc.select("outline[xmlUrl]")) {
            val feedUrl = outline.attr("xmlUrl").trim()
            if (!UrlSecurity.isSafeExternalWebUrl(feedUrl)) continue
            val norm = feedUrl.lowercase().trimEnd('/')
            if (!seen.add(norm)) continue

            val title = outline.attr("title").ifBlank { outline.attr("text") }.trim().ifBlank { feedUrl }
            val siteUrl = outline.attr("htmlUrl").trim()
            val parentCat = outline.parent()?.takeIf { it.tagName().equals("outline", true) }
                ?.let { it.attr("title").ifBlank { it.attr("text") }.trim() }
                ?.takeIf { it.isNotBlank() } ?: "Imported"
            val region = if (parentCat.equals("India", true) || feedUrl.contains(".in/", true)) {
                NewsRegion.INDIA
            } else {
                NewsRegion.INTERNATIONAL
            }

            out.add(
                DiscoveredFeed(
                    title = title,
                    feedUrl = feedUrl,
                    siteUrl = siteUrl,
                    description = "Imported via OPML",
                    category = parentCat,
                    region = region
                )
            )
        }
        return out
    }

    fun exportSnapshotJson(
        sources: List<RssSourceEntity>,
        bookmarks: List<ArticleEntity>,
        selectedLocalEdition: String,
        followedTopics: Set<String>,
        mutedKeywords: Set<String>,
        marketWatchlist: List<MarketWatchItem>
    ): String {
        val root = JSONObject()
        root.put("schema", "pulsenews_sync_v1")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("selectedLocalEdition", selectedLocalEdition)
        root.put("followedTopics", JSONArray(followedTopics.toList()))
        root.put("mutedKeywords", JSONArray(mutedKeywords.toList()))

        val watchArr = JSONArray()
        marketWatchlist.forEach { watchArr.put(it.toJson()) }
        root.put("marketWatchlist", watchArr)

        val srcArr = JSONArray()
        sources.forEach { src ->
            srcArr.put(
                JSONObject().apply {
                    put("title", src.title)
                    put("feedUrl", src.feedUrl)
                    put("siteUrl", src.siteUrl)
                    put("description", src.description)
                    put("category", src.category)
                    put("region", src.region)
                    put("cityName", src.cityName ?: JSONObject.NULL)
                }
            )
        }
        root.put("sources", srcArr)

        val bmArr = JSONArray()
        bookmarks.forEach { art ->
            bmArr.put(
                JSONObject().apply {
                    put("title", art.title)
                    put("link", art.link)
                    put("sourceTitle", art.sourceTitle)
                    put("readingList", art.readingList)
                    put("summary", art.summary)
                }
            )
        }
        root.put("savedBookmarks", bmArr)
        return root.toString(2)
    }

    fun parseSnapshotJson(jsonString: String): SyncSnapshot? {
        if (jsonString.isBlank()) return null
        return runCatching {
            val root = JSONObject(jsonString)
            val edition = root.optString("selectedLocalEdition", "Bengaluru").ifBlank { "Bengaluru" }
            val topics = buildSet {
                val arr = root.optJSONArray("followedTopics")
                if (arr != null) for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            val mutes = buildSet {
                val arr = root.optJSONArray("mutedKeywords")
                if (arr != null) for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            val watchlist = buildList {
                val arr = root.optJSONArray("marketWatchlist")
                if (arr != null) for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { MarketWatchItem.fromJson(it) }?.let(::add)
                }
            }
            val sources = buildList {
                val arr = root.optJSONArray("sources")
                if (arr != null) for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val feedUrl = o.optString("feedUrl", "").trim()
                    if (!UrlSecurity.isSafeExternalWebUrl(feedUrl)) continue
                    val region = runCatching {
                        NewsRegion.valueOf(o.optString("region", NewsRegion.INTERNATIONAL.name))
                    }.getOrDefault(NewsRegion.INTERNATIONAL)
                    add(
                        DiscoveredFeed(
                            title = o.optString("title", feedUrl).ifBlank { feedUrl },
                            feedUrl = feedUrl,
                            siteUrl = o.optString("siteUrl", ""),
                            description = o.optString("description", ""),
                            category = o.optString("category", "General").ifBlank { "General" },
                            region = region,
                            cityName = o.optString("cityName", "").takeIf { it.isNotBlank() && it != "null" }
                        )
                    )
                }
            }
            val bookmarks = buildList {
                val arr = root.optJSONArray("savedBookmarks")
                if (arr != null) for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val link = o.optString("link", "").trim()
                    val title = o.optString("title", "").trim()
                    if (title.isBlank()) continue
                    add(
                        SyncedBookmark(
                            title = title,
                            link = link,
                            sourceTitle = o.optString("sourceTitle", "Saved"),
                            readingList = o.optString("readingList", "Saved").ifBlank { "Saved" },
                            summary = o.optString("summary", "")
                        )
                    )
                }
            }
            SyncSnapshot(
                exportedAt = root.optLong("exportedAt", System.currentTimeMillis()),
                selectedLocalEdition = edition,
                followedTopics = topics,
                mutedKeywords = mutes,
                marketWatchlist = watchlist,
                sources = sources,
                savedBookmarks = bookmarks
            )
        }.getOrNull()
    }

    private fun escapeXml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
