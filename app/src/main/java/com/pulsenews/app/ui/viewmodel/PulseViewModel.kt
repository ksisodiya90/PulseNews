package com.pulsenews.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.data.local.RssSourceEntity
import com.pulsenews.app.data.remote.FeedDiscoveryService
import com.pulsenews.app.data.remote.FeedStarterPack
import com.pulsenews.app.data.remote.MarketDataService
import com.pulsenews.app.data.repository.NewsRepository
import com.pulsenews.app.domain.engine.DailyBriefingArchive
import com.pulsenews.app.domain.engine.DigestItem
import com.pulsenews.app.domain.engine.NewsIntelligenceEngine
import com.pulsenews.app.domain.engine.StoryCluster
import com.pulsenews.app.domain.model.AppColorPalette
import com.pulsenews.app.domain.model.AppFontFamily
import com.pulsenews.app.domain.model.ArticleHighlight
import com.pulsenews.app.domain.model.DiscoveredFeed
import com.pulsenews.app.domain.model.FeedFetchResult
import com.pulsenews.app.domain.model.FeedLayoutMode
import com.pulsenews.app.domain.model.FlipAnimationStyle
import com.pulsenews.app.domain.model.HealthStatus
import com.pulsenews.app.domain.model.MarketQuote
import com.pulsenews.app.domain.model.MarketWatchItem
import com.pulsenews.app.domain.model.NewsRegion
import com.pulsenews.app.domain.model.ReadingStats
import com.pulsenews.app.domain.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

enum class NewsScope(val label: String) {
    ALL("All"),
    INDIA("India"),
    INTERNATIONAL("World"),
    LOCAL("Local")
}

enum class ArticleReadFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    BOOKMARKED("Saved")
}

enum class ArticleTimeFilter(val label: String) {
    ANYTIME("Anytime"),
    TODAY_24H("Last 24h"),
    THIS_WEEK("This Week")
}

enum class ArticleSortOrder(val label: String) {
    NEWEST("Newest"),
    SHORTEST_READ("Quick Reads"),
    LONGEST_READ("Deep Reads")
}

enum class SourceHealthFilter { ALL, HEALTHY, ISSUES }

