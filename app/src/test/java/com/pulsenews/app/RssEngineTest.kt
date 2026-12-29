package com.pulsenews.app

import com.pulsenews.app.data.remote.ArticleExtractor
import com.pulsenews.app.data.remote.LocalCityCatalog
import com.pulsenews.app.data.remote.RssNetworkService
import com.pulsenews.app.data.remote.RssParser
import com.pulsenews.app.data.remote.UrlSecurity
import com.pulsenews.app.domain.model.HealthStatus
import com.pulsenews.app.domain.model.NewsRegion
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RssEngineTest {

    @Test
    fun parsesRss20FeedWithMediaAndEncodedContent() {
        val rssXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/" xmlns:content="http://purl.org/rss/1.0/modules/content/" xmlns:dc="http://purl.org/dc/elements/1.1/">
              <channel>
                <title>Tech Pulse Daily</title>
                <link>https://techpulse.example.com</link>
                <description>Latest Android &amp; AI stories</description>
                <item>
                  <guid>story-1</guid>
                  <title>Material 3 Expressive Launches on Android</title>
                  <link>https://techpulse.example.com/m3e</link>
                  <dc:creator>Alex Rivera</dc:creator>
                  <pubDate>Tue, 22 Dec 2026 10:30:00 GMT</pubDate>
                  <description><![CDATA[<p>Spring physics and bold shapes arrive.</p>]]></description>
                  <content:encoded><![CDATA[<p>Spring physics and bold shapes arrive.</p><p>Developers can now adopt MaterialExpressiveTheme.</p>]]></content:encoded>
                  <media:content url="https://cdn.example.com/m3e-hero.jpg" medium="image" />
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val parsed = RssParser.parse(rssXml, "https://techpulse.example.com/rss.xml")
        assertNotNull(parsed)
        assertEquals("Tech Pulse Daily", parsed!!.title)
        assertEquals(1, parsed.articles.size)

        val article = parsed.articles.first()
        assertEquals("Material 3 Expressive Launches on Android", article.title)
        assertEquals("Alex Rivera", article.author)
        assertEquals("https://cdn.example.com/m3e-hero.jpg", article.imageUrl)
        assertTrue(article.contentText.contains("MaterialExpressiveTheme"))
        assertTrue(article.publishedAt > 0L)
    }

    @Test
    fun parsesAtomFeedAndSkipsTrackingPixelImages() {
        val atomXml = """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <title>Science Weekly</title>
              <subtitle>Space &amp; Physics</subtitle>
              <link rel="alternate" href="https://science.example.org" />
              <entry>
                <id>tag:science.example.org,2026:1</id>
                <title>Europa Clipper Sends New Radar Map</title>
                <link rel="alternate" href="/articles/europa-map" />
                <published>2026-12-22T08:15:00Z</published>
                <author><name>Dr. Maya Patel</name></author>
                <summary type="html">&lt;img src="https://pixel.example.org/t.gif" width="1" height="1"/&gt;&lt;img src="https://science.example.org/img/europa.webp"/&gt;&lt;p&gt;Ice shell mapped in unprecedented detail.&lt;/p&gt;</summary>
              </entry>
            </feed>
        """.trimIndent()

        val parsed = RssParser.parse(atomXml, "https://science.example.org/atom.xml")
        assertNotNull(parsed)
        assertEquals("Science Weekly", parsed!!.title)
        assertEquals(1, parsed.articles.size)

        val article = parsed.articles.first()
        assertEquals("https://science.example.org/articles/europa-map", article.link)
        assertEquals("https://science.example.org/img/europa.webp", article.imageUrl)
        assertEquals("Dr. Maya Patel", article.author)
    }

    @Test
    fun discoversRssLinksFromHtmlDocument() {
        val html = """
            <!doctype html>
            <html>
              <head>
                <title>Example Editorial</title>
                <link rel="alternate" type="application/rss+xml" title="Main RSS" href="/feed/rss.xml" />
                <link rel="alternate" type="application/atom+xml" title="Atom Feed" href="https://example.com/atom.xml" />
              </head>
              <body>Hello</body>
            </html>
        """.trimIndent()

        val links = RssParser.discoverFeedLinksFromHtml(html, "https://example.com/news")
        assertEquals(2, links.size)
        assertEquals("Main RSS", links[0].first)
        assertEquals("https://example.com/feed/rss.xml", links[0].second)
        assertEquals("https://example.com/atom.xml", links[1].second)
    }

    @Test
    fun extractsFullArticleBodyStripsBoilerplateAndPreservesPhotoCredits() {
        val html = """
            <!doctype html>
            <html>
              <head>
                <meta property="og:image" content="https://news.example.com/hero.jpg" />
                <meta name="author" content="Priya Sharma" />
              </head>
              <body>
                <nav><a href="/">Home</a><a href="/world">World</a></nav>
                <article>
                  <h1>Major Breakthrough in Battery Density</h1>
                  <p>Published - December 23, 2026 10:55 am IST</p>
                  <p>Sample file caption. File | Photo Credit: PTI</p>
                  <p>Researchers in Bengaluru have demonstrated a solid-state lithium battery capable of charging to eighty percent in six minutes without thermal degradation.</p>
                  <h2>Why it matters for electric vehicles</h2>
                  <p>Automakers have long struggled to balance energy density, safety, and manufacturing cost across harsh summer climates in India and Europe.</p>
                  <blockquote>This cell architecture removes flammable liquid electrolytes while doubling cycle longevity in field testing.</blockquote>
                  <img src="https://news.example.com/cell-diagram.jpg" width="800" height="500" />
                  <p>Pilot production lines are scheduled to begin next quarter in partnership with domestic manufacturing hubs.</p>
                </article>
                <aside class="related-stories"><p>Subscribe to our newsletter for daily updates!</p></aside>
                <footer>Copyright 2026 Example Media</footer>
              </body>
            </html>
        """.trimIndent()

        val extractor = ArticleExtractor(OkHttpClient())
        val extracted = extractor.extractFromHtml(html, "https://news.example.com/battery")
        assertNotNull(extracted)
        assertEquals("Priya Sharma", extracted!!.author)
        assertEquals("https://news.example.com/hero.jpg", extracted.heroImageUrl)
        assertTrue(extracted.fullText.contains("## Why it matters for electric vehicles"))
        assertTrue(extracted.fullText.contains("> This cell architecture removes flammable liquid electrolytes"))
        assertTrue(extracted.fullText.contains("[IMG]https://news.example.com/cell-diagram.jpg"))
        assertFalse(extracted.fullText.contains("Subscribe to our newsletter"))
        assertTrue(extracted.fullText.contains("Photo Credit: PTI"))
        assertFalse(extracted.fullText.contains("Published - December 23"))
    }

    @Test
    fun urlSecurityBlocksUnsafeSchemesAndPrivateSsrfTargets() {
        assertTrue(UrlSecurity.isSafeExternalWebUrl("https://www.thehindu.com/news/national/"))
        assertTrue(UrlSecurity.isSafeNetworkTarget("https://feeds.bbci.co.uk/news/world/rss.xml"))

        // Unsafe URI schemes
        assertFalse(UrlSecurity.isSafeExternalWebUrl("javascript:alert(1)"))
        assertFalse(UrlSecurity.isSafeExternalWebUrl("file:///etc/passwd"))
        assertFalse(UrlSecurity.isSafeExternalWebUrl("content://com.android.contacts/data"))
        assertFalse(UrlSecurity.isSafeExternalWebUrl("intent://scan/#Intent;end"))

        // Private / loopback / cloud metadata SSRF targets
        assertFalse(UrlSecurity.isSafeNetworkTarget("http://127.0.0.1:8080/admin"))
        assertFalse(UrlSecurity.isSafeNetworkTarget("http://localhost/secret"))
        assertFalse(UrlSecurity.isSafeNetworkTarget("http://192.168.1.1/router"))
        assertFalse(UrlSecurity.isSafeNetworkTarget("http://10.0.0.1/internal"))
        assertFalse(UrlSecurity.isSafeNetworkTarget("http://169.254.169.254/latest/meta-data/"))
    }

    @Test
    fun localCityCatalogResolvesMajorAndCustomCities() {
        val bengaluruFeeds = LocalCityCatalog.feedsForCity("Bengaluru")
        assertTrue(bengaluruFeeds.size >= 2)
        assertTrue(bengaluruFeeds.all { it.region == NewsRegion.LOCAL && it.cityName == "Bengaluru" })

        val customCityFeeds = LocalCityCatalog.feedsForCity("Udaipur")
        assertEquals(1, customCityFeeds.size)
        assertTrue(customCityFeeds.first().feedUrl.contains("Udaipur"))
        assertEquals(NewsRegion.LOCAL, customCityFeeds.first().region)
    }

    @Test
    fun healthCheckReportsHealthyDegradedErrorAndAutoDiscovery() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            val service = RssNetworkService(OkHttpClient(), allowLocalhostForTests = true)

            val validRss = """
                <rss version="2.0"><channel><title>Mock News</title>
                <item><title>Story A</title><link>https://mock.test/a</link></item>
                </channel></rss>
            """.trimIndent()
            server.enqueue(MockResponse().setResponseCode(200).setBody(validRss))
            val healthy = service.fetchFeed(server.url("/rss.xml").toString())
            assertEquals(HealthStatus.HEALTHY, healthy.healthReport.status)
            assertEquals(200, healthy.healthReport.httpCode)
            assertEquals(1, healthy.healthReport.articleCount)

            val emptyRss = "<rss version=\"2.0\"><channel><title>Empty Feed</title></channel></rss>"
            server.enqueue(MockResponse().setResponseCode(200).setBody(emptyRss))
            val degraded = service.fetchFeed(server.url("/empty.xml").toString())
            assertEquals(HealthStatus.DEGRADED, degraded.healthReport.status)

            server.enqueue(MockResponse().setResponseCode(404).setBody("Not Found"))
            val broken = service.fetchFeed(server.url("/missing.xml").toString())
            assertEquals(HealthStatus.ERROR, broken.healthReport.status)
            assertEquals(404, broken.healthReport.httpCode)
            assertNull(broken.parsedFeed)

            val htmlPage = """
                <html><head>
                  <link rel="alternate" type="application/rss+xml" title="Auto Feed" href="/discovered.xml"/>
                </head><body>News site</body></html>
            """.trimIndent()
            server.enqueue(MockResponse().setResponseCode(200).setBody(htmlPage))
            server.enqueue(MockResponse().setResponseCode(200).setBody(validRss))
            val discovered = service.fetchFeed(server.url("/").toString(), allowAutoDiscovery = true)
            assertEquals(HealthStatus.HEALTHY, discovered.healthReport.status)
            assertTrue(discovered.resolvedFeedUrl.endsWith("/discovered.xml"))
            assertEquals("Mock News", discovered.parsedFeed?.title)
        } finally {
            server.shutdown()
        }
    }
}
