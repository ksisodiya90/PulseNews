package com.pulsenews.app.data.repository

import android.content.Context
import com.pulsenews.app.data.local.ArticleDao
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.data.local.RssSourceDao
import com.pulsenews.app.data.local.RssSourceEntity
import com.pulsenews.app.data.remote.ArticleExtractor
import com.pulsenews.app.data.remote.FeedDiscoveryService
import com.pulsenews.app.data.remote.FeedStarterPack
import com.pulsenews.app.data.remote.LocalCityCatalog
import com.pulsenews.app.data.remote.MarketDataService
import com.pulsenews.app.data.remote.RssNetworkService
import com.pulsenews.app.domain.model.AppColorPalette
import com.pulsenews.app.domain.model.DiscoveredFeed
import com.pulsenews.app.domain.model.FeedFetchResult
import com.pulsenews.app.domain.model.FeedHealthReport
import com.pulsenews.app.domain.model.FeedLayoutMode
import com.pulsenews.app.domain.model.HealthStatus
import com.pulsenews.app.domain.model.MarketQuote
import com.pulsenews.app.domain.model.MarketWatchItem
import com.pulsenews.app.domain.model.NewsRegion
import com.pulsenews.app.domain.model.ThemeMode
import com.pulsenews.app.worker.FullArticleSyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.concurrent.atomic.AtomicInteger

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorPalette: AppColorPalette = AppColorPalette.DYNAMIC,
    val feedLayoutMode: FeedLayoutMode = FeedLayoutMode.BIG_LIST,
    val selectedCity: String = "Bengaluru",
    val readerFontScale: Float = 1.0f,
    val readerUseSerif: Boolean = false,
    val noImageMode: Boolean = false,
    val highRefreshRate: Boolean = true,
    val autoExtractEnabled: Boolean = true,
    val colorfulCards: Boolean = true,
    val showMarketTicker: Boolean = true
)

