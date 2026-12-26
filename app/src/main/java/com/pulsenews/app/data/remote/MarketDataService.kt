package com.pulsenews.app.data.remote

import com.pulsenews.app.domain.model.MarketAssetType
import com.pulsenews.app.domain.model.MarketQuote
import com.pulsenews.app.domain.model.MarketWatchItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Fetches live market quotes for Stocks, Indices, Forex, Crypto, Gold & Silver using
 * batched HTTPS-only requests (Yahoo Finance spark API + gold-api.com + open.er-api.com fallbacks).
 * Zero API keys required, bounded response sizes, and full SSRF protection via [UrlSecurity].
 */
class MarketDataService(
    private val client: OkHttpClient = RssNetworkService.defaultOkHttpClient()
) {
    internal data class RawSparkData(
        val symbol: String,
        val price: Double,
        val change: Double,
        val changePercent: Double,
        val sparkline: List<Double>
    )

    companion object {
        private const val TROY_OZ_TO_GRAMS = 31.1034768
        private const val BROWSER_UA =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        val defaultWatchlist: List<MarketWatchItem> = listOf(
            MarketWatchItem(
                symbol = "^NSEI",
                displayName = "NIFTY 50",
                shortLabel = "NIFTY 50",
                assetType = MarketAssetType.INDEX,
                exchange = "NSE"
            ),
            MarketWatchItem(
                symbol = "^BSESN",
                displayName = "BSE SENSEX",
                shortLabel = "SENSEX",
                assetType = MarketAssetType.INDEX,
                exchange = "BSE"
            ),
            MarketWatchItem(
                symbol = MarketWatchItem.SYMBOL_GOLD_INR_10G,
                displayName = "Gold 24K",
                shortLabel = "GOLD",
                assetType = MarketAssetType.METAL,
                unitLabel = "10g",
                currencySymbol = "₹",
                exchange = "Bullion"
            ),
            MarketWatchItem(
                symbol = MarketWatchItem.SYMBOL_SILVER_INR_KG,
                displayName = "Silver",
                shortLabel = "SILVER",
                assetType = MarketAssetType.METAL,
                unitLabel = "1kg",
                currencySymbol = "₹",
                exchange = "Bullion"
            ),
            MarketWatchItem(
                symbol = "^GSPC",
                displayName = "S&P 500",
                shortLabel = "S&P 500",
                assetType = MarketAssetType.INDEX,
                exchange = "US"
            ),
            MarketWatchItem(
                symbol = "RELIANCE.NS",
                displayName = "Reliance Industries",
                shortLabel = "RELIANCE",
                assetType = MarketAssetType.STOCK,
                currencySymbol = "₹",
                exchange = "NSE"
            ),
            MarketWatchItem(
                symbol = "AAPL",
                displayName = "Apple Inc.",
                shortLabel = "AAPL",
                assetType = MarketAssetType.STOCK,
                currencySymbol = "$",
                exchange = "NASDAQ"
            )
        )

        val curatedCatalog: List<MarketWatchItem> = listOf(
            // Precious Metals & Commodities
            MarketWatchItem(MarketWatchItem.SYMBOL_GOLD_INR_10G, "Gold 24K (INR)", "GOLD", MarketAssetType.METAL, "10g", "₹", "Bullion"),
            MarketWatchItem(MarketWatchItem.SYMBOL_SILVER_INR_KG, "Silver (INR)", "SILVER", MarketAssetType.METAL, "1kg", "₹", "Bullion"),
            MarketWatchItem("GC=F", "Gold Futures (USD)", "GOLD $", MarketAssetType.METAL, "oz", "$", "COMEX"),
            MarketWatchItem("SI=F", "Silver Futures (USD)", "SILVER $", MarketAssetType.METAL, "oz", "$", "COMEX"),
            MarketWatchItem("CL=F", "Crude Oil WTI", "CRUDE", MarketAssetType.METAL, "bbl", "$", "NYMEX"),

            // Indian Indices
            MarketWatchItem("^NSEI", "NIFTY 50", "NIFTY 50", MarketAssetType.INDEX, exchange = "NSE"),
            MarketWatchItem("^BSESN", "BSE SENSEX", "SENSEX", MarketAssetType.INDEX, exchange = "BSE"),
            MarketWatchItem("^NSEBANK", "NIFTY Bank", "BANKNIFTY", MarketAssetType.INDEX, exchange = "NSE"),
            MarketWatchItem("^CNXIT", "NIFTY IT", "NIFTY IT", MarketAssetType.INDEX, exchange = "NSE"),
            MarketWatchItem("^INDIAVIX", "India VIX", "VIX", MarketAssetType.INDEX, exchange = "NSE"),

            // Global Indices
            MarketWatchItem("^GSPC", "S&P 500", "S&P 500", MarketAssetType.INDEX, exchange = "US"),
            MarketWatchItem("^IXIC", "NASDAQ Composite", "NASDAQ", MarketAssetType.INDEX, exchange = "US"),
            MarketWatchItem("^DJI", "Dow Jones 30", "DOW 30", MarketAssetType.INDEX, exchange = "US"),
            MarketWatchItem("^FTSE", "FTSE 100", "FTSE", MarketAssetType.INDEX, exchange = "LSE"),
            MarketWatchItem("^N225", "Nikkei 225", "NIKKEI", MarketAssetType.INDEX, exchange = "TSE"),

            // Popular Indian Stocks (NSE)
            MarketWatchItem("RELIANCE.NS", "Reliance Industries", "RELIANCE", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("TCS.NS", "Tata Consultancy Services", "TCS", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("HDFCBANK.NS", "HDFC Bank", "HDFCBANK", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("INFY.NS", "Infosys", "INFY", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("ICICIBANK.NS", "ICICI Bank", "ICICIBANK", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("SBIN.NS", "State Bank of India", "SBIN", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("BHARTIARTL.NS", "Bharti Airtel", "AIRTEL", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("ITC.NS", "ITC Limited", "ITC", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("LT.NS", "Larsen & Toubro", "L&T", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("BAJFINANCE.NS", "Bajaj Finance", "BAJFIN", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("WIPRO.NS", "Wipro", "WIPRO", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("MARUTI.NS", "Maruti Suzuki", "MARUTI", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("SUNPHARMA.NS", "Sun Pharma", "SUNPHARMA", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("HCLTECH.NS", "HCL Technologies", "HCLTECH", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),
            MarketWatchItem("TITAN.NS", "Titan Company", "TITAN", MarketAssetType.STOCK, currencySymbol = "₹", exchange = "NSE"),

            // Popular Global Stocks
            MarketWatchItem("AAPL", "Apple Inc.", "AAPL", MarketAssetType.STOCK, currencySymbol = "$", exchange = "NASDAQ"),
            MarketWatchItem("GOOGL", "Alphabet (Google)", "GOOGL", MarketAssetType.STOCK, currencySymbol = "$", exchange = "NASDAQ"),
            MarketWatchItem("MSFT", "Microsoft", "MSFT", MarketAssetType.STOCK, currencySymbol = "$", exchange = "NASDAQ"),
            MarketWatchItem("NVDA", "NVIDIA", "NVDA", MarketAssetType.STOCK, currencySymbol = "$", exchange = "NASDAQ"),
            MarketWatchItem("AMZN", "Amazon", "AMZN", MarketAssetType.STOCK, currencySymbol = "$", exchange = "NASDAQ"),
            MarketWatchItem("TSLA", "Tesla", "TSLA", MarketAssetType.STOCK, currencySymbol = "$", exchange = "NASDAQ"),
            MarketWatchItem("META", "Meta Platforms", "META", MarketAssetType.STOCK, currencySymbol = "$", exchange = "NASDAQ"),

            // Forex & Crypto
            MarketWatchItem("USDINR=X", "US Dollar / INR", "USD/INR", MarketAssetType.FOREX, currencySymbol = "₹", exchange = "FX"),
            MarketWatchItem("BTC-USD", "Bitcoin", "BTC", MarketAssetType.CRYPTO, currencySymbol = "$", exchange = "Crypto"),
            MarketWatchItem("ETH-USD", "Ethereum", "ETH", MarketAssetType.CRYPTO, currencySymbol = "$", exchange = "Crypto")
        )

        /**
         * Converts troy-ounce USD Gold spot price into Indian 24K Gold price per 10 grams (INR).
         */
        fun goldUsdPerOzToInrPer10g(goldUsdPerOz: Double, usdToInr: Double): Double {
            return (goldUsdPerOz / TROY_OZ_TO_GRAMS) * 10.0 * usdToInr
        }

        /**
         * Converts troy-ounce USD Silver spot price into Indian Silver price per 1 kg (INR).
         */
        fun silverUsdPerOzToInrPerKg(silverUsdPerOz: Double, usdToInr: Double): Double {
            return (silverUsdPerOz / TROY_OZ_TO_GRAMS) * 1000.0 * usdToInr
        }

        fun formatPrice(price: Double, currencySymbol: String): String {
            val isInr = currencySymbol == "₹"
            val formatted = if (isInr && price >= 1000.0) {
                formatIndianNumber(price, decimals = if (price >= 10000.0) 0 else 2)
            } else if (price >= 10000.0) {
                String.format(Locale.US, "%,.0f", price)
            } else if (price >= 100.0) {
                String.format(Locale.US, "%,.2f", price)
            } else {
                String.format(Locale.US, "%,.2f", price)
            }
            return "$currencySymbol$formatted"
        }

        fun formatIndianNumber(value: Double, decimals: Int = 0): String {
            val negative = value < 0
            val absVal = abs(value)
            val roundedInt = if (decimals == 0) absVal.roundToLong() else absVal.toLong()
            val intStr = roundedInt.toString()
            val grouped = if (intStr.length <= 3) {
                intStr
            } else {
                val last3 = intStr.takeLast(3)
                val rest = intStr.dropLast(3)
                val sb = StringBuilder()
                val mod = rest.length % 2
                if (mod != 0) {
                    sb.append(rest.substring(0, mod)).append(',')
                }
                var i = mod
                while (i < rest.length) {
                    sb.append(rest.substring(i, i + 2)).append(',')
                    i += 2
                }
                sb.append(last3)
                sb.toString()
            }
            val frac = if (decimals > 0) {
                val fracPart = absVal - absVal.toLong()
                val fmt = String.format(Locale.US, "%.${decimals}f", fracPart).removePrefix("0")
                fmt
            } else {
                ""
            }
            return (if (negative) "-" else "") + grouped + frac
        }
    }

    suspend fun fetchQuotes(watchlist: List<MarketWatchItem>): List<MarketQuote> = withContext(Dispatchers.IO) {
        if (watchlist.isEmpty()) return@withContext emptyList()

        val needsInrMetals = watchlist.any { it.isGoldInr10g || it.isSilverInrKg }
        val yahooSymbols = linkedSetOf<String>()
        watchlist.forEach { item ->
            when {
                item.isGoldInr10g -> {
                    yahooSymbols.add("GC=F")
                    yahooSymbols.add("USDINR=X")
                }
                item.isSilverInrKg -> {
                    yahooSymbols.add("SI=F")
                    yahooSymbols.add("USDINR=X")
                }
                else -> yahooSymbols.add(item.symbol)
            }
        }

        val sparkMap = mutableMapOf<String, RawSparkData>()
        yahooSymbols.chunked(15).forEach { chunk ->
            sparkMap.putAll(fetchYahooSparkBatch(chunk))
        }

        var usdInrRate = sparkMap["USDINR=X"]?.price ?: 0.0
        var liveGoldUsd = sparkMap["GC=F"]?.price ?: 0.0
        var liveSilverUsd = sparkMap["SI=F"]?.price ?: 0.0

        if (needsInrMetals) {
            if (usdInrRate <= 0.0) {
                usdInrRate = fetchUsdToInrFallback() ?: 85.0
            }
            // Prefer ultra-fresh spot bullion price from gold-api.com when reachable
            fetchGoldApiSpot("XAU")?.let { if (it > 0.0) liveGoldUsd = it }
            fetchGoldApiSpot("XAG")?.let { if (it > 0.0) liveSilverUsd = it }
        }

        val now = System.currentTimeMillis()
        watchlist.mapNotNull { item ->
            when {
                item.isGoldInr10g -> {
                    if (liveGoldUsd <= 0.0 || usdInrRate <= 0.0) return@mapNotNull null
                    val raw = sparkMap["GC=F"]
                    val inrPrice = goldUsdPerOzToInrPer10g(liveGoldUsd, usdInrRate)
                    val pct = raw?.changePercent ?: 0.0
                    val changeInr = inrPrice * (pct / 100.0)
                    val sparkInr = raw?.sparkline?.map { goldUsdPerOzToInrPer10g(it, usdInrRate) } ?: emptyList()
                    MarketQuote(
                        item = item,
                        price = inrPrice,
                        change = changeInr,
                        changePercent = pct,
                        sparkline = sparkInr,
                        updatedAt = now
                    )
                }
                item.isSilverInrKg -> {
                    if (liveSilverUsd <= 0.0 || usdInrRate <= 0.0) return@mapNotNull null
                    val raw = sparkMap["SI=F"]
                    val inrPrice = silverUsdPerOzToInrPerKg(liveSilverUsd, usdInrRate)
                    val pct = raw?.changePercent ?: 0.0
                    val changeInr = inrPrice * (pct / 100.0)
                    val sparkInr = raw?.sparkline?.map { silverUsdPerOzToInrPerKg(it, usdInrRate) } ?: emptyList()
                    MarketQuote(
                        item = item,
                        price = inrPrice,
                        change = changeInr,
                        changePercent = pct,
                        sparkline = sparkInr,
                        updatedAt = now
                    )
                }
                else -> {
                    val raw = sparkMap[item.symbol] ?: return@mapNotNull null
                    MarketQuote(
                        item = item,
                        price = raw.price,
                        change = raw.change,
                        changePercent = raw.changePercent,
                        sparkline = raw.sparkline,
                        updatedAt = now
                    )
                }
            }
        }
    }

    suspend fun searchSymbols(query: String): List<MarketWatchItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext curatedCatalog

        val results = mutableListOf<MarketWatchItem>()
        val seen = mutableSetOf<String>()
        fun addUnique(item: MarketWatchItem) {
            if (seen.add(item.symbol.uppercase())) {
                results.add(item)
            }
        }

        // 1. Instant local matches from curated catalog
        curatedCatalog.filter {
            it.displayName.contains(trimmed, ignoreCase = true) ||
                it.shortLabel.contains(trimmed, ignoreCase = true) ||
                it.symbol.contains(trimmed, ignoreCase = true) ||
                it.assetType.label.contains(trimmed, ignoreCase = true) ||
                it.exchange.contains(trimmed, ignoreCase = true)
        }.forEach(::addUnique)

        // 2. Live Yahoo Finance symbol search
        searchYahooSymbols(trimmed).forEach(::addUnique)

        // 3. Always allow adding a direct ticker symbol if the user typed a valid symbol token
        if (trimmed.length in 1..15 && Regex("^[A-Za-z0-9.^=\\-]+$").matches(trimmed)) {
            val upper = trimmed.uppercase()
            val guessedCurrency = if (upper.endsWith(".NS") || upper.endsWith(".BO")) "₹" else "$"
            val guessedType = when {
                upper.startsWith("^") -> MarketAssetType.INDEX
                upper.endsWith("=F") -> MarketAssetType.METAL
                upper.endsWith("=X") -> MarketAssetType.FOREX
                upper.endsWith("-USD") -> MarketAssetType.CRYPTO
                else -> MarketAssetType.STOCK
            }
            addUnique(
                MarketWatchItem(
                    symbol = upper,
                    displayName = upper,
                    shortLabel = upper.substringBefore(".").removePrefix("^"),
                    assetType = guessedType,
                    currencySymbol = if (guessedType == MarketAssetType.INDEX) "" else guessedCurrency,
                    exchange = if (upper.endsWith(".NS")) "NSE" else if (upper.endsWith(".BO")) "BSE" else "Custom"
                )
            )
            // Convenience NSE variant when user enters a bare stock symbol like "ZOMATO" or "TATASTEEL"
            if (!upper.contains(".") && !upper.startsWith("^") && !upper.contains("=") && !upper.contains("-")) {
                addUnique(
                    MarketWatchItem(
                        symbol = "$upper.NS",
                        displayName = "$upper (NSE India)",
                        shortLabel = upper,
                        assetType = MarketAssetType.STOCK,
                        currencySymbol = "₹",
                        exchange = "NSE"
                    )
                )
            }
        }

        results
    }

    private fun fetchYahooSparkBatch(symbols: List<String>): Map<String, RawSparkData> {
        val joined = symbols.joinToString(",")
        val hosts = listOf("query1.finance.yahoo.com", "query2.finance.yahoo.com")
        for (host in hosts) {
            val url = "https://$host/v8/finance/spark".toHttpUrl().newBuilder()
                .addQueryParameter("symbols", joined)
                .addQueryParameter("range", "5d")
                .addQueryParameter("interval", "1d")
                .build()
                .toString()
            if (!UrlSecurity.isSafeNetworkTarget(url)) continue
            val parsed = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", BROWSER_UA)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching null
                    val body = UrlSecurity.readBoundedString(response.body, UrlSecurity.MAX_FEED_BYTES)
                    parseYahooSparkJson(body)
                }
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        return emptyMap()
    }

    internal fun parseYahooSparkJson(json: String): Map<String, RawSparkData> {
        if (json.isBlank()) return emptyMap()
        val root = JSONObject(json)
        val out = mutableMapOf<String, RawSparkData>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val obj = root.optJSONObject(key) ?: continue
            val symbol = obj.optString("symbol", key).ifBlank { key }
            val closesArr = obj.optJSONArray("close")
            val sparkline = buildList {
                if (closesArr != null) {
                    for (i in 0 until closesArr.length()) {
                        val v = closesArr.optDouble(i, Double.NaN)
                        if (!v.isNaN() && v > 0.0) add(v)
                    }
                }
            }
            val fullPrice = obj.optDouble("fulldayPrice", Double.NaN)
            val price = when {
                !fullPrice.isNaN() && fullPrice > 0.0 -> fullPrice
                sparkline.isNotEmpty() -> sparkline.last()
                else -> Double.NaN
            }
            if (price.isNaN() || price <= 0.0) continue

            val rawChange = obj.optDouble("fulldayChange", Double.NaN)
            val rawPct = obj.optDouble("fulldayChangePercent", Double.NaN)
            val prevClose = obj.optDouble("chartPreviousClose", Double.NaN)
                .takeIf { !it.isNaN() && it > 0.0 }
                ?: if (sparkline.size >= 2) sparkline[sparkline.size - 2] else price

            val change = if (!rawChange.isNaN()) rawChange else (price - prevClose)
            val changePct = if (!rawPct.isNaN()) rawPct
            else if (prevClose > 0.0) ((price - prevClose) / prevClose) * 100.0 else 0.0

            out[symbol] = RawSparkData(
                symbol = symbol,
                price = price,
                change = change,
                changePercent = changePct,
                sparkline = sparkline
            )
        }
        return out
    }

    private fun fetchGoldApiSpot(metalCode: String): Double? {
        val url = "https://api.gold-api.com/price/$metalCode"
        if (!UrlSecurity.isSafeNetworkTarget(url)) return null
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "PulseNews/8.0 (Android)")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = UrlSecurity.readBoundedString(response.body, 256 * 1024)
                val price = JSONObject(body).optDouble("price", Double.NaN)
                price.takeIf { !it.isNaN() && it > 0.0 }
            }
        }.getOrNull()
    }

    private fun fetchUsdToInrFallback(): Double? {
        val url = "https://open.er-api.com/v6/latest/USD"
        if (!UrlSecurity.isSafeNetworkTarget(url)) return null
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "PulseNews/8.0 (Android)")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = UrlSecurity.readBoundedString(response.body, 256 * 1024)
                val inr = JSONObject(body).optJSONObject("rates")?.optDouble("INR", Double.NaN) ?: Double.NaN
                inr.takeIf { !it.isNaN() && it > 0.0 }
            }
        }.getOrNull()
    }

    private fun searchYahooSymbols(query: String): List<MarketWatchItem> {
        val hosts = listOf("query1.finance.yahoo.com", "query2.finance.yahoo.com")
        for (host in hosts) {
            val url = "https://$host/v1/finance/search".toHttpUrl().newBuilder()
                .addQueryParameter("q", query)
                .addQueryParameter("quotesCount", "10")
                .addQueryParameter("newsCount", "0")
                .build()
                .toString()
            if (!UrlSecurity.isSafeNetworkTarget(url)) continue
            val parsed = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", BROWSER_UA)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching null
                    val body = UrlSecurity.readBoundedString(response.body, UrlSecurity.MAX_FEED_BYTES)
                    parseYahooSearchJson(body)
                }
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        return emptyList()
    }

    internal fun parseYahooSearchJson(json: String): List<MarketWatchItem> {
        if (json.isBlank()) return emptyList()
        val quotes = JSONObject(json).optJSONArray("quotes") ?: return emptyList()
        val out = mutableListOf<MarketWatchItem>()
        for (i in 0 until quotes.length()) {
            val q = quotes.optJSONObject(i) ?: continue
            val symbol = q.optString("symbol", "").trim()
            if (symbol.isBlank()) continue
            val quoteType = q.optString("quoteType", "").uppercase()
            val assetType = when (quoteType) {
                "INDEX" -> MarketAssetType.INDEX
                "FUTURE" -> MarketAssetType.METAL
                "CURRENCY" -> MarketAssetType.FOREX
                "CRYPTOCURRENCY" -> MarketAssetType.CRYPTO
                "EQUITY", "ETF" -> MarketAssetType.STOCK
                else -> continue
            }
            val name = q.optString("shortname", "").ifBlank {
                q.optString("longname", symbol)
            }.trim()
            val exch = q.optString("exchDisp", q.optString("exchange", "")).trim()
            val isIndian = symbol.endsWith(".NS", true) || symbol.endsWith(".BO", true) ||
                exch.equals("NSE", true) || exch.equals("BSE", true)
            val currency = when {
                assetType == MarketAssetType.INDEX -> ""
                isIndian -> "₹"
                else -> "$"
            }
            val shortLabel = symbol.substringBefore(".").removePrefix("^").take(12)
            out.add(
                MarketWatchItem(
                    symbol = symbol,
                    displayName = name,
                    shortLabel = shortLabel,
                    assetType = assetType,
                    currencySymbol = currency,
                    exchange = exch
                )
            )
        }
        return out
    }
}
