package com.pulsenews.app.domain.model

enum class HealthStatus {
    HEALTHY,
    DEGRADED,
    ERROR,
    UNKNOWN
}

data class DiscoveredFeed(
    val title: String,
    val feedUrl: String,
    val siteUrl: String = "",
    val description: String = "",
    val category: String = "General",
    val iconUrl: String? = null,
    val subscriberCount: Int? = null,
    val isFromOnlineSearch: Boolean = false
)

data class ParsedArticle(
    val guid: String,
    val title: String,
    val link: String,
    val summary: String,
    val contentText: String,
    val author: String?,
    val imageUrl: String?,
    val publishedAt: Long,
    val readTimeMinutes: Int
)

data class ParsedFeed(
    val title: String,
    val description: String,
    val siteUrl: String,
    val iconUrl: String?,
    val articles: List<ParsedArticle>
)

data class FeedHealthReport(
    val feedUrl: String,
    val status: HealthStatus,
    val httpCode: Int?,
    val latencyMs: Long,
    val articleCount: Int,
    val errorMessage: String?,
    val checkedAt: Long = System.currentTimeMillis()
)

data class FeedFetchResult(
    val resolvedFeedUrl: String,
    val parsedFeed: ParsedFeed?,
    val healthReport: FeedHealthReport
)
