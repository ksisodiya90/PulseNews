package com.pulsenews.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RssSourceDao {
    @Query("SELECT * FROM rss_sources ORDER BY addedAt DESC")
    fun observeAllSources(): Flow<List<RssSourceEntity>>

    @Query("SELECT * FROM rss_sources ORDER BY addedAt DESC")
    suspend fun getAllSources(): List<RssSourceEntity>

    @Query("SELECT * FROM rss_sources WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RssSourceEntity?

    @Query("SELECT * FROM rss_sources WHERE feedUrl = :feedUrl LIMIT 1")
    suspend fun getByFeedUrl(feedUrl: String): RssSourceEntity?

    @Query("SELECT * FROM rss_sources WHERE region = 'LOCAL'")
    suspend fun getLocalSources(): List<RssSourceEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(source: RssSourceEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(sources: List<RssSourceEntity>): List<Long>

    @Query(
        """
        UPDATE rss_sources
        SET healthStatus = :healthStatus,
            lastHttpCode = :httpCode,
            lastLatencyMs = :latencyMs,
            lastErrorMessage = :errorMessage,
            lastCheckedAt = :checkedAt,
            articleCount = :articleCount
        WHERE id = :sourceId
        """
    )
    suspend fun updateHealth(
        sourceId: Long,
        healthStatus: String,
        httpCode: Int?,
        latencyMs: Long?,
        errorMessage: String?,
        checkedAt: Long,
        articleCount: Int
    )

    @Query("DELETE FROM rss_sources WHERE id = :sourceId")
    suspend fun deleteById(sourceId: Long)

    @Query("DELETE FROM rss_sources WHERE region = 'LOCAL'")
    suspend fun deleteLocalSources()
}

@Dao
interface ArticleDao {
    @Query("SELECT * FROM articles ORDER BY publishedAt DESC LIMIT 500")
    fun observeAllArticles(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE isBookmarked = 1 ORDER BY publishedAt DESC")
    fun observeBookmarkedArticles(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE isBookmarked = 1 ORDER BY publishedAt DESC")
    suspend fun getBookmarkedArticles(): List<ArticleEntity>

    @Query("SELECT COUNT(*) FROM articles WHERE fullContentFetched = 1")
    fun observeOfflineReadyCount(): Flow<Int>

    @Query("SELECT * FROM articles WHERE id = :articleId LIMIT 1")
    fun observeArticleById(articleId: Long): Flow<ArticleEntity?>

    @Query("SELECT * FROM articles WHERE id = :articleId LIMIT 1")
    suspend fun getArticleById(articleId: Long): ArticleEntity?

    @Query("SELECT * FROM articles WHERE fullContentFetched = 0 AND link != '' ORDER BY publishedAt DESC LIMIT :limit")
    suspend fun getArticlesNeedingFullContent(limit: Int): List<ArticleEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(articles: List<ArticleEntity>): List<Long>

    @Query(
        """
        UPDATE articles
        SET fullContentText = :fullContentText,
            fullContentFetched = 1,
            readTimeMinutes = :readTimeMinutes,
            imageUrl = COALESCE(imageUrl, :fallbackImageUrl),
            author = COALESCE(author, :fallbackAuthor),
            mediaVideoUrl = COALESCE(:mediaVideoUrl, mediaVideoUrl)
        WHERE id = :articleId
        """
    )
    suspend fun updateExtractedContent(
        articleId: Long,
        fullContentText: String?,
        readTimeMinutes: Int,
        fallbackImageUrl: String?,
        fallbackAuthor: String?,
        mediaVideoUrl: String? = null
    )

    @Query("UPDATE articles SET isRead = :isRead WHERE id = :articleId")
    suspend fun setRead(articleId: Long, isRead: Boolean)

    @Query("UPDATE articles SET isBookmarked = NOT isBookmarked WHERE id = :articleId")
    suspend fun toggleBookmark(articleId: Long)

    @Query("UPDATE articles SET isBookmarked = 1, readingList = :listName WHERE id = :articleId")
    suspend fun saveToReadingList(articleId: Long, listName: String)

    @Query("UPDATE articles SET isRead = 1")
    suspend fun markAllAsRead()

    @Query("DELETE FROM articles WHERE isBookmarked = 0")
    suspend fun deleteNonBookmarkedArticles()

    @Query("SELECT COUNT(*) FROM articles WHERE sourceId = :sourceId")
    suspend fun countForSource(sourceId: Long): Int
}
