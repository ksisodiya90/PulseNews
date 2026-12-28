package com.pulsenews.app.domain.model

enum class HealthStatus {
    HEALTHY,
    DEGRADED,
    ERROR,
    UNKNOWN
}

enum class NewsRegion(val label: String) {
    INDIA("India"),
    INTERNATIONAL("International"),
    LOCAL("Local")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED Black")
}

enum class AppColorPalette(
    val label: String,
    val isMattePastel: Boolean = false
) {
    DYNAMIC("Material You"),
    PASTEL_PINK("Matte Pink", isMattePastel = true),
    PASTEL_YELLOW("Matte Yellow", isMattePastel = true),
    PASTEL_GREEN("Matte Green", isMattePastel = true),
    PASTEL_BLUE("Matte Blue", isMattePastel = true),
    PASTEL_BLACK("Matte Graphite", isMattePastel = true),
    COBALT("Editorial Cobalt"),
    CRIMSON("Crimson Ink"),
    EMERALD("Emerald Pulse"),
    APRICOT("Sunset Apricot"),
    IRIS("Royal Iris")
}

enum class AppFontFamily(
    val label: String,
    val tagline: String
) {
    SYSTEM("System", "Native Android default"),
    PLUS_JAKARTA("Plus Jakarta", "Modern geometric sans"),
    NEWSREADER("Newsreader", "Editorial newspaper serif"),
    LORA("Lora", "Warm literary book serif"),
    SPACE_GROTESK("Space Grotesk", "Crisp neo-grotesque"),
    JETBRAINS_MONO("JetBrains Mono", "Clean technical mono")
}

enum class FeedLayoutMode(val label: String) {
    BIG_LIST("Big List"),
    SMALL_LIST("Small List"),
    GRID("Grid"),
    STAGGERED_GRID("Pinterest")
}

enum class FlipAnimationStyle(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    FLIPBOARD(
        label = "Flipboard Fold",
        shortLabel = "Flipboard",
        description = "3D magazine page-turn with depth shading"
    ),
    FLIP_CLOCK(
        label = "Flip Clock",
        shortLabel = "Flip Clock",
        description = "Crisp mechanical split-flap hinge snap"
    ),
    REELS(
        label = "Insta Reels",
        shortLabel = "Reels",
        description = "Silky vertical momentum swipe & snap"
    ),
    CARD_DECK(
        label = "Card Deck",
        shortLabel = "Deck",
        description = "Layered 3D stack rising into focus"
    )
}

data class DiscoveredFeed(
    val title: String,
    val feedUrl: String,
    val siteUrl: String = "",
    val description: String = "",
    val category: String = "General",
    val region: NewsRegion = NewsRegion.INTERNATIONAL,
    val cityName: String? = null,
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
    val healthReport: FeedHealthReport,
    val notModified: Boolean = false,
    val etag: String? = null,
    val lastModified: String? = null
)

@androidx.compose.runtime.Immutable
data class ArticleHighlight(
    val id: String,
    val articleId: Long,
    val articleTitle: String,
    val sourceTitle: String,
    val articleUrl: String,
    val quoteText: String,
    val createdAt: Long = System.currentTimeMillis()
)

@androidx.compose.runtime.Immutable
data class ReadingStats(
    val totalReadCount: Int = 0,
    val totalMinutesRead: Int = 0,
    val streakDays: Int = 0,
    val lastReadDayKey: String = ""
)
