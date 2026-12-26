package com.pulsenews.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pulsenews.app.domain.model.HealthStatus
import com.pulsenews.app.domain.model.NewsRegion

@Entity(
    tableName = "rss_sources",
    indices = [Index(value = ["feedUrl"], unique = true)]
)
data class RssSourceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val feedUrl: String,
    val siteUrl: String = "",
    val description: String = "",
    val category: String = "General",
    val region: String = NewsRegion.INTERNATIONAL.name,
    val cityName: String? = null,
    val iconUrl: String? = null,
    val healthStatus: String = HealthStatus.UNKNOWN.name,
    val lastHttpCode: Int? = null,
    val lastLatencyMs: Long? = null,
    val lastErrorMessage: String? = null,
    val lastCheckedAt: Long? = null,
    val articleCount: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
) {
    val healthEnum: HealthStatus
        get() = runCatching { HealthStatus.valueOf(healthStatus) }.getOrDefault(HealthStatus.UNKNOWN)

    val regionEnum: NewsRegion
        get() = runCatching { NewsRegion.valueOf(region) }.getOrDefault(NewsRegion.INTERNATIONAL)
}

@Entity(
    tableName = "articles",
    foreignKeys = [
        ForeignKey(
            entity = RssSourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sourceId"]),
        Index(value = ["publishedAt"]),
        Index(value = ["sourceRegion"]),
        Index(value = ["sourceId", "guid"], unique = true)
    ]
)
data class ArticleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sourceId: Long,
    val sourceTitle: String,
    val sourceIconUrl: String?,
    val sourceCategory: String,
    val sourceRegion: String = NewsRegion.INTERNATIONAL.name,
    val cityName: String? = null,
    val guid: String,
    val title: String,
    val link: String,
    val summary: String,
    val contentText: String,
    val fullContentText: String? = null,
    val fullContentFetched: Boolean = false,
    val author: String?,
    val imageUrl: String?,
    val publishedAt: Long,
    val readTimeMinutes: Int,
    val isRead: Boolean = false,
    val isBookmarked: Boolean = false,
    val readingList: String = "Saved",
    val mediaVideoUrl: String? = null
) {
    val regionEnum: NewsRegion
        get() = runCatching { NewsRegion.valueOf(sourceRegion) }.getOrDefault(NewsRegion.INTERNATIONAL)

    val readableBody: String
        get() = fullContentText?.takeIf { it.length > contentText.length } ?: contentText
}
