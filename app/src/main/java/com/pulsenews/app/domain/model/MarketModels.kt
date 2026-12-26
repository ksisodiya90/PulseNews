package com.pulsenews.app.domain.model

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

enum class MarketAssetType(val label: String) {
    INDEX("Indices"),
    METAL("Metals"),
    STOCK("Stocks"),
    CRYPTO("Crypto"),
    FOREX("Forex")
}

@Immutable
data class MarketWatchItem(
    val symbol: String,
    val displayName: String,
    val shortLabel: String,
    val assetType: MarketAssetType,
    val unitLabel: String = "",
    val currencySymbol: String = "",
    val exchange: String = ""
) {
    val isGoldInr10g: Boolean get() = symbol == SYMBOL_GOLD_INR_10G
    val isSilverInrKg: Boolean get() = symbol == SYMBOL_SILVER_INR_KG

    fun toJson(): JSONObject = JSONObject().apply {
        put("symbol", symbol)
        put("displayName", displayName)
        put("shortLabel", shortLabel)
        put("assetType", assetType.name)
        put("unitLabel", unitLabel)
        put("currencySymbol", currencySymbol)
        put("exchange", exchange)
    }

    companion object {
        const val SYMBOL_GOLD_INR_10G = "GOLD_INR_10G"
        const val SYMBOL_SILVER_INR_KG = "SILVER_INR_KG"

        fun fromJson(obj: JSONObject): MarketWatchItem? {
            val symbol = obj.optString("symbol", "").trim()
            if (symbol.isBlank()) return null
            val type = runCatching {
                MarketAssetType.valueOf(obj.optString("assetType", MarketAssetType.STOCK.name))
            }.getOrDefault(MarketAssetType.STOCK)
            val displayName = obj.optString("displayName", symbol).ifBlank { symbol }
            val shortLabel = obj.optString("shortLabel", displayName).ifBlank { displayName }
            return MarketWatchItem(
                symbol = symbol,
                displayName = displayName,
                shortLabel = shortLabel,
                assetType = type,
                unitLabel = obj.optString("unitLabel", ""),
                currencySymbol = obj.optString("currencySymbol", ""),
                exchange = obj.optString("exchange", "")
            )
        }
    }
}

@Immutable
data class MarketQuote(
    val item: MarketWatchItem,
    val price: Double,
    val change: Double,
    val changePercent: Double,
    val sparkline: List<Double> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isPositive: Boolean get() = changePercent >= 0.0

    fun toJson(): JSONObject = JSONObject().apply {
        put("item", item.toJson())
        put("price", price)
        put("change", change)
        put("changePercent", changePercent)
        put("sparkline", JSONArray(sparkline))
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(obj: JSONObject): MarketQuote? {
            val itemObj = obj.optJSONObject("item") ?: return null
            val item = MarketWatchItem.fromJson(itemObj) ?: return null
            val price = obj.optDouble("price", Double.NaN)
            if (price.isNaN() || price <= 0.0) return null
            val change = obj.optDouble("change", 0.0).takeIf { !it.isNaN() } ?: 0.0
            val changePercent = obj.optDouble("changePercent", 0.0).takeIf { !it.isNaN() } ?: 0.0
            val sparkArr = obj.optJSONArray("sparkline")
            val sparkline = buildList {
                if (sparkArr != null) {
                    for (i in 0 until sparkArr.length()) {
                        val v = sparkArr.optDouble(i, Double.NaN)
                        if (!v.isNaN() && v > 0.0) add(v)
                    }
                }
            }
            val updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
            return MarketQuote(
                item = item,
                price = price,
                change = change,
                changePercent = changePercent,
                sparkline = sparkline,
                updatedAt = updatedAt
            )
        }
    }
}
