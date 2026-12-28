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
import com.pulsenews.app.data.remote.RssParser
import com.pulsenews.app.data.sync.PulseSyncManager
import com.pulsenews.app.domain.model.AppColorPalette
import com.pulsenews.app.domain.model.AppFontFamily
import com.pulsenews.app.domain.model.ArticleHighlight
import com.pulsenews.app.domain.model.DiscoveredFeed
import com.pulsenews.app.domain.model.FeedFetchResult
import com.pulsenews.app.domain.model.FeedHealthReport
import com.pulsenews.app.domain.model.FeedLayoutMode
import com.pulsenews.app.domain.model.FlipAnimationStyle
import com.pulsenews.app.domain.model.HealthStatus
import com.pulsenews.app.domain.model.MarketQuote
import com.pulsenews.app.domain.model.MarketWatchItem
import com.pulsenews.app.domain.model.NewsRegion
import com.pulsenews.app.domain.model.ReadingStats
import com.pulsenews.app.domain.model.ThemeMode
import com.pulsenews.app.widget.FolioHeadlinesWidgetProvider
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
    val appFontFamily: AppFontFamily = AppFontFamily.SYSTEM,
    val feedLayoutMode: FeedLayoutMode = FeedLayoutMode.BIG_LIST,
    val flipAnimationStyle: FlipAnimationStyle = FlipAnimationStyle.FLIPBOARD,
    val selectedCity: String = "Bengaluru",
    val readerFontScale: Float = 1.0f,
    val readerUseSerif: Boolean = false,
    val noImageMode: Boolean = false,
    val highRefreshRate: Boolean = true,
    val autoExtractEnabled: Boolean = true,
    val colorfulCards: Boolean = true,
    val dynamicBackground: Boolean = true,
    val matteGrainEnabled: Boolean = true,
    val showMarketTicker: Boolean = true,
    val personalizedRanking: Boolean = true,
    val groupStoryClusters: Boolean = true,
    val dataSaverMode: Boolean = false,
    val wifiOnlyOfflineSync: Boolean = true,
    val followedTopics: Set<String> = emptySet(),
    val mutedKeywords: Set<String> = emptySet(),
    val customReadingLists: List<String> = emptyList(),
    val recentSearches: List<String> = emptyList()
)

