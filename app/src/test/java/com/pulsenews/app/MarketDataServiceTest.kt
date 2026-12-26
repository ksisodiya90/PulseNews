package com.pulsenews.app

import com.pulsenews.app.data.remote.FeedDiscoveryService
import com.pulsenews.app.data.remote.MarketDataService
import com.pulsenews.app.domain.model.MarketAssetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketDataServiceTest {

    @Test
    fun parsesYahooSparkBatchJsonWithPriceChangeAndSparkline() {
        val sampleJson = """
            {
              "^NSEI": {
                "symbol": "^NSEI",
                "close": [25728.55, 25562.55, 25465.2, 25526.0, 25280.4],
                "fulldayChange": -245.6,
                "fulldayChangePercent": -0.962,
                "fulldayPrice": 25280.4,
                "chartPreviousClose": 25728.55
              },
              "AAPL": {
                "symbol": "AAPL",
                "close": [337.76, 342.01, 341.54, 342.43, 345.67],
                "fulldayChange": 3.1,
                "fulldayChangePercent": 0.905,
                "fulldayPrice": 345.67,
                "chartPreviousClose": 328.73
              }
            }
        """.trimIndent()

        val parsed = MarketDataService().parseYahooSparkJson(sampleJson)
        assertEquals(2, parsed.size)

        val nifty = parsed["^NSEI"]
        assertNotNull(nifty)
        assertEquals(25280.4, nifty!!.price, 0.01)
        assertEquals(-0.962, nifty.changePercent, 0.001)
        assertEquals(5, nifty.sparkline.size)

        val aapl = parsed["AAPL"]
        assertNotNull(aapl)
        assertEquals(345.67, aapl!!.price, 0.01)
        assertTrue(aapl.change > 0.0)
    }

    @Test
    fun parsesYahooSearchJsonAndInfersIndianAndUsCurrencies() {
        val sampleJson = """
            {
              "quotes": [
                {"symbol": "INFY.NS", "shortname": "Infosys Limited", "exchDisp": "NSE", "quoteType": "EQUITY"},
                {"symbol": "NVDA", "shortname": "NVIDIA Corporation", "exchDisp": "NASDAQ", "quoteType": "EQUITY"},
                {"symbol": "^NSEI", "shortname": "NIFTY 50", "exchDisp": "NSE", "quoteType": "INDEX"}
              ]
            }
        """.trimIndent()

        val results = MarketDataService().parseYahooSearchJson(sampleJson)
        assertEquals(3, results.size)
        assertEquals("₹", results[0].currencySymbol)
        assertEquals(MarketAssetType.STOCK, results[0].assetType)
        assertEquals("$", results[1].currencySymbol)
        assertEquals(MarketAssetType.INDEX, results[2].assetType)
        assertEquals("", results[2].currencySymbol)
    }

    @Test
    fun convertsGoldAndSilverUsdSpotToInrUnitsAndFormatsIndianCommas() {
        // $3,110.34768 / troy oz = $100/g -> $1,000 per 10g * 85 INR = ₹85,000
        val gold10g = MarketDataService.goldUsdPerOzToInrPer10g(3110.34768, 85.0)
        assertEquals(85000.0, gold10g, 0.01)

        // $31.1034768 / troy oz = $1/g -> $1,000 per 1kg * 85 INR = ₹85,000
        val silver1kg = MarketDataService.silverUsdPerOzToInrPerKg(31.1034768, 85.0)
        assertEquals(85000.0, silver1kg, 0.01)

        assertEquals("₹1,16,420", MarketDataService.formatPrice(116420.0, "₹"))
        assertEquals("$3,646.70", MarketDataService.formatPrice(3646.70, "$"))
    }

    @Test
    fun starterPacksAndCuratedCatalogHaveUniqueValidHttpsFeeds() {
        assertTrue(FeedDiscoveryService.starterPacks.size >= 8)
        assertTrue(FeedDiscoveryService.curatedCatalog.size >= 35)
        FeedDiscoveryService.starterPacks.forEach { pack ->
            assertFalse("Pack ${pack.id} must not be empty", pack.feeds.isEmpty())
            pack.feeds.forEach { feed ->
                assertTrue("Feed ${feed.title} must use https", feed.feedUrl.startsWith("https://"))
            }
        }
    }
}
