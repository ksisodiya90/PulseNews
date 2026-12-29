package com.pulsenews.app

import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.data.local.RssSourceEntity
import com.pulsenews.app.data.remote.ArticleExtractor
import com.pulsenews.app.data.remote.LocalCityCatalog
import com.pulsenews.app.data.remote.LocalEditionType
import com.pulsenews.app.data.sync.PulseSyncManager
import com.pulsenews.app.domain.engine.NewsIntelligenceEngine
import com.pulsenews.app.domain.model.MarketAssetType
import com.pulsenews.app.domain.model.MarketWatchItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class NewsIntelligenceAndSyncTest {

    private fun sampleArticle(
        id: Long,
        sourceId: Long,
        sourceTitle: String,
        title: String,
        summary: String = "Detailed reporting on $title with verified facts. Analysts noted major market impact across regions.",
        category: String = "Tech",
        publishedAt: Long = System.currentTimeMillis(),
        readingList: String = "Saved",
        isBookmarked: Boolean = false
    ) = ArticleEntity(
        id = id,
        sourceId = sourceId,
        sourceTitle = sourceTitle,
        sourceIconUrl = null,
        sourceCategory = category,
        guid = "guid_$id",
        title = title,
        link = "https://example.com/story/$id?utm_source=twitter&id=$id&fbclid=xyz",
        summary = summary,
        contentText = summary,
        author = "Desk",
        imageUrl = null,
        publishedAt = publishedAt,
        readTimeMinutes = 3,
        isBookmarked = isBookmarked,
        readingList = readingList
    )

    @Test
    fun clustersSameEventAcrossDifferentOutletsWithoutMergingSameOutlet() {
        val now = System.currentTimeMillis()
        val a1 = sampleArticle(1, 10, "The Hindu", "ISRO launches Gaganyaan orbital crew module test from Sriharikota", publishedAt = now)
        val a2 = sampleArticle(2, 20, "NDTV", "Gaganyaan orbital crew module test launched by ISRO at Sriharikota", publishedAt = now - 3_600_000L)
        val a3 = sampleArticle(3, 10, "The Hindu", "ISRO Gaganyaan orbital crew module test analysis and timeline", publishedAt = now - 1_800_000L)
        val a4 = sampleArticle(4, 30, "BBC World", "European Central Bank holds benchmark interest rates steady", publishedAt = now)

        val clusters = NewsIntelligenceEngine.clusterStories(listOf(a1, a2, a3, a4))
        val isroCluster = clusters.first { it.lead.id == 1L }
        assertEquals(2, isroCluster.outletCount)
        assertTrue(isroCluster.outletNames.containsAll(listOf("The Hindu", "NDTV")))
        // Same-outlet follow-up (id=3) must NOT be swallowed into sourceId=10's cluster
        assertTrue(clusters.any { it.lead.id == 3L })
        // Unrelated BBC article stays in its own cluster
        assertEquals(1, clusters.first { it.lead.id == 4L }.outletCount)
    }

    @Test
    fun appliesMutesAndRanksFollowedTopicsWithSourceDiversity() {
        val now = System.currentTimeMillis()
        val muted = sampleArticle(1, 1, "TechDaily", "Celebrity gossip spoiler alert", publishedAt = now)
        val followed = sampleArticle(2, 2, "SpaceNews", "Breakthrough Quantum AI satellite mission approved", publishedAt = now - 7_200_000L)
        val regular1 = sampleArticle(3, 3, "Wire", "Local municipal road paving schedule released", publishedAt = now - 600_000L)
        val regular2 = sampleArticle(4, 3, "Wire", "Municipal bus route timetable revised", publishedAt = now - 900_000L)

        val (kept, hidden) = NewsIntelligenceEngine.applyMutes(listOf(muted, followed, regular1, regular2), setOf("spoiler"))
        assertEquals(1, hidden)
        assertEquals(3, kept.size)

        val ranked = NewsIntelligenceEngine.rankForYou(kept, followedTopics = setOf("Quantum", "AI"), nowMs = now)
        assertEquals(2L, ranked.first().id)
    }

    @Test
    fun stripsTrackingParamsAndFormatsCleanQuoteExcerpt() {
        val cleaned = NewsIntelligenceEngine.cleanShareUrl(
            "https://www.thehindu.com/news/story.ece?id=42&utm_source=rss&fbclid=abc123&gclid=999"
        )
        assertEquals("https://www.thehindu.com/news/story.ece?id=42", cleaned)

        val formatted = NewsIntelligenceEngine.formatCleanQuoteShare(
            quoteText = "Solar capacity reached a new milestone.",
            articleTitle = "Clean Energy Milestone",
            sourceTitle = "The Hindu",
            articleUrl = "https://www.thehindu.com/energy?utm_medium=social",
            includeCleanLink = true
        )
        assertTrue(formatted.contains("“Solar capacity reached a new milestone.”"))
        assertTrue(formatted.contains("https://www.thehindu.com/energy"))
        assertFalse(formatted.contains("utm_medium"))
    }

    @Test
    fun buildsDailyArchivesAndQuickDigestAcrossDays() {
        val now = System.currentTimeMillis()
        val yesterday = now - TimeUnit.DAYS.toMillis(1)
        val articles = listOf(
            sampleArticle(1, 1, "The Hindu", "RBI holds repo rate steady in quarterly review", publishedAt = now),
            sampleArticle(2, 2, "Livemint", "Gold prices climb on safe-haven demand", publishedAt = yesterday)
        )

        val archives = NewsIntelligenceEngine.buildDailyArchives(articles, emptySet(), nowMs = now)
        assertEquals(2, archives.size)
        assertEquals("Today's Briefing", archives[0].dayLabel)
        assertEquals("Yesterday's Briefing", archives[1].dayLabel)

        val digest = NewsIntelligenceEngine.buildQuickDigest(articles, emptySet())
        assertEquals(2, digest.size)
        assertTrue(digest.first().conciseSummary.isNotBlank())
    }

    @Test
    fun opmlAndCrossDeviceSyncSnapshotRoundTripSecurely() {
        val sources = listOf(
            RssSourceEntity(
                id = 1,
                title = "The Hindu & Partners",
                feedUrl = "https://www.thehindu.com/news/national/feeder/default.rss",
                siteUrl = "https://www.thehindu.com",
                category = "India"
            )
        )
        val opml = PulseSyncManager.exportOpml(sources)
        val parsedOpml = PulseSyncManager.parseOpml(opml)
        assertEquals(1, parsedOpml.size)
        assertEquals("The Hindu & Partners", parsedOpml[0].title)
        assertEquals("India", parsedOpml[0].category)

        val bookmarks = listOf(
            sampleArticle(10, 1, "The Hindu", "Deep Dive on Space", readingList = "Weekend Deep Reads", isBookmarked = true)
        )
        val watchlist = listOf(
            MarketWatchItem("GOLD_INR_10G", "Gold 24K", "GOLD", MarketAssetType.METAL, "10g", "₹", "Bullion")
        )
        val json = PulseSyncManager.exportSnapshotJson(
            sources = sources,
            bookmarks = bookmarks,
            selectedLocalEdition = "Karnataka",
            followedTopics = setOf("AI", "Space"),
            mutedKeywords = setOf("Clickbait"),
            marketWatchlist = watchlist
        )
        val restored = PulseSyncManager.parseSnapshotJson(json)
        assertNotNull(restored)
        assertEquals("Karnataka", restored!!.selectedLocalEdition)
        assertTrue("Space" in restored.followedTopics)
        assertTrue("Clickbait" in restored.mutedKeywords)
        assertEquals(1, restored.savedBookmarks.size)
        assertEquals("Weekend Deep Reads", restored.savedBookmarks[0].readingList)
        assertEquals(1, restored.marketWatchlist.size)
    }

    @Test
    fun localCatalogCoversCitiesStatesRegionsAndExtractsEmbeddedVideo() {
        assertTrue(LocalCityCatalog.editionsByType(LocalEditionType.CITY).size >= 15)
        assertTrue(LocalCityCatalog.editionsByType(LocalEditionType.STATE).size >= 10)
        assertTrue(LocalCityCatalog.editionsByType(LocalEditionType.REGION).size >= 6)
        assertTrue(LocalCityCatalog.feedsForCity("Karnataka").isNotEmpty())
        assertTrue(LocalCityCatalog.feedsForCity("Europe").isNotEmpty())

        val html = """
            <html><head><title>Video Story</title></head><body>
            <article>
              <iframe src="https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=1"></iframe>
              <p>This is a full-length editorial news paragraph covering an important technological launch with rich context and details for readers.</p>
              <p>Engineers confirmed the mission telemetry stayed nominal throughout every ascent phase and payload deployment step.</p>
            </article></body></html>
        """.trimIndent()
        val extracted = ArticleExtractor().extractFromHtml(html, "https://example.com/article")
        assertNotNull(extracted)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", extracted!!.mediaVideoUrl)
    }

    @Test
    fun flipCardBriefCleansHtmlAndSupportsAllFourAnimationStyles() {
        assertEquals(4, com.pulsenews.app.domain.model.FlipAnimationStyle.entries.size)
        val article = sampleArticle(
            id = 99L,
            sourceId = 1L,
            sourceTitle = "The Hindu",
            title = "ISRO Launches Next-Gen Weather Satellite"
        ).copy(
            summary = "<p>India's space agency successfully deployed its next-generation meteorological satellite into geostationary orbit this morning. Forecasters say the payload will significantly boost cyclone tracking across the Bay of Bengal.</p> Read more...",
            fullContentFetched = false
        )
        val brief = com.pulsenews.app.ui.screens.buildFlipCardBrief(article)
        assertTrue(brief.contains("geostationary orbit"))
        assertTrue(!brief.contains("<p>"))
        assertTrue(!brief.contains("Read more"))
    }

    @Test
    fun naturalSpeechNormalizationAndMattePastelThemesWorkCleanly() {
        val raw = "RBI approved ₹500 cr funding & Dr. Rao noted 12% growth vs. $2.4B forecast — see https://example.com"
        val spoken = com.pulsenews.app.ui.util.SpeechTextNormalizer.normalizeForSpeech(raw)
        assertTrue(spoken.contains("500 crore rupees"))
        assertTrue(spoken.contains("Doctor Rao"))
        assertTrue(spoken.contains("12 percent"))
        assertTrue(spoken.contains("versus"))
        assertTrue(spoken.contains("2.4 billion dollars"))
        assertTrue(!spoken.contains("https://"))

        val segments = com.pulsenews.app.ui.util.SpeechTextNormalizer.splitIntoNaturalSegments(
            listOf(
                "First sentence is clear and concise. Second sentence adds extra detail for listeners in India.",
                "Final paragraph wraps up the story cleanly."
            )
        )
        assertTrue(segments.size >= 2)
        assertTrue(segments.last().isParagraphEnd)

        val mattePastels = com.pulsenews.app.domain.model.AppColorPalette.entries.filter { it.isMattePastel }
        assertEquals(5, mattePastels.size)
    }

    @Test
    fun jsonFeed11ParsesCleanlyAndExtractsThreePointTakeaways() {
        val jsonFeed = """
            {
              "version": "https://jsonfeed.org/version/1.1",
              "title": "Indie Tech Dispatch",
              "home_page_url": "https://indietech.example.com/",
              "items": [
                {
                  "id": "post-42",
                  "url": "https://indietech.example.com/posts/42",
                  "title": "Battery Density Reaches 450 Wh/kg Milestone",
                  "content_text": "Solid-state battery prototypes have crossed 450 Wh/kg in independent lab testing across 1,000 cycles. Automakers expect pilot production lines to begin shipping packs in late 2027. Charging times fell by 42 percent compared to conventional lithium-ion cells. Analysts note manufacturing yields remain the key hurdle before mass-market rollout.",
                  "date_published": "2026-12-28T06:00:00Z",
                  "authors": [{"name": "A. Sharma"}]
                }
              ]
            }
        """.trimIndent()
        val parsed = com.pulsenews.app.data.remote.RssParser.parse(jsonFeed, "https://indietech.example.com/feed.json")
        assertNotNull(parsed)
        assertEquals("Indie Tech Dispatch", parsed!!.title)
        assertEquals(1, parsed.articles.size)
        assertEquals("A. Sharma", parsed.articles[0].author)

        val art = sampleArticle(101L, 1L, "Indie Tech Dispatch", parsed.articles[0].title).copy(
            contentText = parsed.articles[0].contentText,
            summary = parsed.articles[0].summary
        )
        val takeaways = NewsIntelligenceEngine.extractKeyTakeaways(art, maxBullets = 3)
        assertEquals(3, takeaways.size)
    }

    @Test
    fun appFontFamilyCatalogHasTwelveReadableGroupedOptionsAndAudioModels() {
        val fonts = com.pulsenews.app.domain.model.AppFontFamily.entries
        assertEquals(12, fonts.size)
        assertEquals(12, fonts.map { it.label }.distinct().size)
        assertTrue(fonts.all { it.tagline.isNotBlank() && it.styleGroup.isNotBlank() })
        assertTrue(com.pulsenews.app.domain.model.AppFontFamily.INTER in fonts)
        assertTrue(com.pulsenews.app.domain.model.AppFontFamily.ATKINSON in fonts)
        assertTrue(com.pulsenews.app.domain.model.AppFontFamily.LEXEND in fonts)
        assertTrue(com.pulsenews.app.domain.model.AppFontFamily.LITERATA in fonts)
        assertTrue(com.pulsenews.app.domain.model.AppFontFamily.SOURCE_SERIF in fonts)

        val timers = com.pulsenews.app.ui.util.SleepTimerOption.entries
        assertEquals(5, timers.size)
        val queueItem = com.pulsenews.app.ui.util.AudioQueueItem(
            id = "art_42",
            articleId = 42L,
            title = "RBI Holds Repo Rate Steady",
            subtitle = "Livemint",
            paragraphs = listOf("RBI held the benchmark repo rate steady.")
        )
        assertEquals(42L, queueItem.articleId)
        assertEquals("Livemint", queueItem.subtitle)
    }

    @Test
    fun wordLookupHelperExtractsCleanWordAndStemsInflections() {
        val sentence = "Economists praised the unprecedented policy’s rapid acceleration!"
        val tappedIdx = sentence.indexOf("unprecedented") + 4
        val span = com.pulsenews.app.data.remote.WordLookupHelper.extractWordSpanAtOffset(sentence, tappedIdx)
        assertNotNull(span)
        assertEquals("unprecedented", span!!.word)
        assertEquals("unprecedented", sentence.substring(span.start, span.end))

        val possessiveIdx = sentence.indexOf("policy") + 2
        assertEquals("policy", com.pulsenews.app.data.remote.WordLookupHelper.extractWordAtOffset(sentence, possessiveIdx))

        val stems = com.pulsenews.app.data.remote.WordLookupHelper.candidateLookupForms("economies")
        assertTrue("economy" in stems)

        val verbStems = com.pulsenews.app.data.remote.WordLookupHelper.candidateLookupForms("accelerated")
        assertTrue("accelerate" in verbStems)
    }

    @Test
    fun dictionaryServiceParsesFreeDictionaryAndWiktionaryResponses() {
        val service = com.pulsenews.app.data.remote.DictionaryService()
        val freeDictJson = """
            [
              {
                "word": "ephemeral",
                "phonetic": "/ɪˈfɛm.ə.ɹəl/",
                "meanings": [
                  {
                    "partOfSpeech": "adjective",
                    "synonyms": ["transient", "fleeting"],
                    "definitions": [
                      {
                        "definition": "Lasting for a very short time.",
                        "example": "Fashions are ephemeral."
                      }
                    ]
                  }
                ]
              }
            ]
        """.trimIndent()
        val entry = service.parseFreeDictionaryJson(freeDictJson, "ephemeral")
        assertNotNull(entry)
        assertEquals("ephemeral", entry!!.word)
        assertEquals("/ɪˈfɛm.ə.ɹəl/", entry.phonetic)
        assertEquals("Adjective", entry.meanings.first().partOfSpeech)
        assertEquals("Lasting for a very short time.", entry.meanings.first().definitions.first().definition)
        assertTrue("transient" in entry.synonyms)

        val wiktJson = """
            {
              "en": [
                {
                  "partOfSpeech": "Noun",
                  "definitions": [
                    {
                      "definition": "<p>A <b>printed</b> sheet folded to form leaves of a book.</p>",
                      "examples": ["<p>An early <i>folio</i> edition.</p>"]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val wiktEntry = service.parseWiktionaryJson(wiktJson, "folio")
        assertNotNull(wiktEntry)
        assertEquals("Wiktionary", wiktEntry!!.sourceLabel)
        assertEquals("A printed sheet folded to form leaves of a book.", wiktEntry.meanings.first().definitions.first().definition)
    }

    @Test
    fun contextAwareWebLookupDisambiguatesAcronymsLikeMcx() {
        val headline = "Gold futures rally on MCX as Indian commodity traders eye bullion demand"
        val mcxIdx = headline.indexOf("MCX") + 1
        val mcxSpan = com.pulsenews.app.data.remote.WordLookupHelper.extractWordSpanAtOffset(headline, mcxIdx)
        assertNotNull(mcxSpan)
        assertEquals("MCX", mcxSpan!!.word)
        assertTrue(mcxSpan.preferWebLookup)

        val rallyIdx = headline.indexOf("rally") + 2
        val rallySpan = com.pulsenews.app.data.remote.WordLookupHelper.extractWordSpanAtOffset(headline, rallyIdx)
        assertNotNull(rallySpan)
        assertTrue(!rallySpan!!.preferWebLookup)

        val contextKeywords = com.pulsenews.app.data.remote.WordLookupHelper.extractContextKeywords(headline, "MCX")
        assertTrue("gold" in contextKeywords || "commodity" in contextKeywords || "indian" in contextKeywords)

        val service = com.pulsenews.app.data.remote.DictionaryService()
        val wikiSearchJson = """
            {
              "query": {
                "search": [
                  {
                    "title": "MCX",
                    "snippet": "MCX may refer to: 1110 in Roman numerals, ISO code, or an exchange."
                  },
                  {
                    "title": "ISO 4217",
                    "snippet": "ISO currency standard and related three-letter codes."
                  },
                  {
                    "title": "Multi Commodity Exchange",
                    "snippet": "Multi Commodity Exchange of India Limited (MCX) is a commodity derivatives exchange based in Mumbai for gold and silver bullion."
                  }
                ]
              }
            }
        """.trimIndent()
        val picked = service.pickBestWikipediaTitleFromSearchJson(wikiSearchJson, "MCX", contextKeywords)
        assertEquals("Multi Commodity Exchange", picked)

        val wikiSummaryJson = """
            {
              "type": "standard",
              "title": "Multi Commodity Exchange",
              "description": "Indian commodity derivatives exchange",
              "extract": "Multi Commodity Exchange of India Limited (MCX) is a commodity exchange based in India. It trades bullion, energy, and base metals futures.",
              "content_urls": {
                "mobile": { "page": "https://en.m.wikipedia.org/wiki/Multi_Commodity_Exchange" }
              }
            }
        """.trimIndent()
        val webEntry = service.parseWikipediaSummaryJson(wikiSummaryJson)
        assertNotNull(webEntry)
        assertEquals("Multi Commodity Exchange", webEntry!!.title)
        assertEquals("Indian commodity derivatives exchange", webEntry.subtitle)
        assertEquals("Wikipedia", webEntry.sourceLabel)
        assertEquals("https://en.m.wikipedia.org/wiki/Multi_Commodity_Exchange", webEntry.sourceUrl)

        val ddgJson = """
            {
              "Heading": "MCX",
              "Entity": "exchange",
              "AbstractText": "Multi Commodity Exchange of India Limited is India's largest commodity derivatives exchange.",
              "AbstractSource": "Wikipedia",
              "AbstractURL": "https://en.wikipedia.org/wiki/Multi_Commodity_Exchange"
            }
        """.trimIndent()
        val ddgEntry = service.parseDuckDuckGoJson(ddgJson, "MCX")
        assertNotNull(ddgEntry)
        assertEquals("Exchange", ddgEntry!!.subtitle)

        val searchUrl = com.pulsenews.app.data.remote.DictionaryService.buildWebSearchUrl("MCX")
        assertEquals("https://www.google.com/search?q=MCX", searchUrl)
    }

    @Test
    fun dictionaryStripsStubsAndQuotesAndWebLookupRejectsUnrelatedArticles() {
        val service = com.pulsenews.app.data.remote.DictionaryService()

        // 1. Wiktionary grammar-only stubs MUST be rejected and base word extracted
        val stubWiktJson = """
            {
              "en": [
                {
                  "partOfSpeech": "Verb",
                  "definitions": [
                    { "definition": "<span>simple past and past participle of <a>surge</a></span>" }
                  ]
                }
              ]
            }
        """.trimIndent()
        assertEquals(null, service.parseWiktionaryJson(stubWiktJson, "surged"))
        assertTrue(service.isStubOrQuoteDefinition("simple past and past participle of surge"))
        assertEquals("surge", service.extractFormOfBaseWord("simple past and past participle of surge"))
        assertEquals("market", service.extractFormOfBaseWord("plural of market"))

        // 2. Wiktionary embedded quotation sentences inside <dl><dd> MUST be stripped so only real meaning remains
        val quotedWiktJson = """
            {
              "en": [
                {
                  "partOfSpeech": "Noun",
                  "definitions": [
                    {
                      "definition": "A sudden, rapid upward movement.<dl><dd>The market saw a sharp surge yesterday.</dd></dl>"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val cleanEntry = service.parseWiktionaryJson(quotedWiktJson, "surge")
        assertNotNull(cleanEntry)
        assertEquals("A sudden, rapid upward movement.", cleanEntry!!.meanings.first().definitions.first().definition)

        // 3. Title-Case headline words MUST default to Dictionary (not Web Lookup) and extract adjacent words
        val titleCaseHeadline = "Gold Futures Rally As Inflation Drops"
        val rallySpan = com.pulsenews.app.data.remote.WordLookupHelper.extractWordSpanAtOffset(
            titleCaseHeadline,
            titleCaseHeadline.indexOf("Rally") + 2
        )
        assertNotNull(rallySpan)
        assertEquals("Rally", rallySpan!!.word)
        assertTrue(!rallySpan.preferWebLookup)
        assertEquals("Futures", rallySpan.prevWord)
        assertEquals("As", rallySpan.nextWord)

        // 4. Web Lookup MUST pick exact topic and NEVER let context keywords hijack to unrelated articles
        val inflationContext = com.pulsenews.app.data.remote.WordLookupHelper.extractContextKeywords(
            "2024 Indian general election voters worried about rising inflation and food prices",
            "inflation"
        )
        val hijackSearchJson = """
            {
              "query": {
                "search": [
                  {
                    "title": "2024 Indian general election",
                    "snippet": "Voters in the 2024 Indian general election cited inflation and food prices."
                  },
                  {
                    "title": "Inflation",
                    "snippet": "In economics, inflation is a general increase in the prices of goods and services."
                  }
                ]
              }
            }
        """.trimIndent()
        assertEquals("Inflation", service.pickBestWikipediaTitleFromSearchJson(hijackSearchJson, "inflation", inflationContext))
    }

    @Test
    fun webLookupFiltersMoviesSongsAndBooksUnlessExplicitlyRequested() {
        val service = com.pulsenews.app.data.remote.DictionaryService()

        // Looking up "Gravity" MUST skip films, songs, and novels and pick the physics concept
        val mediaHeavySearchJson = """
            {
              "query": {
                "search": [
                  {
                    "title": "Gravity (2013 film)",
                    "snippet": "Gravity is a 2013 science fiction thriller film directed by Alfonso Cuaron."
                  },
                  {
                    "title": "Gravity (John Mayer song)",
                    "snippet": "Gravity is a song by American rock musician John Mayer released as a single."
                  },
                  {
                    "title": "Gravity (novel)",
                    "snippet": "Gravity is a 1999 medical thriller novel by Tess Gerritsen."
                  },
                  {
                    "title": "Gravity",
                    "snippet": "Gravity is a fundamental interaction which causes mutual attraction between all things with mass."
                  }
                ]
              }
            }
        """.trimIndent()
        assertEquals("Gravity", service.pickBestWikipediaTitleFromSearchJson(mediaHeavySearchJson, "Gravity", emptySet()))

        // When only media exists and user did NOT ask for a movie/song/book, reject it instead of showing a movie!
        val movieOnlyJson = """
            {
              "query": {
                "search": [
                  {
                    "title": "Inception",
                    "snippet": "Inception is a 2010 science fiction action film written and directed by Christopher Nolan."
                  }
                ]
              }
            }
        """.trimIndent()
        assertEquals(null, service.pickBestWikipediaTitleFromSearchJson(movieOnlyJson, "Inception", emptySet()))

        // When user explicitly types "Inception movie", allow returning the movie!
        assertTrue(service.userExplicitlyAskedForMedia("Inception movie"))
        assertEquals("Inception", service.pickBestWikipediaTitleFromSearchJson(movieOnlyJson, "Inception movie", emptySet()))

        val movieEntry = com.pulsenews.app.data.remote.WebLookupEntry(
            title = "Inception",
            subtitle = "2010 film by Christopher Nolan",
            summary = "Inception is a 2010 science fiction action film written and directed by Christopher Nolan."
        )
        assertTrue(service.isEntertainmentMediaEntry(movieEntry))

        val exchangeEntry = com.pulsenews.app.data.remote.WebLookupEntry(
            title = "Multi Commodity Exchange",
            subtitle = "Indian commodity derivatives exchange",
            summary = "Multi Commodity Exchange of India Limited (MCX) is a commodity exchange based in India."
        )
        assertTrue(!service.isEntertainmentMediaEntry(exchangeEntry))
    }

    @Test
    fun securityUrlChecksBlockPrivateIpCredentialsAndLongUrls() {
        val urlSec = com.pulsenews.app.data.remote.UrlSecurity
        assertTrue(urlSec.isSafeExternalWebUrl("https://www.thehindu.com/news/national/feeder/default.rss"))
        assertFalse(urlSec.isSafeExternalWebUrl("https://user:secret@example.com/feed.xml"))
        assertFalse(urlSec.isSafeExternalWebUrl("http://127.0.0.1/admin"))
        assertFalse(urlSec.isSafeExternalWebUrl("http://169.254.169.254/latest/meta-data/"))
        assertFalse(urlSec.isSafeExternalWebUrl("http://[::ffff:127.0.0.1]/secret"))
        assertFalse(urlSec.isSafeExternalWebUrl("https://api.localhost/feed"))
        assertFalse(urlSec.isSafeExternalWebUrl("https://example.com/feed\r\nX-Injected: 1"))
        assertFalse(urlSec.isSafeExternalWebUrl("https://example.com/" + "a".repeat(2100)))

        assertTrue(urlSec.isPrivateAddress(java.net.InetAddress.getByName("127.0.0.1")))
        assertTrue(urlSec.isPrivateAddress(java.net.InetAddress.getByName("10.0.0.5")))
        assertTrue(urlSec.isPrivateAddress(java.net.InetAddress.getByName("172.16.4.1")))
        assertTrue(urlSec.isPrivateAddress(java.net.InetAddress.getByName("192.168.1.10")))
        assertTrue(urlSec.isPrivateAddress(java.net.InetAddress.getByName("100.64.1.2")))
        assertTrue(urlSec.isPrivateAddress(java.net.InetAddress.getByName("169.254.169.254")))
        assertFalse(urlSec.isPrivateAddress(java.net.InetAddress.getByName("8.8.8.8")))
    }

    @Test
    fun articleExtractorRespectsPaywallsAndPreservesCopyrightAttribution() {
        val extractor = ArticleExtractor()

        // Paywalled JSON-LD article (isAccessibleForFree=false) must NOT be extracted
        val paywalledHtml = """
            <html><head>
              <script type="application/ld+json">
                {"@context":"https://schema.org","@type":"NewsArticle","isAccessibleForFree":false,"articleBody":"Subscriber only investigative story with deep analysis across multiple regions."}
              </script>
            </head><body>
              <article><p>Subscriber only investigative story with deep analysis across multiple regions and exclusive interviews.</p></article>
            </body></html>
        """.trimIndent()
        assertEquals(null, extractor.extractFromHtml(paywalledHtml, "https://example.com/paid"))

        // Free article MUST preserve copyright & photo attribution lines (DMCA §1202 compliance)
        val freeHtml = """
            <html><head><title>Solar Milestone</title></head><body>
              <article>
                <p>Engineers commissioned a new grid-scale solar park across Gujarat this week, expanding renewable capacity by 400 megawatts for regional industries.</p>
                <p>Photo credit: Editorial Archive / All rights reserved © 2026 Regional News Network.</p>
              </article>
            </body></html>
        """.trimIndent()
        val extracted = extractor.extractFromHtml(freeHtml, "https://example.com/free")
        assertNotNull(extracted)
        assertTrue(extracted!!.fullText.contains("Photo credit:"))
        assertTrue(extracted.fullText.contains("All rights reserved"))
    }

    @Test
    fun uiModelLabelsContainNoThirdPartyTrademarks() {
        val forbidden = listOf("pinterest", "flipboard", "insta", "iphone", "google")
        val allLabels = com.pulsenews.app.domain.model.FeedLayoutMode.entries.map { it.label } +
            com.pulsenews.app.domain.model.FlipAnimationStyle.entries.flatMap { listOf(it.label, it.shortLabel, it.description) } +
            com.pulsenews.app.domain.model.AppColorPalette.entries.map { it.label }
        allLabels.forEach { text ->
            val lower = text.lowercase()
            forbidden.forEach { brand ->
                assertFalse("Found third-party brand '$brand' in UI label '$text'", lower.contains(brand))
            }
        }
    }

    @Test
    fun smartSearchExtractsTrendingTopicsAndReaderPersonaCelebratesIdentity() {
        val titles = listOf(
            "ISRO schedules next lunar rover test for autumn",
            "ISRO partners with universities on orbital telemetry",
            "Semiconductor plants expand across Gujarat and Tamil Nadu",
            "Global semiconductor demand lifts Asian exports",
            "RBI signals steady policy stance on inflation"
        )
        val trending = com.pulsenews.app.ui.components.extractTrendingFeedKeywords(titles, maxCount = 6)
        assertTrue("ISRO" in trending)
        assertTrue("Semiconductor" in trending)
        assertTrue(trending.size in 3..6)

        val emptyFallback = com.pulsenews.app.ui.components.extractTrendingFeedKeywords(emptyList(), maxCount = 5)
        assertEquals(5, emptyFallback.size)

        val streakPersona = com.pulsenews.app.ui.theme.readerPersonaInsight(streakDays = 9, totalReadCount = 20, totalMinutesRead = 80)
        assertTrue(streakPersona.contains("9-day streak"))

        val deepDivePersona = com.pulsenews.app.ui.theme.readerPersonaInsight(streakDays = 1, totalReadCount = 4, totalMinutesRead = 28)
        assertTrue(deepDivePersona.contains("Deep-Dive"))
    }
}
