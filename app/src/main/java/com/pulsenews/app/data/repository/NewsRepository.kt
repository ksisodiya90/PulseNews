package com.pulsenews.app.data.repository

import android.content.Context
import com.pulsenews.app.data.local.ArticleDao
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.data.local.RssSourceDao
import com.pulsenews.app.data.local.RssSourceEntity
import com.pulsenews.app.data.remote.FeedDiscoveryService
import com.pulsenews.app.data.remote.RssNetworkService
import com.pulsenews.app.domain.model.DiscoveredFeed
import com.pulsenews.app.domain.model.FeedFetchResult
import com.pulsenews.app.domain.model.FeedHealthReport
import com.pulsenews.app.domain.model.HealthStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

class NewsRepository(
    context: Context,
    private val sourceDao: RssSourceDao,
    private val articleDao: ArticleDao,
    private val networkService: RssNetworkService,
    private val discoveryService: FeedDiscoveryService
) {
    private val prefs = context.getSharedPreferences("pulsenews_prefs", Context.MODE_PRIVATE)

    val sourcesFlow: Flow<List<RssSourceEntity>> = sourceDao.observeAllSources()
    val articlesFlow: Flow<List<ArticleEntity>> = articleDao.observeAllArticles()
    val bookmarkedArticlesFlow: Flow<List<ArticleEntity>> = articleDao.observeBookmarkedArticles()

    fun observeArticle(articleId: Long): Flow<ArticleEntity?> = articleDao.observeArticleById(articleId)

    /**
     * Seeds curated starter RSS feeds once on first launch so the app loads live headlines immediately.
     */
    suspend fun ensureStarterSourcesSeeded(): Boolean = withContext(Dispatchers.IO) {
        if (prefs.getBoolean(KEY_SEEDED, false)) return@withContext false
        val existing = sourceDao.getAllSources()
        if (existing.isEmpty()) {
            val now = System.currentTimeMillis()
            val entities = FeedDiscoveryService.starterFeeds.mapIndexed { idx, feed ->
                RssSourceEntity(
                    title = feed.title,
                    feedUrl = feed.feedUrl,
                    siteUrl = feed.siteUrl,
                    description = feed.description,
                    category = feed.category,
                    iconUrl = feed.iconUrl,
                    healthStatus = HealthStatus.UNKNOWN.name,
                    addedAt = now - idx * 1000L
                )
            }
            sourceDao.insertAll(entities)
        }
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
        true
    }

    /**
     * Refreshes all subscribed RSS feeds concurrently (up to 4 parallel requests)
     * and persists both new articles and fresh feed health diagnostics.
     */
    suspend fun refreshAllFeeds(): Int = coroutineScope {
        val sources = sourceDao.getAllSources()
        if (sources.isEmpty()) return@coroutineScope 0
        val limiter = Semaphore(4)
        val newCounts = sources.map { source ->
            async(Dispatchers.IO) {
                limiter.withPermit {
                    refreshSingleSourceInternal(source)
                }
            }
        }.awaitAll()
        newCounts.sum()
    }

    suspend fun refreshSource(sourceId: Long): Int = withContext(Dispatchers.IO) {
        val source = sourceDao.getById(sourceId) ?: return@withContext 0
        refreshSingleSourceInternal(source)
    }

    private suspend fun refreshSingleSourceInternal(source: RssSourceEntity): Int {
        val result = networkService.fetchFeed(source.feedUrl, allowAutoDiscovery = false)
        val report = result.healthReport
        var insertedCount = 0

        if (result.parsedFeed != null) {
            val entities = result.parsedFeed.articles.take(40).map { parsed ->
                ArticleEntity(
                    sourceId = source.id,
                    sourceTitle = source.title,
                    sourceIconUrl = source.iconUrl ?: result.parsedFeed.iconUrl,
                    sourceCategory = source.category,
                    guid = parsed.guid,
                    title = parsed.title,
                    link = parsed.link,
                    summary = parsed.summary,
                    contentText = parsed.contentText,
                    author = parsed.author,
                    imageUrl = parsed.imageUrl,
                    publishedAt = parsed.publishedAt,
                    readTimeMinutes = parsed.readTimeMinutes
                )
            }
            val ids = articleDao.insertIgnore(entities)
            insertedCount = ids.count { it != -1L }
        }

        val totalCached = articleDao.countForSource(source.id)
        val effectiveCount = if (report.articleCount > 0) report.articleCount else totalCached

        sourceDao.updateHealth(
            sourceId = source.id,
            healthStatus = report.status.name,
            httpCode = report.httpCode,
            latencyMs = report.latencyMs,
            errorMessage = report.errorMessage,
            checkedAt = report.checkedAt,
            articleCount = effectiveCount
        )
        return insertedCount
    }

    suspend fun checkSourceHealth(sourceId: Long): FeedHealthReport? = withContext(Dispatchers.IO) {
        val source = sourceDao.getById(sourceId) ?: return@withContext null
        val report = networkService.checkHealth(source.feedUrl)
        val cached = articleDao.countForSource(source.id)
        sourceDao.updateHealth(
            sourceId = source.id,
            healthStatus = report.status.name,
            httpCode = report.httpCode,
            latencyMs = report.latencyMs,
            errorMessage = report.errorMessage,
            checkedAt = report.checkedAt,
            articleCount = if (report.articleCount > 0) report.articleCount else cached
        )
        report
    }

    suspend fun checkAllSourcesHealth(
        onProgress: (checked: Int, total: Int) -> Unit
    ) = coroutineScope {
        val sources = sourceDao.getAllSources()
        val total = sources.size
        if (total == 0) {
            onProgress(0, 0)
            return@coroutineScope
        }
        onProgress(0, total)
        val completed = AtomicInteger(0)
        val limiter = Semaphore(4)

        sources.map { source ->
            async(Dispatchers.IO) {
                limiter.withPermit {
                    checkSourceHealth(source.id)
                    val done = completed.incrementAndGet()
                    onProgress(done, total)
                }
            }
        }.awaitAll()
    }

    suspend fun validateCustomFeed(rawUrl: String): FeedFetchResult {
        return networkService.fetchFeed(rawUrl, allowAutoDiscovery = true)
    }

    suspend fun addSourceFromValidation(
        fetchResult: FeedFetchResult,
        customTitle: String? = null,
        category: String = "Custom"
    ): Result<RssSourceEntity> = withContext(Dispatchers.IO) {
        val parsed = fetchResult.parsedFeed
            ?: return@withContext Result.failure(
                IllegalArgumentException(fetchResult.healthReport.errorMessage ?: "Invalid RSS feed")
            )

        val feedUrl = fetchResult.resolvedFeedUrl
        val existing = sourceDao.getByFeedUrl(feedUrl)
        if (existing != null) {
            return@withContext Result.failure(IllegalStateException("Already subscribed to ${existing.title}"))
        }

        val entity = RssSourceEntity(
            title = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: parsed.title,
            feedUrl = feedUrl,
            siteUrl = parsed.siteUrl,
            description = parsed.description,
            category = category.ifBlank { "Custom" },
            iconUrl = parsed.iconUrl,
            healthStatus = fetchResult.healthReport.status.name,
            lastHttpCode = fetchResult.healthReport.httpCode,
            lastLatencyMs = fetchResult.healthReport.latencyMs,
            lastErrorMessage = fetchResult.healthReport.errorMessage,
            lastCheckedAt = fetchResult.healthReport.checkedAt,
            articleCount = parsed.articles.size
        )

        val newId = sourceDao.insert(entity)
        if (newId == -1L) {
            return@withContext Result.failure(IllegalStateException("This RSS link is already in your sources"))
        }

        val saved = entity.copy(id = newId)
        val articleEntities = parsed.articles.take(40).map { a ->
            ArticleEntity(
                sourceId = newId,
                sourceTitle = saved.title,
                sourceIconUrl = saved.iconUrl,
                sourceCategory = saved.category,
                guid = a.guid,
                title = a.title,
                link = a.link,
                summary = a.summary,
                contentText = a.contentText,
                author = a.author,
                imageUrl = a.imageUrl,
                publishedAt = a.publishedAt,
                readTimeMinutes = a.readTimeMinutes
            )
        }
        articleDao.insertIgnore(articleEntities)
        Result.success(saved)
    }

    suspend fun addDiscoveredFeed(feed: DiscoveredFeed): Result<RssSourceEntity> = withContext(Dispatchers.IO) {
        val existing = sourceDao.getByFeedUrl(feed.feedUrl)
        if (existing != null) {
            return@withContext Result.failure(IllegalStateException("Already subscribed to ${existing.title}"))
        }
        val entity = RssSourceEntity(
            title = feed.title,
            feedUrl = feed.feedUrl,
            siteUrl = feed.siteUrl,
            description = feed.description,
            category = feed.category,
            iconUrl = feed.iconUrl,
            healthStatus = HealthStatus.UNKNOWN.name
        )
        val newId = sourceDao.insert(entity)
        if (newId == -1L) {
            return@withContext Result.failure(IllegalStateException("Source already exists"))
        }
        val saved = entity.copy(id = newId)
        // Immediately fetch articles and check health for the newly subscribed feed
        refreshSingleSourceInternal(saved)
        Result.success(sourceDao.getById(newId) ?: saved)
    }

    suspend fun deleteSource(sourceId: Long) = withContext(Dispatchers.IO) {
        sourceDao.deleteById(sourceId)
    }

    suspend fun toggleBookmark(articleId: Long) = withContext(Dispatchers.IO) {
        articleDao.toggleBookmark(articleId)
    }

    suspend fun markRead(articleId: Long) = withContext(Dispatchers.IO) {
        articleDao.setRead(articleId, true)
    }

    suspend fun markAllRead() = withContext(Dispatchers.IO) {
        articleDao.markAllAsRead()
    }

    suspend fun searchDiscoverableFeeds(query: String): List<DiscoveredFeed> {
        return discoveryService.searchFeeds(query)
    }

    companion object {
        private const val KEY_SEEDED = "starter_sources_seeded_v1"
    }
}
