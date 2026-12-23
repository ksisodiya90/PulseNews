package com.pulsenews.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pulsenews.app.domain.model.HealthStatus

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
    val guid: String,
    val title: String,
    val link: String,
    val summary: String,
    val contentText: String,
    val author: String?,
    val imageUrl: String?,
    val publishedAt: Long,
    val readTimeMinutes: Int,
    val isRead: Boolean = false,
    val isBookmarked: Boolean = false
)