class NewsRepository(
    private val appContext: Context,
    private val sourceDao: RssSourceDao,
    private val articleDao: ArticleDao,
    private val networkService: RssNetworkService,
    private val discoveryService: FeedDiscoveryService,
    private val articleExtractor: ArticleExtractor,
    private val marketDataService: MarketDataService = MarketDataService(),
    private val dictionaryService: com.pulsenews.app.data.remote.DictionaryService =
        com.pulsenews.app.data.remote.DictionaryService(
            diskCacheFile = java.io.File(appContext.cacheDir, "folio_dict_cache_v1.json")
        )
) {
    private val prefs = appContext.getSharedPreferences("pulsenews_prefs", Context.MODE_PRIVATE)

    val sourcesFlow: Flow<List<RssSourceEntity>> = sourceDao.observeAllSources()
    val articlesFlow: Flow<List<ArticleEntity>> = articleDao.observeAllArticles()
    val bookmarkedArticlesFlow: Flow<List<ArticleEntity>> = articleDao.observeBookmarkedArticles()
    val offlineReadyCountFlow: Flow<Int> = articleDao.observeOfflineReadyCount()

    fun observeArticle(articleId: Long): Flow<ArticleEntity?> = articleDao.observeArticleById(articleId)

    suspend fun lookupDictionaryWord(word: String): com.pulsenews.app.data.remote.DictionaryLookupResult {
        return dictionaryService.lookupWord(word)
    }

    suspend fun lookupWebTerm(term: String, articleContext: String = ""): com.pulsenews.app.data.remote.WebLookupResult {
        return dictionaryService.lookupWebTerm(term, articleContext)
    }

    // --- Persisted Preferences ---

    fun loadPreferences(): UserPreferences {
        val themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        val palette = runCatching {
            AppColorPalette.valueOf(prefs.getString(KEY_COLOR_PALETTE, AppColorPalette.DYNAMIC.name) ?: AppColorPalette.DYNAMIC.name)
        }.getOrDefault(AppColorPalette.DYNAMIC)
        val useSerif = prefs.getBoolean(KEY_USE_SERIF, false)
        val storedFont = prefs.getString(KEY_APP_FONT_FAMILY, null)
        val appFontFamily = if (storedFont != null) {
            runCatching { AppFontFamily.valueOf(storedFont) }.getOrDefault(AppFontFamily.SYSTEM)
        } else {
            if (useSerif) AppFontFamily.NEWSREADER else AppFontFamily.SYSTEM
        }
        val layout = runCatching {
            FeedLayoutMode.valueOf(prefs.getString(KEY_FEED_LAYOUT, FeedLayoutMode.BIG_LIST.name) ?: FeedLayoutMode.BIG_LIST.name)
        }.getOrDefault(FeedLayoutMode.BIG_LIST)
        val flipStyle = runCatching {
            FlipAnimationStyle.valueOf(prefs.getString(KEY_FLIP_ANIMATION_STYLE, FlipAnimationStyle.FLIPBOARD.name) ?: FlipAnimationStyle.FLIPBOARD.name)
        }.getOrDefault(FlipAnimationStyle.FLIPBOARD)
        val city = prefs.getString(KEY_SELECTED_CITY, "Bengaluru") ?: "Bengaluru"
        val fontScale = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.85f, 1.45f)
        val noImageMode = prefs.getBoolean(KEY_NO_IMAGE_MODE, false)
        val highRefreshRate = prefs.getBoolean(KEY_HIGH_REFRESH_RATE, true)
        val autoExtractEnabled = prefs.getBoolean(KEY_AUTO_EXTRACT, true)
        val colorfulCards = prefs.getBoolean(KEY_COLORFUL_CARDS, true)
        val dynamicBackground = prefs.getBoolean(KEY_DYNAMIC_BACKGROUND, true)
        val matteGrainEnabled = prefs.getBoolean(KEY_MATTE_GRAIN, true)
        val showMarketTicker = prefs.getBoolean(KEY_SHOW_MARKET_TICKER, true)
        val personalizedRanking = prefs.getBoolean(KEY_PERSONALIZED_RANKING, true)
        val groupStoryClusters = prefs.getBoolean(KEY_GROUP_CLUSTERS, true)
        val dataSaverMode = prefs.getBoolean(KEY_DATA_SAVER, false)
        val wifiOnlyOfflineSync = prefs.getBoolean(KEY_WIFI_ONLY_SYNC, true)
        val followedTopics = loadStringList(KEY_FOLLOWED_TOPICS).toSet()
        val mutedKeywords = loadStringList(KEY_MUTED_KEYWORDS).toSet()
        val customReadingLists = loadStringList(KEY_CUSTOM_READING_LISTS)
        val recentSearches = loadStringList(KEY_RECENT_SEARCHES)
        return UserPreferences(
            themeMode = themeMode,
            colorPalette = palette,
            appFontFamily = appFontFamily,
            feedLayoutMode = layout,
            flipAnimationStyle = flipStyle,
            selectedCity = city,
            readerFontScale = fontScale,
            readerUseSerif = useSerif,
            noImageMode = noImageMode,
            highRefreshRate = highRefreshRate,
            autoExtractEnabled = autoExtractEnabled,
            colorfulCards = colorfulCards,
            dynamicBackground = dynamicBackground,
            matteGrainEnabled = matteGrainEnabled,
            showMarketTicker = showMarketTicker,
            personalizedRanking = personalizedRanking,
            groupStoryClusters = groupStoryClusters,
            dataSaverMode = dataSaverMode,
            wifiOnlyOfflineSync = wifiOnlyOfflineSync,
            followedTopics = followedTopics,
            mutedKeywords = mutedKeywords,
            customReadingLists = customReadingLists,
            recentSearches = recentSearches
        )
    }

    private fun loadStringList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveStringList(key: String, values: Collection<String>) {
        val arr = JSONArray()
        values.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun saveColorPalette(palette: AppColorPalette) {
        prefs.edit().putString(KEY_COLOR_PALETTE, palette.name).apply()
    }

    fun saveAppFontFamily(fontFamily: AppFontFamily) {
        prefs.edit().putString(KEY_APP_FONT_FAMILY, fontFamily.name).apply()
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

    fun saveDynamicBackground(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_BACKGROUND, enabled).apply()
    }

    fun saveMatteGrainEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MATTE_GRAIN, enabled).apply()
    }

    fun saveFlipAnimationStyle(style: FlipAnimationStyle) {
        prefs.edit().putString(KEY_FLIP_ANIMATION_STYLE, style.name).apply()
    }

    fun saveShowMarketTicker(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_MARKET_TICKER, enabled).apply()
    }

    fun savePersonalizedRanking(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PERSONALIZED_RANKING, enabled).apply()
    }

    fun saveGroupStoryClusters(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GROUP_CLUSTERS, enabled).apply()
    }

    fun saveDataSaverMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DATA_SAVER, enabled).apply()
    }

    fun saveWifiOnlyOfflineSync(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WIFI_ONLY_SYNC, enabled).apply()
    }

    fun saveFollowedTopics(topics: Set<String>) {
        saveStringList(KEY_FOLLOWED_TOPICS, topics)
    }

    fun saveMutedKeywords(keywords: Set<String>) {
        saveStringList(KEY_MUTED_KEYWORDS, keywords)
    }

    fun saveCustomReadingLists(lists: List<String>) {
        saveStringList(KEY_CUSTOM_READING_LISTS, lists)
    }

    fun saveRecentSearches(searches: List<String>) {
        saveStringList(KEY_RECENT_SEARCHES, searches.take(8))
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

    fun triggerBackgroundExtraction(limit: Int = 18, forceImmediate: Boolean = false) {
        val wifiOnly = if (forceImmediate) false else loadPreferences().wifiOnlyOfflineSync
        FullArticleSyncWorker.enqueue(
            context = appContext,
            wifiOnly = wifiOnly,
            limit = limit,
            replaceExisting = forceImmediate
        )
    }

    suspend fun downloadOfflineCommutePack(limit: Int = 28): Int = withContext(Dispatchers.IO) {
        val pending = articleDao.getArticlesNeedingFullContent(limit = limit)
        if (pending.isEmpty()) return@withContext 0
        val limiter = Semaphore(3)
        val count = AtomicInteger(0)
        coroutineScope {
            pending.map { article ->
                async(Dispatchers.IO) {
                    limiter.withPermit {
                        if (runCatching { extractFullArticle(article.id) }.getOrDefault(false)) {
                            count.incrementAndGet()
                        }
                    }
                }
            }.awaitAll()
        }
        count.get()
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

        if (loadPreferences().autoExtractEnabled) triggerBackgroundExtraction()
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
        if (loadPreferences().autoExtractEnabled) triggerBackgroundExtraction()
        FolioHeadlinesWidgetProvider.requestUpdateAll(appContext)
        totalNew
    }

    private suspend fun refreshSingleSourceInternal(source: RssSourceEntity): Int {
        val hasCached = articleDao.countForSource(source.id) > 0
        val cachedEtag = if (hasCached) prefs.getString("etag_${source.id}", null) else null
        val cachedLastMod = if (hasCached) prefs.getString("lastmod_${source.id}", null) else null

        val result = networkService.fetchFeed(
            rawUrl = source.feedUrl,
            allowAutoDiscovery = false,
            ifNoneMatch = cachedEtag,
            ifModifiedSince = cachedLastMod
        )
        val report = result.healthReport
        var insertedCount = 0

        if (result.etag != null || result.lastModified != null) {
            prefs.edit().apply {
                result.etag?.let { putString("etag_${source.id}", it) }
                result.lastModified?.let { putString("lastmod_${source.id}", it) }
            }.apply()
        }

        if (!result.notModified && result.parsedFeed != null) {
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
                    fallbackAuthor = extracted.author,
                    mediaVideoUrl = extracted.mediaVideoUrl
                )
                true
            } else {
                // Mark as checked so background worker doesn't loop forever on paywalled/stubborn URLs
                articleDao.updateExtractedContent(
                    articleId = articleId,
                    fullContentText = article.fullContentText ?: article.contentText,
                    readTimeMinutes = article.readTimeMinutes,
                    fallbackImageUrl = extracted?.heroImageUrl,
                    fallbackAuthor = extracted?.author,
                    mediaVideoUrl = extracted?.mediaVideoUrl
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
        if (loadPreferences().autoExtractEnabled) triggerBackgroundExtraction()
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
        if (loadPreferences().autoExtractEnabled) triggerBackgroundExtraction()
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
            if (loadPreferences().autoExtractEnabled) triggerBackgroundExtraction()
        }
        insertedSources.size
    }

    suspend fun deleteSource(sourceId: Long) = withContext(Dispatchers.IO) {
        sourceDao.deleteById(sourceId)
    }

    suspend fun toggleBookmark(articleId: Long) = withContext(Dispatchers.IO) {
        articleDao.toggleBookmark(articleId)
    }

    suspend fun saveArticleToReadingList(articleId: Long, listName: String) = withContext(Dispatchers.IO) {
        val clean = listName.trim().ifBlank { "Saved" }
        articleDao.saveToReadingList(articleId, clean)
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

    // --- Cross-Device Sync & OPML Import / Export ---

    suspend fun exportOpml(): String = withContext(Dispatchers.IO) {
        PulseSyncManager.exportOpml(sourceDao.getAllSources())
    }

    suspend fun importOpml(opmlXml: String): Int = withContext(Dispatchers.IO) {
        val parsed = PulseSyncManager.parseOpml(opmlXml)
        var added = 0
        parsed.forEach { feed ->
            if (sourceDao.getByFeedUrl(feed.feedUrl) == null) {
                val id = sourceDao.insert(
                    RssSourceEntity(
                        title = feed.title,
                        feedUrl = feed.feedUrl,
                        siteUrl = feed.siteUrl,
                        description = feed.description,
                        category = feed.category,
                        region = feed.region.name,
                        iconUrl = RssParser.faviconUrl(feed.siteUrl.ifBlank { feed.feedUrl })
                    )
                )
                if (id != -1L) added++
            }
        }
        if (added > 0) refreshAllFeeds()
        added
    }

    suspend fun exportSyncSnapshot(): String = withContext(Dispatchers.IO) {
        val p = loadPreferences()
        PulseSyncManager.exportSnapshotJson(
            sources = sourceDao.getAllSources(),
            bookmarks = articleDao.getBookmarkedArticles(),
            selectedLocalEdition = p.selectedCity,
            followedTopics = p.followedTopics,
            mutedKeywords = p.mutedKeywords,
            marketWatchlist = loadMarketWatchlist()
        )
    }

    suspend fun importSyncSnapshot(jsonString: String): Pair<Int, Int>? = withContext(Dispatchers.IO) {
        val snapshot = PulseSyncManager.parseSnapshotJson(jsonString) ?: return@withContext null
        var addedSources = 0
        snapshot.sources.forEach { feed ->
            if (sourceDao.getByFeedUrl(feed.feedUrl) == null) {
                val id = sourceDao.insert(
                    RssSourceEntity(
                        title = feed.title,
                        feedUrl = feed.feedUrl,
                        siteUrl = feed.siteUrl,
                        description = feed.description,
                        category = feed.category,
                        region = feed.region.name,
                        cityName = feed.cityName,
                        iconUrl = RssParser.faviconUrl(feed.siteUrl.ifBlank { feed.feedUrl })
                    )
                )
                if (id != -1L) addedSources++
            }
        }

        // Restore preferences, topics, mutes, watchlist, and local edition
        val existingPrefs = loadPreferences()
        saveFollowedTopics(existingPrefs.followedTopics + snapshot.followedTopics)
        saveMutedKeywords(existingPrefs.mutedKeywords + snapshot.mutedKeywords)
        if (snapshot.marketWatchlist.isNotEmpty()) {
            saveMarketWatchlist(snapshot.marketWatchlist)
        }
        if (snapshot.selectedLocalEdition.isNotBlank()) {
            prefs.edit().putString(KEY_SELECTED_CITY, snapshot.selectedLocalEdition).apply()
        }

        // Restore custom reading lists referenced by synced bookmarks
        val extraLists = snapshot.savedBookmarks.map { it.readingList }.distinct()
            .filter { it !in com.pulsenews.app.domain.engine.NewsIntelligenceEngine.defaultReadingLists }
        if (extraLists.isNotEmpty()) {
            saveCustomReadingLists((existingPrefs.customReadingLists + extraLists).distinct())
        }

        // Ensure a local sync source exists for restored bookmarks not yet in DB
        val allSources = sourceDao.getAllSources()
        val fallbackSourceId = allSources.firstOrNull()?.id
        var restoredBookmarks = 0
        if (fallbackSourceId != null && snapshot.savedBookmarks.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val bmEntities = snapshot.savedBookmarks.mapIndexed { idx, bm ->
                ArticleEntity(
                    sourceId = fallbackSourceId,
                    sourceTitle = bm.sourceTitle,
                    sourceIconUrl = null,
                    sourceCategory = "Saved",
                    guid = "sync_${bm.link.ifBlank { bm.title }.hashCode()}",
                    title = bm.title,
                    link = bm.link,
                    summary = bm.summary,
                    contentText = bm.summary,
                    author = null,
                    imageUrl = null,
                    publishedAt = now - idx * 1000L,
                    readTimeMinutes = 3,
                    isBookmarked = true,
                    readingList = bm.readingList
                )
            }
            val ids = articleDao.insertIgnore(bmEntities)
            restoredBookmarks = ids.count { it != -1L }
        }

        if (addedSources > 0) refreshAllFeeds()
        addedSources to restoredBookmarks
    }

    // --- Saved Highlights & Reading Habits / Streak ---

    fun loadHighlights(): List<ArticleHighlight> {
        val raw = prefs.getString(KEY_HIGHLIGHTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val quote = obj.optString("quote", "").trim()
                    if (quote.isBlank()) continue
                    add(
                        ArticleHighlight(
                            id = obj.optString("id", "${i}_${quote.hashCode()}"),
                            articleId = obj.optLong("articleId", 0L),
                            articleTitle = obj.optString("articleTitle", ""),
                            sourceTitle = obj.optString("sourceTitle", ""),
                            articleUrl = obj.optString("articleUrl", ""),
                            quoteText = quote,
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addHighlight(article: ArticleEntity, quoteText: String): List<ArticleHighlight> {
        val clean = quoteText.trim()
        if (clean.length < 12) return loadHighlights()
        val current = loadHighlights()
        if (current.any { it.quoteText.equals(clean, ignoreCase = true) && it.articleId == article.id }) {
            return current
        }
        val entry = ArticleHighlight(
            id = "${article.id}_${System.currentTimeMillis()}",
            articleId = article.id,
            articleTitle = article.title,
            sourceTitle = article.sourceTitle,
            articleUrl = article.link,
            quoteText = clean,
            createdAt = System.currentTimeMillis()
        )
        val updated = (listOf(entry) + current).take(120)
        persistHighlights(updated)
        return updated
    }

    fun removeHighlight(id: String): List<ArticleHighlight> {
        val updated = loadHighlights().filterNot { it.id == id }
        persistHighlights(updated)
        return updated
    }

    private fun persistHighlights(list: List<ArticleHighlight>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                org.json.JSONObject().apply {
                    put("id", item.id)
                    put("articleId", item.articleId)
                    put("articleTitle", item.articleTitle)
                    put("sourceTitle", item.sourceTitle)
                    put("articleUrl", item.articleUrl)
                    put("quote", item.quoteText)
                    put("createdAt", item.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_HIGHLIGHTS, arr.toString()).apply()
    }

    fun loadReadingStats(): ReadingStats {
        return ReadingStats(
            totalReadCount = prefs.getInt(KEY_STATS_TOTAL_READ, 0),
            totalMinutesRead = prefs.getInt(KEY_STATS_TOTAL_MINS, 0),
            streakDays = prefs.getInt(KEY_STATS_STREAK, 0),
            lastReadDayKey = prefs.getString(KEY_STATS_LAST_DAY, "") ?: ""
        )
    }

    fun recordStoryRead(readTimeMinutes: Int): ReadingStats {
        val current = loadReadingStats()
        val today = java.time.LocalDate.now()
        val todayKey = today.toString()
        val newStreak = when {
            current.lastReadDayKey == todayKey -> current.streakDays.coerceAtLeast(1)
            current.lastReadDayKey == today.minusDays(1).toString() -> current.streakDays + 1
            else -> 1
        }
        val updated = ReadingStats(
            totalReadCount = current.totalReadCount + 1,
            totalMinutesRead = current.totalMinutesRead + readTimeMinutes.coerceIn(1, 30),
            streakDays = newStreak,
            lastReadDayKey = todayKey
        )
        prefs.edit()
            .putInt(KEY_STATS_TOTAL_READ, updated.totalReadCount)
            .putInt(KEY_STATS_TOTAL_MINS, updated.totalMinutesRead)
            .putInt(KEY_STATS_STREAK, updated.streakDays)
            .putString(KEY_STATS_LAST_DAY, updated.lastReadDayKey)
            .apply()
        return updated
    }

    companion object {
        private const val KEY_SEEDED_V2 = "starter_sources_seeded_v2"
        private const val KEY_THEME_MODE = "pref_theme_mode"
        private const val KEY_COLOR_PALETTE = "pref_color_palette"
        private const val KEY_APP_FONT_FAMILY = "pref_app_font_family"
        private const val KEY_FEED_LAYOUT = "pref_feed_layout"
        private const val KEY_FLIP_ANIMATION_STYLE = "pref_flip_animation_style"
        private const val KEY_SELECTED_CITY = "pref_selected_city"
        private const val KEY_FONT_SCALE = "pref_font_scale"
        private const val KEY_USE_SERIF = "pref_use_serif"
        private const val KEY_NO_IMAGE_MODE = "pref_no_image_mode"
        private const val KEY_HIGH_REFRESH_RATE = "pref_high_refresh_rate"
        private const val KEY_AUTO_EXTRACT = "pref_auto_extract"
        private const val KEY_COLORFUL_CARDS = "pref_colorful_cards"
        private const val KEY_DYNAMIC_BACKGROUND = "pref_dynamic_background"
        private const val KEY_MATTE_GRAIN = "pref_matte_grain"
        private const val KEY_SHOW_MARKET_TICKER = "pref_show_market_ticker"
        private const val KEY_MARKET_WATCHLIST = "pref_market_watchlist_v1"
        private const val KEY_MARKET_QUOTES_CACHE = "pref_market_quotes_cache_v1"
        private const val KEY_PERSONALIZED_RANKING = "pref_personalized_ranking"
        private const val KEY_GROUP_CLUSTERS = "pref_group_clusters"
        private const val KEY_DATA_SAVER = "pref_data_saver_mode"
        private const val KEY_WIFI_ONLY_SYNC = "pref_wifi_only_sync"
        private const val KEY_FOLLOWED_TOPICS = "pref_followed_topics"
        private const val KEY_MUTED_KEYWORDS = "pref_muted_keywords"
        private const val KEY_CUSTOM_READING_LISTS = "pref_custom_reading_lists"
        private const val KEY_RECENT_SEARCHES = "pref_recent_searches"
        private const val KEY_HIGHLIGHTS = "pref_saved_highlights_v1"
        private const val KEY_STATS_TOTAL_READ = "pref_stats_total_read"
        private const val KEY_STATS_TOTAL_MINS = "pref_stats_total_mins"
        private const val KEY_STATS_STREAK = "pref_stats_streak_days"
        private const val KEY_STATS_LAST_DAY = "pref_stats_last_day"
    }
}