data class PulseUiState(
    val articles: List<ArticleEntity> = emptyList(),
    val bookmarkedArticles: List<ArticleEntity> = emptyList(),
    val sources: List<RssSourceEntity> = emptyList(),
    val offlineReadyCount: Int = 0,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isDownloadingOfflinePack: Boolean = false,
    // Appearance, Offline & Layout Preferences
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorPalette: AppColorPalette = AppColorPalette.DYNAMIC,
    val appFontFamily: AppFontFamily = AppFontFamily.SYSTEM,
    val feedLayoutMode: FeedLayoutMode = FeedLayoutMode.BIG_LIST,
    val flipAnimationStyle: FlipAnimationStyle = FlipAnimationStyle.FLIPBOARD,
    val noImageMode: Boolean = false,
    val dataSaverMode: Boolean = false,
    val wifiOnlyOfflineSync: Boolean = true,
    val highRefreshRate: Boolean = true,
    val autoExtractEnabled: Boolean = true,
    val colorfulCards: Boolean = true,
    val dynamicBackground: Boolean = true,
    val matteGrainEnabled: Boolean = true,
    val showMarketTicker: Boolean = true,
    val detectedMaxRefreshHz: Int = 60,
    // Personalization, Topic Controls & Clustering
    val personalizedRanking: Boolean = true,
    val groupStoryClusters: Boolean = true,
    val followedTopics: Set<String> = emptySet(),
    val mutedKeywords: Set<String> = emptySet(),
    val recentSearches: List<String> = emptyList(),
    // Reading Lists, Highlights & Habits
    val customReadingLists: List<String> = emptyList(),
    val selectedReadingListFilter: String = "All",
    val highlights: List<ArticleHighlight> = emptyList(),
    val readingStats: ReadingStats = ReadingStats(),
    // Live Market & Bullion Ticker
    val marketWatchlist: List<MarketWatchItem> = MarketDataService.defaultWatchlist,
    val marketQuotes: Map<String, MarketQuote> = emptyMap(),
    val isRefreshingMarkets: Boolean = false,
    val marketSearchQuery: String = "",
    val marketSearchResults: List<MarketWatchItem> = MarketDataService.curatedCatalog,
    val isSearchingMarkets: Boolean = false,
    // Scope & Local City / State / Region Edition
    val selectedScope: NewsScope = NewsScope.ALL,
    val selectedCity: String = "Bengaluru",
    val isSwitchingCity: Boolean = false,
    // Smart Feed Filters
    val readFilter: ArticleReadFilter = ArticleReadFilter.ALL,
    val timeFilter: ArticleTimeFilter = ArticleTimeFilter.ANYTIME,
    val sortOrder: ArticleSortOrder = ArticleSortOrder.NEWEST,
    val imagesOnlyFilter: Boolean = false,
    val selectedCategory: String = "All",
    val selectedSourceId: Long? = null,
    val articleSearchQuery: String = "",
    val isArticleSearchActive: Boolean = false,
    // Full-Article Reader Extraction
    val extractingArticleIds: Set<Long> = emptySet(),
    val readerFontScale: Float = 1.0f,
    val readerUseSerif: Boolean = false,
    // RSS Sources & Health Center
    val sourceHealthFilter: SourceHealthFilter = SourceHealthFilter.ALL,
    val isCheckingAllHealth: Boolean = false,
    val healthCheckCheckedCount: Int = 0,
    val healthCheckTotalCount: Int = 0,
    val checkingSourceIds: Set<Long> = emptySet(),
    // Discovery, Packs & Custom RSS
    val discoveryQuery: String = "",
    val discoveryCategoryFilter: String = "All",
    val isSearchingFeeds: Boolean = false,
    val discoveredFeeds: List<DiscoveredFeed> = FeedDiscoveryService.curatedCatalog,
    val subscribingUrls: Set<String> = emptySet(),
    val subscribingPackIds: Set<String> = emptySet(),
    val customUrlInput: String = "",
    val customTitleInput: String = "",
    val customCategoryInput: String = "Custom",
    val customRegionInput: NewsRegion = NewsRegion.INTERNATIONAL,
    val isValidatingCustomUrl: Boolean = false,
    val customValidationResult: FeedFetchResult? = null,
    val snackbarMessage: String? = null,
    // Pre-computed off-main-thread collections (O(1) reads during 120Hz Compose rendering!)
    val subscribedFeedUrls: Set<String> = emptySet(),
    val availableCategories: List<String> = listOf("All"),
    val availableReadingLists: List<String> = NewsIntelligenceEngine.defaultReadingLists,
    val filteredBookmarkedArticles: List<ArticleEntity> = emptyList(),
    val mutedHiddenCount: Int = 0,
    val filteredArticles: List<ArticleEntity> = emptyList(),
    val storyClusters: List<StoryCluster> = emptyList(),
    val quickDigest: List<DigestItem> = emptyList(),
    val dailyArchives: List<DailyBriefingArchive> = emptyList(),
    val suggestedFeeds: List<DiscoveredFeed> = emptyList()
) {
    val activeSmartFilterCount: Int
        get() {
            var count = 0
            if (readFilter != ArticleReadFilter.ALL) count++
            if (timeFilter != ArticleTimeFilter.ANYTIME) count++
            if (sortOrder != ArticleSortOrder.NEWEST) count++
            if (imagesOnlyFilter) count++
            return count
        }

    val filteredSources: List<RssSourceEntity>
        get() = sources.filter { source ->
            when (sourceHealthFilter) {
                SourceHealthFilter.ALL -> true
                SourceHealthFilter.HEALTHY -> source.healthEnum == HealthStatus.HEALTHY
                SourceHealthFilter.ISSUES -> source.healthEnum == HealthStatus.DEGRADED ||
                    source.healthEnum == HealthStatus.ERROR
            }
        }

    val healthyCount: Int get() = sources.count { it.healthEnum == HealthStatus.HEALTHY }
    val degradedCount: Int get() = sources.count { it.healthEnum == HealthStatus.DEGRADED }
    val errorCount: Int get() = sources.count { it.healthEnum == HealthStatus.ERROR }
    val averageLatencyMs: Long?
        get() {
            val values = sources.mapNotNull { it.lastLatencyMs }.filter { it > 0 }
            return if (values.isEmpty()) null else values.average().toLong()
        }

    val healthCheckProgress: Float
        get() = if (healthCheckTotalCount <= 0) 0f
        else (healthCheckCheckedCount.toFloat() / healthCheckTotalCount.toFloat()).coerceIn(0f, 1f)
}

