package com.pulsenews.app.data.remote

import com.pulsenews.app.domain.model.DiscoveredFeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Provides RSS source discovery via:
 * 1. Curated built-in editorial catalog (instant, works offline too)
 * 2. Live online feed search via Feedly Search API
 * 3. Direct website <link rel="alternate"> RSS/Atom auto-discovery when searching a domain
 */
class FeedDiscoveryService(
    private val client: OkHttpClient = RssNetworkService.defaultOkHttpClient()
) {
    companion object {
        val starterFeeds: List<DiscoveredFeed> = listOf(
            DiscoveredFeed(
                title = "The Keyword (Google)",
                feedUrl = "https://blog.google/rss/",
                siteUrl = "https://blog.google",
                description = "Official stories, AI breakthroughs, and product updates from Google.",
                category = "Tech",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=blog.google"
            ),
            DiscoveredFeed(
                title = "Android Developers Blog",
                feedUrl = "https://android-developers.googleblog.com/feeds/posts/default?alt=rss",
                siteUrl = "https://android-developers.googleblog.com",
                description = "The latest Android, Jetpack Compose, and Material Design engineering news.",
                category = "Tech",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=developer.android.com"
            ),
            DiscoveredFeed(
                title = "The Verge",
                feedUrl = "https://www.theverge.com/rss/index.xml",
                siteUrl = "https://www.theverge.com",
                description = "Technology, science, gadgets, and digital culture reporting.",
                category = "Tech",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=theverge.com"
            ),
            DiscoveredFeed(
                title = "Ars Technica",
                feedUrl = "https://feeds.arstechnica.com/arstechnica/index",
                siteUrl = "https://arstechnica.com",
                description = "Deep-dive technology journalism, policy, science, and engineering.",
                category = "Tech",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=arstechnica.com"
            ),
            DiscoveredFeed(
                title = "BBC World News",
                feedUrl = "https://feeds.bbci.co.uk/news/world/rss.xml",
                siteUrl = "https://www.bbc.com/news/world",
                description = "Breaking global headlines and international journalism from BBC News.",
                category = "World",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=bbc.co.uk"
            ),
            DiscoveredFeed(
                title = "NASA Breaking News",
                feedUrl = "https://www.nasa.gov/rss/dyn/breaking_news.rss",
                siteUrl = "https://www.nasa.gov",
                description = "Space missions, astronomy discoveries, and Earth science from NASA.",
                category = "Science",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=nasa.gov"
            )
        )

        val curatedCatalog: List<DiscoveredFeed> = starterFeeds + listOf(
            // Tech & AI
            DiscoveredFeed(
                title = "TechCrunch",
                feedUrl = "https://techcrunch.com/feed/",
                siteUrl = "https://techcrunch.com",
                description = "Startup news, venture capital, AI, and emerging Silicon Valley technology.",
                category = "Tech",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=techcrunch.com"
            ),
            DiscoveredFeed(
                title = "Hacker News Frontpage",
                feedUrl = "https://hnrss.org/frontpage",
                siteUrl = "https://news.ycombinator.com",
                description = "Top engineering discussions and stories curated by the Hacker News community.",
                category = "Tech",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=news.ycombinator.com"
            ),
            DiscoveredFeed(
                title = "WIRED",
                feedUrl = "https://www.wired.com/feed/rss",
                siteUrl = "https://www.wired.com",
                description = "How emerging technology is changing culture, business, and science.",
                category = "Tech",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=wired.com"
            ),
            DiscoveredFeed(
                title = "9to5Google",
                feedUrl = "https://9to5google.com/feed/",
                siteUrl = "https://9to5google.com",
                description = "Breaking coverage of Android, Pixel, Chrome, Workspace, and Google AI.",
                category = "Tech",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=9to5google.com"
            ),
            DiscoveredFeed(
                title = "MIT Technology Review",
                feedUrl = "https://www.technologyreview.com/feed/",
                siteUrl = "https://www.technologyreview.com",
                description = "Authoritative reporting on AI, biotech, climate tech, and computing.",
                category = "Tech",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=technologyreview.com"
            ),
            // World & India
            DiscoveredFeed(
                title = "NPR News",
                feedUrl = "https://feeds.npr.org/1001/rss.xml",
                siteUrl = "https://www.npr.org",
                description = "Independent world and national news, analysis, and features.",
                category = "World",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=npr.org"
            ),
            DiscoveredFeed(
                title = "The Guardian World",
                feedUrl = "https://www.theguardian.com/world/rss",
                siteUrl = "https://www.theguardian.com/world",
                description = "Global journalism, investigative reporting, and live world updates.",
                category = "World",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=theguardian.com"
            ),
            DiscoveredFeed(
                title = "The Hindu — National",
                feedUrl = "https://www.thehindu.com/news/national/feeder/default.rss",
                siteUrl = "https://www.thehindu.com",
                description = "In-depth journalism and national news coverage from India.",
                category = "India",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=thehindu.com"
            ),
            DiscoveredFeed(
                title = "Indian Express — Top Stories",
                feedUrl = "https://indianexpress.com/feed/",
                siteUrl = "https://indianexpress.com",
                description = "Breaking Indian news, policy, economy, and explainers.",
                category = "India",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=indianexpress.com"
            ),
            DiscoveredFeed(
                title = "Livemint — Technology",
                feedUrl = "https://www.livemint.com/rss/technology",
                siteUrl = "https://www.livemint.com",
                description = "Business, startups, fintech, and tech reporting from India.",
                category = "India",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=livemint.com"
            ),
            // Science
            DiscoveredFeed(
                title = "ScienceDaily Top News",
                feedUrl = "https://www.sciencedaily.com/rss/top/science.xml",
                siteUrl = "https://www.sciencedaily.com",
                description = "Latest peer-reviewed research discoveries in physics, health, and AI.",
                category = "Science",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=sciencedaily.com"
            ),
            DiscoveredFeed(
                title = "Quanta Magazine",
                feedUrl = "https://api.quantamagazine.org/feed/",
                siteUrl = "https://www.quantamagazine.org",
                description = "Illuminating journalism on math, physics, biology, and computer science.",
                category = "Science",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=quantamagazine.org"
            ),
            DiscoveredFeed(
                title = "Nature News",
                feedUrl = "https://www.nature.com/nature.rss",
                siteUrl = "https://www.nature.com",
                description = "International weekly journal of science news and research highlights.",
                category = "Science",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=nature.com"
            ),
            // Business & Design & Sports
            DiscoveredFeed(
                title = "CNBC Top News",
                feedUrl = "https://search.cnbc.com/rs/search/combinedcms/view.xml?partnerId=wrss01&id=100003114",
                siteUrl = "https://www.cnbc.com",
                description = "Global financial markets, business strategy, and economic updates.",
                category = "Business",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=cnbc.com"
            ),
            DiscoveredFeed(
                title = "Smashing Magazine",
                feedUrl = "https://www.smashingmagazine.com/feed/",
                siteUrl = "https://www.smashingmagazine.com",
                description = "Practical UX, UI design systems, accessibility, and frontend craft.",
                category = "Design",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=smashingmagazine.com"
            ),
            DiscoveredFeed(
                title = "Material Design Blog",
                feedUrl = "https://medium.com/feed/google-design",
                siteUrl = "https://design.google",
                description = "Design stories, typography, motion, and Material Design craft from Google.",
                category = "Design",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=design.google"
            ),
            DiscoveredFeed(
                title = "ESPN Top Headlines",
                feedUrl = "https://www.espn.com/espn/rss/news",
                siteUrl = "https://www.espn.com",
                description = "Breaking global sports headlines, scores, and commentary.",
                category = "Sports",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=espn.com"
            ),
            DiscoveredFeed(
                title = "ESPNcricinfo",
                feedUrl = "https://www.espncricinfo.com/rss/content/story/feeds/0.xml",
                siteUrl = "https://www.espncricinfo.com",
                description = "Cricket news, live match reports, and international series analysis.",
                category = "Sports",
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=espncricinfo.com"
            )
        )
    }

    /**
     * Searches curated feeds + live Feedly feed directory + direct domain RSS auto-discovery.
     */
    suspend fun searchFeeds(query: String): List<DiscoveredFeed> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext curatedCatalog

        val results = mutableListOf<DiscoveredFeed>()
        val seenUrls = mutableSetOf<String>()

        fun addUnique(feed: DiscoveredFeed) {
            val key = feed.feedUrl.trim().lowercase().trimEnd('/')
            if (key.isNotBlank() && seenUrls.add(key)) {
                results.add(feed)
            }
        }

        // 1. Local curated catalog matches first (instant)
        curatedCatalog.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.category.contains(trimmed, ignoreCase = true) ||
                it.description.contains(trimmed, ignoreCase = true) ||
                it.feedUrl.contains(trimmed, ignoreCase = true)
        }.forEach(::addUnique)

        // 2. If query looks like a domain/URL, run direct HTML <link rel="alternate"> auto-discovery
        if (looksLikeDomainOrUrl(trimmed)) {
            discoverFromDomain(trimmed).forEach(::addUnique)
        }

        // 3. Live online RSS search via Feedly public directory endpoint
        searchOnlineDirectory(trimmed).forEach(::addUnique)

        results
    }

    private fun searchOnlineDirectory(query: String): List<DiscoveredFeed> {
        return runCatching {
            val url = "https://cloud.feedly.com/v3/search/feeds".toHttpUrl().newBuilder()
                .addQueryParameter("query", query)
                .addQueryParameter("count", "15")
                .build()

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "PulseNews/1.0 (Android RSS Reader)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string().orEmpty()
                parseFeedlySearchJson(body)
            }
        }.getOrDefault(emptyList())
    }

    internal fun parseFeedlySearchJson(jsonString: String): List<DiscoveredFeed> {
        if (jsonString.isBlank()) return emptyList()
        val root = JSONObject(jsonString)
        val array = root.optJSONArray("results") ?: return emptyList()
        val out = mutableListOf<DiscoveredFeed>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val rawFeedId = obj.optString("feedId", "")
            val feedUrl = rawFeedId.removePrefix("feed/").trim()
            if (!feedUrl.startsWith("http://", true) && !feedUrl.startsWith("https://", true)) continue

            val title = obj.optString("title", "").trim().ifBlank { RssParser.hostLabel(feedUrl) }
            val website = obj.optString("website", "").trim()
            val description = obj.optString("description", "").trim()
            val iconUrl = obj.optString("iconUrl", "").ifBlank {
                obj.optString("visualUrl", "").ifBlank {
                    RssParser.faviconUrl(website.ifBlank { feedUrl }).orEmpty()
                }
            }.takeIf { it.isNotBlank() }

            val topicsArr = obj.optJSONArray("topics")
            val category = if (topicsArr != null && topicsArr.length() > 0) {
                topicsArr.optString(0).replaceFirstChar { it.uppercase() }
            } else {
                "Web"
            }
            val subscribers = obj.optInt("subscribers", -1).takeIf { it >= 0 }

            out.add(
                DiscoveredFeed(
                    title = title,
                    feedUrl = feedUrl,
                    siteUrl = website,
                    description = description,
                    category = category,
                    iconUrl = iconUrl,
                    subscriberCount = subscribers,
                    isFromOnlineSearch = true
                )
            )
        }
        return out
    }

    private fun discoverFromDomain(domainOrUrl: String): List<DiscoveredFeed> {
        return runCatching {
            val normalized = RssNetworkService.normalizeUrl(domainOrUrl)
            val request = Request.Builder()
                .url(normalized)
                .header("User-Agent", "PulseNews/1.0 (Android RSS Reader)")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val finalUrl = response.request.url.toString()
                val body = response.body?.string().orEmpty()
                // If the URL itself is already an RSS/Atom feed
                val parsed = RssParser.parse(body, finalUrl)
                if (parsed != null) {
                    return listOf(
                        DiscoveredFeed(
                            title = parsed.title,
                            feedUrl = finalUrl,
                            siteUrl = parsed.siteUrl,
                            description = parsed.description,
                            category = "Custom",
                            iconUrl = parsed.iconUrl,
                            isFromOnlineSearch = true
                        )
                    )
                }
                // Otherwise inspect HTML <link rel="alternate"> tags
                RssParser.discoverFeedLinksFromHtml(body, finalUrl).map { (title, href) ->
                    DiscoveredFeed(
                        title = title,
                        feedUrl = href,
                        siteUrl = finalUrl,
                        description = "Auto-discovered RSS/Atom feed from ${RssParser.hostLabel(finalUrl)}",
                        category = "Discovered",
                        iconUrl = RssParser.faviconUrl(finalUrl),
                        isFromOnlineSearch = true
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun looksLikeDomainOrUrl(input: String): Boolean {
        if (input.contains(" ")) return false
        return input.startsWith("http://", true) ||
            input.startsWith("https://", true) ||
            Regex("^[a-zA-Z0-9-]+\\.[a-zA-Z]{2,}(/.*)?$").matches(input)
    }
}
