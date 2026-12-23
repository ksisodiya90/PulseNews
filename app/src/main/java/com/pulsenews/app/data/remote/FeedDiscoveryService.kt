package com.pulsenews.app.data.remote

import com.pulsenews.app.domain.model.DiscoveredFeed
import com.pulsenews.app.domain.model.NewsRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Provides RSS source discovery via:
 * 1. Curated built-in editorial catalog across India, International, Tech, Science, Business, Design, Sports
 * 2. Live online feed search via Feedly Search API
 * 3. Direct website <link rel="alternate"> RSS/Atom auto-discovery when searching a domain
 */
class FeedDiscoveryService(
    private val client: OkHttpClient = RssNetworkService.defaultOkHttpClient()
) {
    companion object {
        val starterFeeds: List<DiscoveredFeed> = listOf(
            // India National Starter Sources
            DiscoveredFeed(
                title = "The Hindu — National",
                feedUrl = "https://www.thehindu.com/news/national/feeder/default.rss",
                siteUrl = "https://www.thehindu.com",
                description = "In-depth journalism, policy, and national news coverage from India.",
                category = "India",
                region = NewsRegion.INDIA,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=thehindu.com"
            ),
            DiscoveredFeed(
                title = "Times of India — India",
                feedUrl = "https://timesofindia.indiatimes.com/rssfeeds/-2128936835.cms",
                siteUrl = "https://timesofindia.indiatimes.com/india",
                description = "Breaking headlines and top stories from across India.",
                category = "India",
                region = NewsRegion.INDIA,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=timesofindia.indiatimes.com"
            ),
            DiscoveredFeed(
                title = "NDTV India News",
                feedUrl = "https://feeds.feedburner.com/ndtvnews-india-news",
                siteUrl = "https://www.ndtv.com/india",
                description = "Live Indian news, politics, economy, and top developments.",
                category = "India",
                region = NewsRegion.INDIA,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=ndtv.com"
            ),
            // International Starter Sources
            DiscoveredFeed(
                title = "BBC World News",
                feedUrl = "https://feeds.bbci.co.uk/news/world/rss.xml",
                siteUrl = "https://www.bbc.com/news/world",
                description = "Breaking global headlines and international journalism from BBC News.",
                category = "World",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=bbc.co.uk"
            ),
            DiscoveredFeed(
                title = "The Guardian World",
                feedUrl = "https://www.theguardian.com/world/rss",
                siteUrl = "https://www.theguardian.com/world",
                description = "Global journalism, investigative reporting, and live international coverage.",
                category = "World",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=theguardian.com"
            ),
            DiscoveredFeed(
                title = "The Keyword (Google)",
                feedUrl = "https://blog.google/rss/",
                siteUrl = "https://blog.google",
                description = "Official stories, AI breakthroughs, and product updates from Google.",
                category = "Tech",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=blog.google"
            ),
            DiscoveredFeed(
                title = "The Verge",
                feedUrl = "https://www.theverge.com/rss/index.xml",
                siteUrl = "https://www.theverge.com",
                description = "Technology, science, gadgets, and digital culture reporting.",
                category = "Tech",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=theverge.com"
            ),
            DiscoveredFeed(
                title = "Ars Technica",
                feedUrl = "https://feeds.arstechnica.com/arstechnica/index",
                siteUrl = "https://arstechnica.com",
                description = "Deep-dive technology journalism, policy, science, and engineering.",
                category = "Tech",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=arstechnica.com"
            ),
            DiscoveredFeed(
                title = "NASA Breaking News",
                feedUrl = "https://www.nasa.gov/rss/dyn/breaking_news.rss",
                siteUrl = "https://www.nasa.gov",
                description = "Space missions, astronomy discoveries, and Earth science from NASA.",
                category = "Science",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=nasa.gov"
            )
        )

        val curatedCatalog: List<DiscoveredFeed> = starterFeeds + listOf(
            // More India Feeds
            DiscoveredFeed(
                title = "Livemint — Technology",
                feedUrl = "https://www.livemint.com/rss/technology",
                siteUrl = "https://www.livemint.com",
                description = "Business, startups, fintech, and tech reporting from India.",
                category = "India",
                region = NewsRegion.INDIA,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=livemint.com"
            ),
            DiscoveredFeed(
                title = "Livemint — Markets & Economy",
                feedUrl = "https://www.livemint.com/rss/markets",
                siteUrl = "https://www.livemint.com/market",
                description = "Sensex, Nifty, corporate earnings, and Indian financial markets.",
                category = "Business",
                region = NewsRegion.INDIA,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=livemint.com"
            ),
            DiscoveredFeed(
                title = "The Hindu — Business",
                feedUrl = "https://www.thehindu.com/business/feeder/default.rss",
                siteUrl = "https://www.thehindu.com/business",
                description = "Indian economy, industry, startups, and policy reporting.",
                category = "Business",
                region = NewsRegion.INDIA,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=thehindu.com"
            ),
            DiscoveredFeed(
                title = "ESPNcricinfo",
                feedUrl = "https://www.espncricinfo.com/rss/content/story/feeds/0.xml",
                siteUrl = "https://www.espncricinfo.com",
                description = "Cricket news, live match reports, IPL, and international series analysis.",
                category = "Sports",
                region = NewsRegion.INDIA,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=espncricinfo.com"
            ),
            // More International & Global Feeds
            DiscoveredFeed(
                title = "Al Jazeera World",
                feedUrl = "https://www.aljazeera.com/xml/rss/all.xml",
                siteUrl = "https://www.aljazeera.com",
                description = "Breaking world news, geopolitical analysis, and global features.",
                category = "World",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=aljazeera.com"
            ),
            DiscoveredFeed(
                title = "NDTV World News",
                feedUrl = "https://feeds.feedburner.com/ndtvnews-world-news",
                siteUrl = "https://www.ndtv.com/world-news",
                description = "International news and world affairs coverage.",
                category = "World",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=ndtv.com"
            ),
            DiscoveredFeed(
                title = "NPR News",
                feedUrl = "https://feeds.npr.org/1001/rss.xml",
                siteUrl = "https://www.npr.org",
                description = "Independent world news, analysis, and storytelling.",
                category = "World",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=npr.org"
            ),
            DiscoveredFeed(
                title = "Android Developers Blog",
                feedUrl = "https://android-developers.googleblog.com/feeds/posts/default?alt=rss",
                siteUrl = "https://android-developers.googleblog.com",
                description = "The latest Android, Jetpack Compose, and Material Design engineering news.",
                category = "Tech",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=developer.android.com"
            ),
            DiscoveredFeed(
                title = "TechCrunch",
                feedUrl = "https://techcrunch.com/feed/",
                siteUrl = "https://techcrunch.com",
                description = "Startup news, venture capital, AI, and emerging technology.",
                category = "Tech",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=techcrunch.com"
            ),
            DiscoveredFeed(
                title = "9to5Google",
                feedUrl = "https://9to5google.com/feed/",
                siteUrl = "https://9to5google.com",
                description = "Breaking coverage of Android, Pixel, Chrome, Workspace, and Google AI.",
                category = "Tech",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=9to5google.com"
            ),
            DiscoveredFeed(
                title = "WIRED",
                feedUrl = "https://www.wired.com/feed/rss",
                siteUrl = "https://www.wired.com",
                description = "How emerging technology is changing culture, business, and science.",
                category = "Tech",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=wired.com"
            ),
            DiscoveredFeed(
                title = "Hacker News Frontpage",
                feedUrl = "https://hnrss.org/frontpage",
                siteUrl = "https://news.ycombinator.com",
                description = "Top engineering discussions and stories from Hacker News.",
                category = "Tech",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=news.ycombinator.com"
            ),
            DiscoveredFeed(
                title = "Quanta Magazine",
                feedUrl = "https://api.quantamagazine.org/feed/",
                siteUrl = "https://www.quantamagazine.org",
                description = "Illuminating journalism on math, physics, biology, and computer science.",
                category = "Science",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=quantamagazine.org"
            ),
            DiscoveredFeed(
                title = "ScienceDaily Top News",
                feedUrl = "https://www.sciencedaily.com/rss/top/science.xml",
                siteUrl = "https://www.sciencedaily.com",
                description = "Latest peer-reviewed research discoveries in physics, health, and AI.",
                category = "Science",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=sciencedaily.com"
            ),
            DiscoveredFeed(
                title = "Smashing Magazine",
                feedUrl = "https://www.smashingmagazine.com/feed/",
                siteUrl = "https://www.smashingmagazine.com",
                description = "Practical UX, UI design systems, accessibility, and frontend craft.",
                category = "Design",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=smashingmagazine.com"
            ),
            DiscoveredFeed(
                title = "ESPN Top Headlines",
                feedUrl = "https://www.espn.com/espn/rss/news",
                siteUrl = "https://www.espn.com",
                description = "Breaking global sports headlines, scores, and commentary.",
                category = "Sports",
                region = NewsRegion.INTERNATIONAL,
                iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=espn.com"
            )
        )
    }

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

        curatedCatalog.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.category.contains(trimmed, ignoreCase = true) ||
                it.description.contains(trimmed, ignoreCase = true) ||
                it.feedUrl.contains(trimmed, ignoreCase = true)
        }.forEach(::addUnique)

        if (looksLikeDomainOrUrl(trimmed)) {
            discoverFromDomain(trimmed).forEach(::addUnique)
        }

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
                .header("User-Agent", "PulseNews/2.0 (Android RSS Reader)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = UrlSecurity.readBoundedString(response.body, UrlSecurity.MAX_FEED_BYTES)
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
            if (!UrlSecurity.isSafeExternalWebUrl(feedUrl)) continue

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
            val inferredRegion = if (
                title.contains("India", true) || feedUrl.contains(".in/", true) || category.equals("India", true)
            ) NewsRegion.INDIA else NewsRegion.INTERNATIONAL
            val subscribers = obj.optInt("subscribers", -1).takeIf { it >= 0 }

            out.add(
                DiscoveredFeed(
                    title = title,
                    feedUrl = feedUrl,
                    siteUrl = website,
                    description = description,
                    category = category,
                    region = inferredRegion,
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
            if (!UrlSecurity.isSafeNetworkTarget(normalized)) return emptyList()
            val request = Request.Builder()
                .url(normalized)
                .header("User-Agent", "PulseNews/4.0 (Android RSS Reader)")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val finalUrl = response.request.url.toString()
                if (!UrlSecurity.isSafeNetworkTarget(finalUrl)) return emptyList()
                val body = UrlSecurity.readBoundedString(response.body, UrlSecurity.MAX_FEED_BYTES)
                val parsed = RssParser.parse(body, finalUrl)
                if (parsed != null) {
                    return listOf(
                        DiscoveredFeed(
                            title = parsed.title,
                            feedUrl = finalUrl,
                            siteUrl = parsed.siteUrl,
                            description = parsed.description,
                            category = "Custom",
                            region = inferRegionFromUrl(finalUrl),
                            iconUrl = parsed.iconUrl,
                            isFromOnlineSearch = true
                        )
                    )
                }
                RssParser.discoverFeedLinksFromHtml(body, finalUrl).map { (title, href) ->
                    DiscoveredFeed(
                        title = title,
                        feedUrl = href,
                        siteUrl = finalUrl,
                        description = "Auto-discovered RSS/Atom feed from ${RssParser.hostLabel(finalUrl)}",
                        category = "Discovered",
                        region = inferRegionFromUrl(href),
                        iconUrl = RssParser.faviconUrl(finalUrl),
                        isFromOnlineSearch = true
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun inferRegionFromUrl(url: String): NewsRegion {
        val lower = url.lowercase()
        return if (lower.contains(".in/") || lower.contains("india") || lower.contains("hindu") || lower.contains("ndtv") || lower.contains("livemint")) {
            NewsRegion.INDIA
        } else {
            NewsRegion.INTERNATIONAL
        }
    }

    private fun looksLikeDomainOrUrl(input: String): Boolean {
        if (input.contains(" ")) return false
        return input.startsWith("http://", true) ||
            input.startsWith("https://", true) ||
            Regex("^[a-zA-Z0-9-]+\\.[a-zA-Z]{2,}(/.*)?$").matches(input)
    }
}