class PulseViewModel(
    private val repository: NewsRepository
) : ViewModel() {

    private val initialPrefs = repository.loadPreferences()
    private val initialWatchlist = repository.loadMarketWatchlist()
    private val initialQuotes = repository.loadCachedMarketQuotes()
    private val initialHighlights = repository.loadHighlights()
    private val initialReadingStats = repository.loadReadingStats()

    private val localState = MutableStateFlow(
        PulseUiState(
            themeMode = initialPrefs.themeMode,
            colorPalette = initialPrefs.colorPalette,
            appFontFamily = initialPrefs.appFontFamily,
            feedLayoutMode = initialPrefs.feedLayoutMode,
            flipAnimationStyle = initialPrefs.flipAnimationStyle,
            noImageMode = initialPrefs.noImageMode,
            dataSaverMode = initialPrefs.dataSaverMode,
            wifiOnlyOfflineSync = initialPrefs.wifiOnlyOfflineSync,
            highRefreshRate = initialPrefs.highRefreshRate,
            autoExtractEnabled = initialPrefs.autoExtractEnabled,
            colorfulCards = initialPrefs.colorfulCards,
            dynamicBackground = initialPrefs.dynamicBackground,
            matteGrainEnabled = initialPrefs.matteGrainEnabled,
            showMarketTicker = initialPrefs.showMarketTicker,
            personalizedRanking = initialPrefs.personalizedRanking,
            groupStoryClusters = initialPrefs.groupStoryClusters,
            followedTopics = initialPrefs.followedTopics,
            mutedKeywords = initialPrefs.mutedKeywords,
            customReadingLists = initialPrefs.customReadingLists,
            recentSearches = initialPrefs.recentSearches,
            highlights = initialHighlights,
            readingStats = initialReadingStats,
            marketWatchlist = initialWatchlist,
            marketQuotes = initialQuotes,
            selectedCity = initialPrefs.selectedCity,
            readerFontScale = initialPrefs.readerFontScale,
            readerUseSerif = initialPrefs.readerUseSerif
        )
    )
    private var searchJob: Job? = null
    private var marketSearchJob: Job? = null
    private var articleSearchJob: Job? = null

    val uiState: StateFlow<PulseUiState> = combine(
        localState,
        repository.articlesFlow,
        repository.bookmarkedArticlesFlow,
        repository.sourcesFlow,
        repository.offlineReadyCountFlow
    ) { state, articles, bookmarks, sources, offlineCount ->
        computeDerivedUiState(state, articles, bookmarks, sources, offlineCount)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = localState.value
        )

    private fun computeDerivedUiState(
        state: PulseUiState,
        articles: List<ArticleEntity>,
        bookmarks: List<ArticleEntity>,
        sources: List<RssSourceEntity>,
        offlineCount: Int
    ): PulseUiState {
        val now = System.currentTimeMillis()
        val subscribedUrls = sources.map { it.feedUrl.trim().lowercase().trimEnd('/') }.toSet()

        val scopedSources = when (state.selectedScope) {
            NewsScope.ALL -> sources
            NewsScope.INDIA -> sources.filter { it.regionEnum == NewsRegion.INDIA }
            NewsScope.INTERNATIONAL -> sources.filter { it.regionEnum == NewsRegion.INTERNATIONAL }
            NewsScope.LOCAL -> sources.filter { it.regionEnum == NewsRegion.LOCAL }
        }
        val categories = listOf("All") + scopedSources.map { it.category }.distinct().sorted()

        val readingLists = (NewsIntelligenceEngine.defaultReadingLists +
            state.customReadingLists +
            bookmarks.map { it.readingList.ifBlank { "Saved" } }).distinct()

        val filteredBookmarks = if (state.selectedReadingListFilter == "All") bookmarks
        else bookmarks.filter { it.readingList.equals(state.selectedReadingListFilter, ignoreCase = true) }

        val (unmutedArticles, mutedCount) = NewsIntelligenceEngine.applyMutes(articles, state.mutedKeywords)

        val cutoff = when (state.timeFilter) {
            ArticleTimeFilter.ANYTIME -> 0L
            ArticleTimeFilter.TODAY_24H -> now - TimeUnit.HOURS.toMillis(24)
            ArticleTimeFilter.THIS_WEEK -> now - TimeUnit.DAYS.toMillis(7)
        }
        val query = state.articleSearchQuery.trim()

        val filtered = unmutedArticles.filter { article ->
            val matchesScope = if (state.selectedSourceId != null) true else when (state.selectedScope) {
                NewsScope.ALL -> true
                NewsScope.INDIA -> article.regionEnum == NewsRegion.INDIA
                NewsScope.INTERNATIONAL -> article.regionEnum == NewsRegion.INTERNATIONAL
                NewsScope.LOCAL -> article.regionEnum == NewsRegion.LOCAL
            }
            val matchesRead = when (state.readFilter) {
                ArticleReadFilter.ALL -> true
                ArticleReadFilter.UNREAD -> !article.isRead
                ArticleReadFilter.BOOKMARKED -> article.isBookmarked
            }
            val matchesTime = cutoff == 0L || article.publishedAt >= cutoff
            val matchesImage = !state.imagesOnlyFilter || state.noImageMode || !article.imageUrl.isNullOrBlank()
            val matchesSource = state.selectedSourceId == null || article.sourceId == state.selectedSourceId
            val matchesCategory = state.selectedSourceId != null ||
                state.selectedCategory == "All" ||
                article.sourceCategory.equals(state.selectedCategory, ignoreCase = true)
            val matchesSearch = query.isBlank() ||
                article.title.contains(query, ignoreCase = true) ||
                article.summary.contains(query, ignoreCase = true) ||
                article.sourceTitle.contains(query, ignoreCase = true) ||
                article.sourceCategory.contains(query, ignoreCase = true) ||
                (article.fullContentText?.contains(query, ignoreCase = true) == true)

            matchesScope && matchesRead && matchesTime && matchesImage &&
                matchesSource && matchesCategory && matchesSearch
        }

        val sorted = when (state.sortOrder) {
            ArticleSortOrder.NEWEST -> {
                if (state.personalizedRanking && query.isBlank() && state.selectedSourceId == null) {
                    NewsIntelligenceEngine.rankForYou(filtered, state.followedTopics, now)
                } else {
                    filtered.sortedByDescending { it.publishedAt }
                }
            }
            ArticleSortOrder.SHORTEST_READ -> filtered.sortedWith(
                compareBy<ArticleEntity> { it.readTimeMinutes }.thenByDescending { it.publishedAt }
            )
            ArticleSortOrder.LONGEST_READ -> filtered.sortedWith(
                compareByDescending<ArticleEntity> { it.readTimeMinutes }.thenByDescending { it.publishedAt }
            )
        }

        val clusters = if (state.groupStoryClusters && query.isBlank() && state.selectedSourceId == null) {
            NewsIntelligenceEngine.clusterStories(sorted)
        } else {
            sorted.map { StoryCluster(id = "single_${it.id}", lead = it) }
        }

        val quickDigest = NewsIntelligenceEngine.buildQuickDigest(unmutedArticles, state.followedTopics, maxItems = 6)
        val dailyArchives = NewsIntelligenceEngine.buildDailyArchives(unmutedArticles, state.followedTopics, nowMs = now)

        val unsubscribed = FeedDiscoveryService.curatedCatalog.filter { feed ->
            feed.feedUrl.trim().lowercase().trimEnd('/') !in subscribedUrls
        }
        val suggested = when (state.selectedScope) {
            NewsScope.INDIA, NewsScope.LOCAL -> {
                (unsubscribed.filter { it.region == NewsRegion.INDIA } +
                    unsubscribed.filter { it.region != NewsRegion.INDIA }).take(10)
            }
            NewsScope.INTERNATIONAL -> {
                (unsubscribed.filter { it.region == NewsRegion.INTERNATIONAL } +
                    unsubscribed.filter { it.region != NewsRegion.INTERNATIONAL }).take(10)
            }
            NewsScope.ALL -> unsubscribed.take(10)
        }

        return state.copy(
            articles = articles,
            bookmarkedArticles = bookmarks,
            sources = sources,
            offlineReadyCount = offlineCount,
            subscribedFeedUrls = subscribedUrls,
            availableCategories = categories,
            availableReadingLists = readingLists,
            filteredBookmarkedArticles = filteredBookmarks,
            mutedHiddenCount = mutedCount,
            filteredArticles = sorted,
            storyClusters = clusters,
            quickDigest = quickDigest,
            dailyArchives = dailyArchives,
            suggestedFeeds = suggested
        )
    }

    init {
        viewModelScope.launch {
            repository.ensureStarterSourcesSeeded()
            refreshAllFeeds(silent = true)
            localState.update { it.copy(isInitialLoading = false) }
        }
        viewModelScope.launch {
            if (localState.value.showMarketTicker) {
                refreshMarketQuotes(silent = true)
            }
        }
    }

    fun observeArticle(articleId: Long): Flow<ArticleEntity?> = repository.observeArticle(articleId)

    // --- Theme, Palette, Layout & Display Settings ---

    fun setThemeMode(mode: ThemeMode) {
        repository.saveThemeMode(mode)
        localState.update { it.copy(themeMode = mode) }
    }

    fun setColorPalette(palette: AppColorPalette) {
        repository.saveColorPalette(palette)
        localState.update { it.copy(colorPalette = palette) }
    }

    fun setFeedLayoutMode(mode: FeedLayoutMode) {
        repository.saveFeedLayoutMode(mode)
        localState.update { it.copy(feedLayoutMode = mode) }
    }

    fun setNoImageMode(enabled: Boolean) {
        repository.saveNoImageMode(enabled)
        localState.update { it.copy(noImageMode = enabled) }
        showMessage(if (enabled) "No Image Mode enabled (text-only reading)" else "Article images restored")
    }

    fun setHighRefreshRate(enabled: Boolean) {
        repository.saveHighRefreshRate(enabled)
        localState.update { it.copy(highRefreshRate = enabled) }
    }

    fun setColorfulCards(enabled: Boolean) {
        repository.saveColorfulCards(enabled)
        localState.update { it.copy(colorfulCards = enabled) }
    }

    fun setDynamicBackground(enabled: Boolean) {
        repository.saveDynamicBackground(enabled)
        localState.update { it.copy(dynamicBackground = enabled) }
    }

    fun setMatteGrainEnabled(enabled: Boolean) {
        repository.saveMatteGrainEnabled(enabled)
        localState.update { it.copy(matteGrainEnabled = enabled) }
    }

    fun setFlipAnimationStyle(style: FlipAnimationStyle) {
        repository.saveFlipAnimationStyle(style)
        localState.update { it.copy(flipAnimationStyle = style) }
    }

    // --- Live Market & Bullion Watchlist ---

    fun setShowMarketTicker(enabled: Boolean) {
        repository.saveShowMarketTicker(enabled)
        localState.update { it.copy(showMarketTicker = enabled) }
        if (enabled) {
            refreshMarketQuotes(silent = true)
        }
    }

    fun refreshMarketQuotes(silent: Boolean = false) {
        if (localState.value.isRefreshingMarkets) return
        val watchlist = localState.value.marketWatchlist
        if (watchlist.isEmpty()) return
        viewModelScope.launch {
            localState.update { it.copy(isRefreshingMarkets = true) }
            val quotes = runCatching { repository.fetchMarketQuotes(watchlist) }.getOrDefault(emptyList())
            localState.update { state ->
                val merged = state.marketQuotes.toMutableMap()
                quotes.forEach { merged[it.item.symbol] = it }
                state.copy(
                    isRefreshingMarkets = false,
                    marketQuotes = merged,
                    snackbarMessage = if (!silent) {
                        if (quotes.isNotEmpty()) "Updated ${quotes.size} live market quotes"
                        else "Could not refresh market quotes right now"
                    } else state.snackbarMessage
                )
            }
        }
    }

    fun addMarketWatchItem(item: MarketWatchItem) {
        val current = localState.value.marketWatchlist
        if (current.any { it.symbol.equals(item.symbol, ignoreCase = true) }) {
            showMessage("${item.shortLabel} is already on your ticker")
            return
        }
        val updated = current + item
        repository.saveMarketWatchlist(updated)
        localState.update { it.copy(marketWatchlist = updated, showMarketTicker = true) }
        repository.saveShowMarketTicker(true)
        showMessage("Pinned ${item.shortLabel} to your Market Ticker")
        refreshMarketQuotes(silent = true)
    }

    fun removeMarketWatchItem(symbol: String) {
        val current = localState.value.marketWatchlist
        val removed = current.firstOrNull { it.symbol.equals(symbol, ignoreCase = true) } ?: return
        val updated = current.filterNot { it.symbol.equals(symbol, ignoreCase = true) }
        repository.saveMarketWatchlist(updated)
        localState.update { it.copy(marketWatchlist = updated) }
        showMessage("Removed ${removed.shortLabel} from ticker")
    }

    fun resetMarketWatchlist() {
        val defaults = MarketDataService.defaultWatchlist
        repository.saveMarketWatchlist(defaults)
        localState.update { it.copy(marketWatchlist = defaults, showMarketTicker = true) }
        repository.saveShowMarketTicker(true)
        showMessage("Restored default Market & Bullion watchlist")
        refreshMarketQuotes(silent = true)
    }

    fun updateMarketSearchQuery(query: String) {
        localState.update { it.copy(marketSearchQuery = query) }
        marketSearchJob?.cancel()
        if (query.isBlank()) {
            localState.update {
                it.copy(
                    marketSearchResults = MarketDataService.curatedCatalog,
                    isSearchingMarkets = false
                )
            }
            return
        }
        marketSearchJob = viewModelScope.launch {
            delay(280)
            localState.update { it.copy(isSearchingMarkets = true) }
            val results = runCatching { repository.searchMarketSymbols(query) }
                .getOrDefault(MarketDataService.curatedCatalog)
            localState.update {
                it.copy(
                    marketSearchResults = results,
                    isSearchingMarkets = false
                )
            }
        }
    }

    fun updateDetectedMaxRefreshHz(maxHz: Int) {
        localState.update { it.copy(detectedMaxRefreshHz = maxHz) }
    }

    fun setAutoExtractEnabled(enabled: Boolean) {
        repository.saveAutoExtractEnabled(enabled)
        localState.update { it.copy(autoExtractEnabled = enabled) }
    }

    fun triggerFullArticleBackgroundSync() {
        repository.triggerBackgroundExtraction()
        showMessage("Background full-article extraction started")
    }

    fun clearCachedArticles() {
        viewModelScope.launch {
            repository.clearCachedArticles()
            showMessage("Cleared cached articles (bookmarks preserved)")
        }
    }

    fun cycleFeedLayoutMode() {
        val entries = FeedLayoutMode.entries
        val next = entries[(entries.indexOf(localState.value.feedLayoutMode) + 1) % entries.size]
        setFeedLayoutMode(next)
        showMessage("Layout: ${next.label}")
    }

    // --- Scope, Local City & Smart Filters ---

    fun selectScope(scope: NewsScope) {
        localState.update {
            it.copy(
                selectedScope = scope,
                selectedCategory = "All",
                selectedSourceId = null
            )
        }
    }

    fun selectLocalCity(cityName: String) {
        val clean = cityName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            localState.update {
                it.copy(
                    selectedCity = clean,
                    selectedScope = NewsScope.LOCAL,
                    selectedCategory = "All",
                    selectedSourceId = null,
                    isSwitchingCity = true
                )
            }
            val added = runCatching { repository.selectLocalCity(clean) }.getOrDefault(0)
            localState.update { it.copy(isSwitchingCity = false) }
            showMessage("Loaded $added local stories for $clean")
        }
    }

    fun setReadFilter(filter: ArticleReadFilter) {
        localState.update { it.copy(readFilter = filter) }
    }

    fun setTimeFilter(filter: ArticleTimeFilter) {
        localState.update { it.copy(timeFilter = filter) }
    }

    fun setSortOrder(order: ArticleSortOrder) {
        localState.update { it.copy(sortOrder = order) }
    }

    fun setImagesOnlyFilter(enabled: Boolean) {
        localState.update { it.copy(imagesOnlyFilter = enabled) }
    }

    fun resetSmartFilters() {
        localState.update {
            it.copy(
                readFilter = ArticleReadFilter.ALL,
                timeFilter = ArticleTimeFilter.ANYTIME,
                sortOrder = ArticleSortOrder.NEWEST,
                imagesOnlyFilter = false,
                selectedCategory = "All"
            )
        }
    }

    fun selectCategory(category: String) {
        localState.update { it.copy(selectedCategory = category, selectedSourceId = null) }
    }

    fun selectSourceFilter(sourceId: Long?) {
        localState.update {
            it.copy(
                selectedSourceId = sourceId,
                selectedCategory = "All",
                selectedScope = if (sourceId != null) NewsScope.ALL else it.selectedScope
            )
        }
    }

    fun toggleArticleSearch(active: Boolean) {
        if (!active) articleSearchJob?.cancel()
        localState.update {
            it.copy(
                isArticleSearchActive = active,
                articleSearchQuery = if (!active) "" else it.articleSearchQuery
            )
        }
    }

    fun updateArticleSearchQuery(query: String) {
        articleSearchJob?.cancel()
        if (query.isEmpty()) {
            localState.update { it.copy(articleSearchQuery = "") }
            return
        }
        articleSearchJob = viewModelScope.launch {
            delay(120)
            localState.update { it.copy(articleSearchQuery = query) }
        }
    }

    // --- Feed Refresh & Full-Article Extraction ---

    fun refreshAllFeeds(silent: Boolean = false) {
        if (localState.value.isRefreshing) return
        if (localState.value.showMarketTicker) {
            refreshMarketQuotes(silent = true)
        }
        viewModelScope.launch {
            localState.update { it.copy(isRefreshing = true) }
            val added = runCatching { repository.refreshAllFeeds() }.getOrDefault(0)
            localState.update {
                it.copy(
                    isRefreshing = false,
                    isInitialLoading = false,
                    snackbarMessage = if (!silent) {
                        if (added > 0) "Synced $added new ${if (added == 1) "story" else "stories"} · extracting full articles in background"
                        else "All feeds are up to date"
                    } else it.snackbarMessage
                )
            }
        }
    }

    fun ensureFullArticleExtracted(articleId: Long, forceRefresh: Boolean = false) {
        if (articleId in localState.value.extractingArticleIds) return
        viewModelScope.launch {
            localState.update { it.copy(extractingArticleIds = it.extractingArticleIds + articleId) }
            val success = runCatching { repository.extractFullArticle(articleId, forceRefresh) }.getOrDefault(false)
            localState.update { it.copy(extractingArticleIds = it.extractingArticleIds - articleId) }
            if (forceRefresh) {
                showMessage(if (success) "Full article refreshed in Reader Mode" else "Publisher limited full-text extraction")
            }
        }
    }

    fun toggleBookmark(articleId: Long) {
        viewModelScope.launch { repository.toggleBookmark(articleId) }
    }

    fun markArticleRead(articleId: Long) {
        viewModelScope.launch {
            val target = uiState.value.articles.firstOrNull { it.id == articleId }
            val wasUnread = target == null || !target.isRead
            repository.markRead(articleId)
            if (wasUnread) {
                val stats = repository.recordStoryRead(target?.readTimeMinutes ?: 2)
                localState.update { it.copy(readingStats = stats) }
            }
        }
    }

    fun saveHighlight(article: ArticleEntity, quoteText: String) {
        val updated = repository.addHighlight(article, quoteText)
        localState.update { it.copy(highlights = updated) }
        showMessage("Saved highlight to Saved → Highlights")
    }

    fun removeHighlight(id: String) {
        val updated = repository.removeHighlight(id)
        localState.update { it.copy(highlights = updated) }
    }

    fun markAllRead() {
        viewModelScope.launch {
            repository.markAllRead()
            showMessage("Marked all stories as read")
        }
    }

    // --- RSS Sources & Health Center ---

    fun setSourceHealthFilter(filter: SourceHealthFilter) {
        localState.update { it.copy(sourceHealthFilter = filter) }
    }

    fun checkSingleSourceHealth(source: RssSourceEntity) {
        if (source.id in localState.value.checkingSourceIds) return
        viewModelScope.launch {
            localState.update { it.copy(checkingSourceIds = it.checkingSourceIds + source.id) }
            val report = repository.checkSourceHealth(source.id)
            localState.update { it.copy(checkingSourceIds = it.checkingSourceIds - source.id) }
            if (report != null) {
                val label = when (report.status) {
                    HealthStatus.HEALTHY -> "${source.title}: Healthy (${report.httpCode} · ${report.latencyMs} ms)"
                    HealthStatus.DEGRADED -> "${source.title}: Slow or empty (${report.latencyMs} ms)"
                    HealthStatus.ERROR -> "${source.title}: ${report.errorMessage ?: "Unreachable"}"
                    HealthStatus.UNKNOWN -> "${source.title}: Status unknown"
                }
                showMessage(label)
            }
        }
    }

    fun checkAllSourcesHealth() {
        if (localState.value.isCheckingAllHealth) return
        viewModelScope.launch {
            localState.update {
                it.copy(
                    isCheckingAllHealth = true,
                    healthCheckCheckedCount = 0,
                    healthCheckTotalCount = uiState.value.sources.size
                )
            }
            repository.checkAllSourcesHealth { checked, total ->
                localState.update {
                    it.copy(
                        healthCheckCheckedCount = checked,
                        healthCheckTotalCount = total
                    )
                }
            }
            localState.update { it.copy(isCheckingAllHealth = false) }
            val current = uiState.value
            showMessage(
                "Health scan complete: ${current.healthyCount} healthy, ${current.degradedCount + current.errorCount} issues"
            )
        }
    }

    fun deleteSource(source: RssSourceEntity) {
        viewModelScope.launch {
            repository.deleteSource(source.id)
            if (localState.value.selectedSourceId == source.id) {
                localState.update { it.copy(selectedSourceId = null) }
            }
            showMessage("Removed ${source.title}")
        }
    }

    // --- Search & Discover Feeds ---

    fun updateDiscoveryQuery(query: String) {
        localState.update { it.copy(discoveryQuery = query) }
        searchJob?.cancel()
        if (query.isBlank()) {
            localState.update {
                it.copy(
                    isSearchingFeeds = false,
                    discoveredFeeds = FeedDiscoveryService.curatedCatalog
                )
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(350)
            localState.update { it.copy(isSearchingFeeds = true) }
            val results = repository.searchDiscoverableFeeds(query)
            localState.update {
                it.copy(
                    isSearchingFeeds = false,
                    discoveredFeeds = results
                )
            }
        }
    }

    fun setDiscoveryCategoryFilter(category: String) {
        localState.update { it.copy(discoveryCategoryFilter = category) }
    }

    fun subscribeToDiscoveredFeed(feed: DiscoveredFeed) {
        val key = feed.feedUrl.trim().lowercase().trimEnd('/')
        if (key in localState.value.subscribingUrls) return
        viewModelScope.launch {
            localState.update { it.copy(subscribingUrls = it.subscribingUrls + key) }
            val result = repository.addDiscoveredFeed(feed)
            localState.update { it.copy(subscribingUrls = it.subscribingUrls - key) }
            result.onSuccess { saved ->
                showMessage("Subscribed to ${saved.title}")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not subscribe to feed")
            }
        }
    }

    fun subscribeToPack(pack: FeedStarterPack) {
        if (pack.id in localState.value.subscribingPackIds) return
        viewModelScope.launch {
            localState.update { it.copy(subscribingPackIds = it.subscribingPackIds + pack.id) }
            val addedCount = runCatching { repository.subscribeFeedPack(pack) }.getOrDefault(0)
            localState.update { it.copy(subscribingPackIds = it.subscribingPackIds - pack.id) }
            showMessage(
                if (addedCount > 0) "Added $addedCount ${if (addedCount == 1) "source" else "sources"} from ${pack.title}"
                else "You're already following all feeds in ${pack.title}"
            )
        }
    }

    // --- Custom RSS Link Flow ---

    fun updateCustomUrlInput(url: String) {
        localState.update {
            it.copy(
                customUrlInput = url,
                customValidationResult = if (url != it.customUrlInput) null else it.customValidationResult
            )
        }
    }

    fun updateCustomTitleInput(title: String) {
        localState.update { it.copy(customTitleInput = title) }
    }

    fun updateCustomCategoryInput(category: String) {
        localState.update { it.copy(customCategoryInput = category) }
    }

    fun updateCustomRegionInput(region: NewsRegion) {
        localState.update { it.copy(customRegionInput = region) }
    }

    fun validateCustomRssUrl() {
        val raw = localState.value.customUrlInput.trim()
        if (raw.isBlank()) return
        viewModelScope.launch {
            localState.update { it.copy(isValidatingCustomUrl = true, customValidationResult = null) }
            val result = repository.validateCustomFeed(raw)
            localState.update {
                it.copy(
                    isValidatingCustomUrl = false,
                    customValidationResult = result,
                    customTitleInput = result.parsedFeed?.title ?: it.customTitleInput
                )
            }
        }
    }

    fun confirmAddCustomRss(onSuccess: () -> Unit) {
        val validation = localState.value.customValidationResult ?: return
        viewModelScope.launch {
            val result = repository.addSourceFromValidation(
                fetchResult = validation,
                customTitle = localState.value.customTitleInput,
                category = localState.value.customCategoryInput,
                region = localState.value.customRegionInput
            )
            result.onSuccess { saved ->
                resetCustomRssForm()
                showMessage("Added ${saved.title} (${saved.articleCount} stories)")
                onSuccess()
            }.onFailure { err ->
                showMessage(err.message ?: "Unable to add custom feed")
            }
        }
    }

    fun resetCustomRssForm() {
        localState.update {
            it.copy(
                customUrlInput = "",
                customTitleInput = "",
                customCategoryInput = "Custom",
                customRegionInput = NewsRegion.INTERNATIONAL,
                isValidatingCustomUrl = false,
                customValidationResult = null
            )
        }
    }

    // --- Global App Typography ---

    fun setAppFontFamily(fontFamily: AppFontFamily) {
        repository.saveAppFontFamily(fontFamily)
        localState.update { it.copy(appFontFamily = fontFamily) }
        showMessage("App font changed to ${fontFamily.label}")
    }

    suspend fun lookupDictionaryWord(word: String): com.pulsenews.app.data.remote.DictionaryLookupResult {
        return repository.lookupDictionaryWord(word)
    }

    suspend fun lookupWebTerm(term: String, articleContext: String = ""): com.pulsenews.app.data.remote.WebLookupResult {
        return repository.lookupWebTerm(term, articleContext)
    }

    fun setReaderFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.45f)
        repository.saveReaderTypography(clamped, localState.value.readerUseSerif)
        localState.update { it.copy(readerFontScale = clamped) }
    }

    fun setReaderUseSerif(useSerif: Boolean) {
        repository.saveReaderTypography(localState.value.readerFontScale, useSerif)
        localState.update { it.copy(readerUseSerif = useSerif) }
    }

    // --- Personalization, Topic Controls & Clustering ---

    fun setPersonalizedRanking(enabled: Boolean) {
        repository.savePersonalizedRanking(enabled)
        localState.update { it.copy(personalizedRanking = enabled) }
        showMessage(if (enabled) "For You interest ranking enabled (with outlet diversity)" else "Switched to pure chronological order")
    }

    fun setGroupStoryClusters(enabled: Boolean) {
        repository.saveGroupStoryClusters(enabled)
        localState.update { it.copy(groupStoryClusters = enabled) }
    }

    fun toggleFollowTopic(topic: String) {
        val clean = topic.trim()
        if (clean.isBlank()) return
        val current = localState.value.followedTopics
        val updated = if (current.any { it.equals(clean, ignoreCase = true) }) {
            current.filterNot { it.equals(clean, ignoreCase = true) }.toSet()
        } else {
            current + clean
        }
        repository.saveFollowedTopics(updated)
        localState.update { it.copy(followedTopics = updated) }
    }

    fun addMutedKeyword(keyword: String) {
        val clean = keyword.trim()
        if (clean.length < 2) return
        val current = localState.value.mutedKeywords
        if (current.any { it.equals(clean, ignoreCase = true) }) return
        val updated = current + clean
        repository.saveMutedKeywords(updated)
        localState.update { it.copy(mutedKeywords = updated) }
        showMessage("Muted \"$clean\" across your feeds")
    }

    fun removeMutedKeyword(keyword: String) {
        val updated = localState.value.mutedKeywords.filterNot { it.equals(keyword, ignoreCase = true) }.toSet()
        repository.saveMutedKeywords(updated)
        localState.update { it.copy(mutedKeywords = updated) }
    }

    fun commitRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        val updated = (listOf(clean) + localState.value.recentSearches.filterNot { it.equals(clean, true) }).take(8)
        repository.saveRecentSearches(updated)
        localState.update { it.copy(recentSearches = updated) }
    }

    fun clearRecentSearches() {
        repository.saveRecentSearches(emptyList())
        localState.update { it.copy(recentSearches = emptyList()) }
    }

    // --- Offline Commute Pack & Data Saver ---

    fun setDataSaverMode(enabled: Boolean) {
        repository.saveDataSaverMode(enabled)
        localState.update { it.copy(dataSaverMode = enabled) }
        showMessage(if (enabled) "Data-Saver Mode enabled (compressed images & restrained media)" else "Full-resolution images restored")
    }

    fun setWifiOnlyOfflineSync(enabled: Boolean) {
        repository.saveWifiOnlyOfflineSync(enabled)
        localState.update { it.copy(wifiOnlyOfflineSync = enabled) }
    }

    fun downloadOfflineCommutePack() {
        if (localState.value.isDownloadingOfflinePack) return
        viewModelScope.launch {
            localState.update { it.copy(isDownloadingOfflinePack = true) }
            val count = runCatching { repository.downloadOfflineCommutePack(limit = 28) }.getOrDefault(0)
            localState.update { it.copy(isDownloadingOfflinePack = false) }
            showMessage(
                if (count > 0) "Downloaded $count full ${if (count == 1) "article" else "articles"} for offline commute reading"
                else "Recent stories are already cached offline"
            )
        }
    }

    // --- Reading Lists & Collections ---

    fun selectReadingListFilter(listName: String) {
        localState.update { it.copy(selectedReadingListFilter = listName) }
    }

    fun saveArticleToReadingList(articleId: Long, listName: String) {
        val clean = listName.trim().ifBlank { "Saved" }
        viewModelScope.launch {
            repository.saveArticleToReadingList(articleId, clean)
            if (clean !in localState.value.availableReadingLists) {
                val updated = (localState.value.customReadingLists + clean).distinct()
                repository.saveCustomReadingLists(updated)
                localState.update { it.copy(customReadingLists = updated) }
            }
            showMessage("Saved to \"$clean\"")
        }
    }

    fun createCustomReadingList(name: String) {
        val clean = name.trim()
        if (clean.length < 2) return
        if (clean in localState.value.availableReadingLists) return
        val updated = (localState.value.customReadingLists + clean).distinct()
        repository.saveCustomReadingLists(updated)
        localState.update { it.copy(customReadingLists = updated, selectedReadingListFilter = clean) }
        showMessage("Created reading list \"$clean\"")
    }

    // --- Cross-Device Sync & OPML Export / Import ---

    suspend fun generateOpmlExport(): String = repository.exportOpml()

    fun importOpmlText(opmlXml: String) {
        viewModelScope.launch {
            val count = runCatching { repository.importOpml(opmlXml) }.getOrDefault(0)
            showMessage(
                if (count > 0) "Imported $count new RSS ${if (count == 1) "source" else "sources"} from OPML"
                else "No new RSS sources found in OPML file"
            )
        }
    }

    suspend fun generateSyncSnapshotExport(): String = repository.exportSyncSnapshot()

    fun importSyncSnapshotText(json: String) {
        viewModelScope.launch {
            val result = runCatching { repository.importSyncSnapshot(json) }.getOrNull()
            if (result == null) {
                showMessage("Could not read Folio sync snapshot")
            } else {
                val refreshedPrefs = repository.loadPreferences()
                val refreshedWatchlist = repository.loadMarketWatchlist()
                localState.update {
                    it.copy(
                        selectedCity = refreshedPrefs.selectedCity,
                        followedTopics = refreshedPrefs.followedTopics,
                        mutedKeywords = refreshedPrefs.mutedKeywords,
                        customReadingLists = refreshedPrefs.customReadingLists,
                        marketWatchlist = refreshedWatchlist
                    )
                }
                showMessage("Synced ${result.first} sources, ${result.second} bookmarks, topics & watchlist")
            }
        }
    }

    fun notifyUser(message: String) {
        showMessage(message)
    }

    fun consumeSnackbar() {
        localState.update { it.copy(snackbarMessage = null) }
    }

    private fun showMessage(message: String) {
        localState.update { it.copy(snackbarMessage = message) }
    }

    class Factory(private val repository: NewsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PulseViewModel(repository) as T
        }
    }
}