class NewsRepository(
    private val appContext: Context,
    private val sourceDao: RssSourceDao,
    private val articleDao: ArticleDao,
    private val networkService: RssNetworkService,
    private val discoveryService: FeedDiscoveryService,
    private val articleExtractor: ArticleExtractor,
    private val marketDataService: MarketDataService = MarketDataService()
) {
    private val prefs = appContext.getSharedPreferences("pulsenews_prefs", Context.MODE_PRIVATE)

    val sourcesFlow: Flow<List<RssSourceEntity>> = sourceDao.observeAllSources()
    val articlesFlow: Flow<List<ArticleEntity>> = articleDao.observeAllArticles()
    val bookmarkedArticlesFlow: Flow<List<ArticleEntity>> = articleDao.observeBookmarkedArticles()

    fun observeArticle(articleId: Long): Flow<ArticleEntity?> = articleDao.observeArticleById(articleId)

    // --- Persisted Preferences ---

    fun loadPreferences(): UserPreferences {
        val themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        val palette = runCatching {
            AppColorPalette.valueOf(prefs.getString(KEY_COLOR_PALETTE, AppColorPalette.DYNAMIC.name) ?: AppColorPalette.DYNAMIC.name)
        }.getOrDefault(AppColorPalette.DYNAMIC)
        val layout = runCatching {
            FeedLayoutMode.valueOf(prefs.getString(KEY_FEED_LAYOUT, FeedLayoutMode.BIG_LIST.name) ?: FeedLayoutMode.BIG_LIST.name)
        }.getOrDefault(FeedLayoutMode.BIG_LIST)
        val city = prefs.getString(KEY_SELECTED_CITY, "Bengaluru") ?: "Bengaluru"
        val fontScale = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.85f, 1.45f)
        val useSerif = prefs.getBoolean(KEY_USE_SERIF, false)
        val noImageMode = prefs.getBoolean(KEY_NO_IMAGE_MODE, false)
        val highRefreshRate = prefs.getBoolean(KEY_HIGH_REFRESH_RATE, true)
        val autoExtractEnabled = prefs.getBoolean(KEY_AUTO_EXTRACT, true)
        val colorfulCards = prefs.getBoolean(KEY_COLORFUL_CARDS, true)
        val showMarketTicker = prefs.getBoolean(KEY_SHOW_MARKET_TICKER, true)
        return UserPreferences(
            themeMode = themeMode,
            colorPalette = palette,
            feedLayoutMode = layout,
            selectedCity = city,
            readerFontScale = fontScale,
            readerUseSerif = useSerif,
            noImageMode = noImageMode,
            highRefreshRate = highRefreshRate,
            autoExtractEnabled = autoExtractEnabled,
            colorfulCards = colorfulCards,
            showMarketTicker = showMarketTicker
        )
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun saveColorPalette(palette: AppColorPalette) {
        prefs.edit().putString(KEY_COLOR_PALETTE, palette.name).apply()
    }

    fun saveFeedLayoutMode(mode: FeedLayoutMode) {
        prefs.edit().putString(KEY_FEED_LAYOUT, mode.name).apply()
    }

    fun saveReaderTypography(fontScale: Float, useSerif: Boolean) {
        prefs.edit()
            .putFloat(KEY_FONT_SCALE, fontScale)
            .putBoolean(KEY_USE_SERIF, useSerif)
            .apply()
    }

    fun saveNoImageMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NO_IMAGE_MODE, enabled).apply()
    }

    fun saveHighRefreshRate(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIGH_REFRESH_RATE, enabled).apply()
    }

    fun saveAutoExtractEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_EXTRACT, enabled).apply()
    }

    fun saveColorfulCards(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_COLORFUL_CARDS, enabled).apply()
    }

    fun saveShowMarketTicker(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_MARKET_TICKER, enabled).apply()
    }

    // --- Market Watchlist & Cached Quotes ---

    fun loadMarketWatchlist(): List<MarketWatchItem> {
        val raw = prefs.getString(KEY_MARKET_WATCHLIST, null) ?: return MarketDataService.defaultWatchlist
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { MarketWatchItem.fromJson(it) }?.let { add(it) }
                }
            }
            parsed.ifEmpty { MarketDataService.defaultWatchlist }
        }.getOrDefault(MarketDataService.defaultWatchlist)
    }

    fun saveMarketWatchlist(items: List<MarketWatchItem>) {
        val arr = JSONArray()
        items.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_MARKET_WATCHLIST, arr.toString()).apply()
    }

    fun loadCachedMarketQuotes(): Map<String, MarketQuote> {
        val raw = prefs.getString(KEY_MARKET_QUOTES_CACHE, null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val map = linkedMapOf<String, MarketQuote>()
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { MarketQuote.fromJson(it) }?.let { q ->
                    map[q.item.symbol] = q
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun saveCachedMarketQuotes(quotes: Map<String, MarketQuote>) {
        val arr = JSONArray()
        quotes.values.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_MARKET_QUOTES_CACHE, arr.toString()).apply()
    }

    suspend fun fetchMarketQuotes(watchlist: List<MarketWatchItem>): List<MarketQuote> {
        val fetched = marketDataService.fetchQuotes(watchlist)
        if (fetched.isNotEmpty()) {
            val merged = loadCachedMarketQuotes().toMutableMap()
            fetched.forEach { merged[it.item.symbol] = it }
            saveCachedMarketQuotes(merged)
        }
        return fetched
    }

    suspend fun searchMarketSymbols(query: String): List<MarketWatchItem> {
        return marketDataService.searchSymbols(query)
    }

    fun triggerBackgroundExtraction() {
        FullArticleSyncWorker.enqueue(appContext)
    }

    suspend fun clearCachedArticles() = withContext(Dispatchers.IO) {
        articleDao.deleteNonBookmarkedArticles()
    }

    // --- Seeding & Local City Feeds ---

    suspend fun ensureStarterSourcesSeeded(): Boolean = withContext(Dispatchers.IO) {
        val existing = sourceDao.getAllSources()
        if (prefs.getBoolean(KEY_SEEDED_V2, false) && existing.isNotEmpty()) {
            return@withContext false
        }
        val now = System.currentTimeMillis()
        val defaultCity = loadPreferences().selectedCity
        val initialFeeds = FeedDiscoveryService.starterFeeds + LocalCityCatalog.feedsForCity(defaultCity)
        val entities = initialFeeds.mapIndexed { idx, feed ->
            RssSourceEntity(
                title = feed.title,
                feedUrl = feed.feedUrl,
                siteUrl = feed.siteUrl,
                description = feed.description,
                category = feed.category,
                region = feed.region.name,
                cityName = feed.cityName,
                iconUrl = feed.iconUrl,
                healthStatus = HealthStatus.UNKNOWN.name,
                addedAt = now - idx * 1000L
            )
        }
        sourceDao.insertAll(entities)
        prefs.edit().putBoolean(KEY_SEEDED_V2, true).apply()
        true
    }

    /**
     * Switches the active local city, subscribes to that city's verified RSS feeds,
     * syncs fresh local headlines immediately, and schedules full-article background extraction.
     */
    suspend fun selectLocalCity(cityName: String): Int = withContext(Dispatchers.IO) {
        val cleanCity = cityName.trim()
        if (cleanCity.isBlank()) return@withContext 0
        prefs.edit().putString(KEY_SELECTED_CITY, cleanCity).apply()

        sourceDao.deleteLocalSources()
        val now = System.currentTimeMillis()
        val cityFeeds = LocalCityCatalog.feedsForCity(cleanCity)
        val insertedSources = cityFeeds.mapIndexedNotNull { idx, feed ->
            val entity = RssSourceEntity(
                title = feed.title,
                feedUrl = feed.feedUrl,
                siteUrl = feed.siteUrl,
                description = feed.description,
                category = "Local",
                region = NewsRegion.LOCAL.name,
                cityName = cleanCity,
                iconUrl = feed.iconUrl,
                healthStatus = HealthStatus.UNKNOWN.name,
                addedAt = now - idx * 500L
            )
            val id = sourceDao.insert(entity)
            if (id != -1L) entity.copy(id = id) else sourceDao.getByFeedUrl(feed.feedUrl)
        }

        val addedArticles = coroutineScope {
            insertedSources.map { src ->
                async(Dispatchers.IO) { refreshSingleSourceInternal(src) }
            }.awaitAll().sum()
        }

        if (loadPreferences().autoExtractEnabled) FullArticleSyncWorker.enqueue(appContext)
        addedArticles
    }

    // --- Feed Syncing & Full-Article Reader Extraction ---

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
        val totalNew = newCounts.sum()
        if (loadPreferences().autoExtractEnabled) FullArticleSyncWorker.enqueue(appContext)
        totalNew
    }

    private suspend fun refreshSingleSourceInternal(source: RssSourceEntity): Int {
        val result = networkService.fetchFeed(source.feedUrl, allowAutoDiscovery = false)
        val report = result.healthReport
        var insertedCount = 0

        if (result.parsedFeed != null) {
            val entities = result.parsedFeed.articles.take(35).map { parsed ->
                // If the RSS feed already embeds a substantial article body (> 1200 chars), mark as fetched
                val alreadyRich = parsed.contentText.length >= 1200
                ArticleEntity(
                    sourceId = source.id,
                    sourceTitle = source.title,
                    sourceIconUrl = source.iconUrl ?: result.parsedFeed.iconUrl,
                    sourceCategory = source.category,
                    sourceRegion = source.region,
                    cityName = source.cityName,
                    guid = parsed.guid,
                    title = parsed.title,
                    link = parsed.link,
                    summary = parsed.summary,
                    contentText = parsed.contentText,
                    fullContentText = if (alreadyRich) parsed.contentText else null,
                    fullContentFetched = alreadyRich,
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

    suspend fun getArticlesNeedingFullContent(limit: Int = 16): List<ArticleEntity> =
        withContext(Dispatchers.IO) {
            articleDao.getArticlesNeedingFullContent(limit)
        }

    /**
     * Fetches the full webpage HTML for an article, extracts clean structured reader blocks,
     * and caches the full article in Room for instant offline reading.
     */
    suspend fun extractFullArticle(articleId: Long, forceRefresh: Boolean = false): Boolean =
        withContext(Dispatchers.IO) {
            val article = articleDao.getArticleById(articleId) ?: return@withContext false
            if (article.fullContentFetched && !forceRefresh && !article.fullContentText.isNullOrBlank()) {
                return@withContext true
            }
            if (article.link.isBlank()) {
                articleDao.updateExtractedContent(
                    articleId = articleId,
                    fullContentText = article.contentText,
                    readTimeMinutes = article.readTimeMinutes,
                    fallbackImageUrl = null,
                    fallbackAuthor = null
                )
                return@withContext false
            }

            val extracted = articleExtractor.extractFromUrl(article.link)
            if (extracted != null && extracted.fullText.length > article.contentText.length * 0.85) {
                articleDao.updateExtractedContent(
                    articleId = articleId,
                    fullContentText = extracted.fullText,
                    readTimeMinutes = extracted.readTimeMinutes,
                    fallbackImageUrl = extracted.heroImageUrl,
                    fallbackAuthor = extracted.author
                )
                true
            } else {
                // Mark as checked so background worker doesn't loop forever on paywalled/stubborn URLs
                articleDao.updateExtractedContent(
                    articleId = articleId,
                    fullContentText = article.fullContentText ?: article.contentText,
                    readTimeMinutes = article.readTimeMinutes,
                    fallbackImageUrl = extracted?.heroImageUrl,
                    fallbackAuthor = extracted?.author
                )
                false
            }
        }

    // --- Feed Health Center ---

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
        category: String = "Custom",
        region: NewsRegion = NewsRegion.INTERNATIONAL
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
            region = region.name,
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
        val articleEntities = parsed.articles.take(35).map { a ->
            val alreadyRich = a.contentText.length >= 1200
            ArticleEntity(
                sourceId = newId,
                sourceTitle = saved.title,
                sourceIconUrl = saved.iconUrl,
                sourceCategory = saved.category,
                sourceRegion = saved.region,
                guid = a.guid,
                title = a.title,
                link = a.link,
                summary = a.summary,
                contentText = a.contentText,
                fullContentText = if (alreadyRich) a.contentText else null,
                fullContentFetched = alreadyRich,
                author = a.author,
                imageUrl = a.imageUrl,
                publishedAt = a.publishedAt,
                readTimeMinutes = a.readTimeMinutes
            )
        }
        articleDao.insertIgnore(articleEntities)
        if (loadPreferences().autoExtractEnabled) FullArticleSyncWorker.enqueue(appContext)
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
            region = feed.region.name,
            cityName = feed.cityName,
            iconUrl = feed.iconUrl,
            healthStatus = HealthStatus.UNKNOWN.name
        )
        val newId = sourceDao.insert(entity)
        if (newId == -1L) {
            return@withContext Result.failure(IllegalStateException("Source already exists"))
        }
        val saved = entity.copy(id = newId)
        refreshSingleSourceInternal(saved)
        if (loadPreferences().autoExtractEnabled) FullArticleSyncWorker.enqueue(appContext)
        Result.success(sourceDao.getById(newId) ?: saved)
    }

    suspend fun subscribeFeedPack(pack: FeedStarterPack): Int = withContext(Dispatchers.IO) {
        val insertedSources = mutableListOf<RssSourceEntity>()
        pack.feeds.forEach { feed ->
            if (sourceDao.getByFeedUrl(feed.feedUrl) == null) {
                val entity = RssSourceEntity(
                    title = feed.title,
                    feedUrl = feed.feedUrl,
                    siteUrl = feed.siteUrl,
                    description = feed.description,
                    category = feed.category,
                    region = feed.region.name,
                    cityName = feed.cityName,
                    iconUrl = feed.iconUrl,
                    healthStatus = HealthStatus.UNKNOWN.name
                )
                val newId = sourceDao.insert(entity)
                if (newId != -1L) {
                    insertedSources.add(entity.copy(id = newId))
                }
            }
        }
        if (insertedSources.isNotEmpty()) {
            val semaphore = Semaphore(4)
            coroutineScope {
                insertedSources.map { src ->
                    async {
                        semaphore.withPermit {
                            refreshSingleSourceInternal(src)
                        }
                    }
                }.awaitAll()
            }
            if (loadPreferences().autoExtractEnabled) FullArticleSyncWorker.enqueue(appContext)
        }
        insertedSources.size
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
        private const val KEY_SEEDED_V2 = "starter_sources_seeded_v2"
        private const val KEY_THEME_MODE = "pref_theme_mode"
        private const val KEY_COLOR_PALETTE = "pref_color_palette"
        private const val KEY_FEED_LAYOUT = "pref_feed_layout"
        private const val KEY_SELECTED_CITY = "pref_selected_city"
        private const val KEY_FONT_SCALE = "pref_font_scale"
        private const val KEY_USE_SERIF = "pref_use_serif"
        private const val KEY_NO_IMAGE_MODE = "pref_no_image_mode"
        private const val KEY_HIGH_REFRESH_RATE = "pref_high_refresh_rate"
        private const val KEY_AUTO_EXTRACT = "pref_auto_extract"
        private const val KEY_COLORFUL_CARDS = "pref_colorful_cards"
        private const val KEY_SHOW_MARKET_TICKER = "pref_show_market_ticker"
        private const val KEY_MARKET_WATCHLIST = "pref_market_watchlist_v1"
        private const val KEY_MARKET_QUOTES_CACHE = "pref_market_quotes_cache_v1"
    }
}
