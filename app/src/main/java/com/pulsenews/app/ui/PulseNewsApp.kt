package com.pulsenews.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.ui.components.ActiveArticleTransform
import com.pulsenews.app.ui.components.ExpandableArticleContainerOverlay
import com.pulsenews.app.ui.components.ExpressiveFloatingBottomDock
import com.pulsenews.app.ui.components.FloatingActionPopover
import com.pulsenews.app.ui.components.FloatingActionPopoverItem
import com.pulsenews.app.ui.components.FloatingNavDestination
import com.pulsenews.app.ui.components.MarketWatchlistSheet
import com.pulsenews.app.ui.components.rememberArticleBoundsRegistry
import com.pulsenews.app.ui.components.rememberScrollChromeController
import com.pulsenews.app.ui.screens.ArticleReaderScreen
import com.pulsenews.app.ui.screens.CityPickerBottomSheet
import com.pulsenews.app.ui.screens.CustomRssBottomSheet
import com.pulsenews.app.ui.screens.NewsFeedScreen
import com.pulsenews.app.ui.screens.SavedScreen
import com.pulsenews.app.ui.screens.SearchFeedsBottomSheet
import com.pulsenews.app.ui.screens.SettingsScreen
import com.pulsenews.app.ui.screens.SourcesScreen
import com.pulsenews.app.ui.viewmodel.PulseViewModel

private const val ROUTE_TODAY = "today"
private const val ROUTE_SAVED = "saved"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_SOURCES = "sources"

@Composable
fun PulseNewsApp(viewModel: PulseViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val chromeController = rememberScrollChromeController()
    val boundsRegistry = rememberArticleBoundsRegistry()

    var activeArticleTransform by remember { mutableStateOf<ActiveArticleTransform?>(null) }
    var readerExpandProgress by remember { mutableFloatStateOf(0f) }

    var showSearchSheet by rememberSaveable { mutableStateOf(false) }
    var showCustomUrlSheet by rememberSaveable { mutableStateOf(false) }
    var showCityPickerSheet by rememberSaveable { mutableStateOf(false) }
    var showWatchlistSheet by rememberSaveable { mutableStateOf(false) }
    var sourcesActionPopoverExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentRoute) {
        chromeController.show()
        sourcesActionPopoverExpanded = false
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbar()
        }
    }

    val issueCount = uiState.errorCount + uiState.degradedCount
    val destinations = remember(issueCount) {
        listOf(
            FloatingNavDestination(
                route = ROUTE_TODAY,
                label = "Today",
                selectedIcon = Icons.Rounded.Newspaper,
                unselectedIcon = Icons.Outlined.Newspaper
            ),
            FloatingNavDestination(
                route = ROUTE_SAVED,
                label = "Saved",
                selectedIcon = Icons.Rounded.Bookmarks,
                unselectedIcon = Icons.Outlined.Bookmarks
            ),
            FloatingNavDestination(
                route = ROUTE_SETTINGS,
                label = "Settings",
                selectedIcon = Icons.Rounded.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                badgeCount = issueCount
            )
        )
    }

    val isTopLevel = currentRoute == ROUTE_TODAY || currentRoute == ROUTE_SAVED || currentRoute == ROUTE_SETTINGS

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openArticleWithContainerTransform(article: ArticleEntity, cornerDp: Float) {
        viewModel.markArticleRead(article.id)
        activeArticleTransform = ActiveArticleTransform(
            articleId = article.id,
            fallbackRect = boundsRegistry.get(article.id),
            sourceCornerDp = cornerDp
        )
    }

    // Root Surface guarantees valid LocalContentColor (onBackground) across Light, Dark, and AMOLED everywhere!
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle background depth scale when an article card expands to fullscreen
            val backgroundScale = 1f - (readerExpandProgress * 0.035f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = backgroundScale
                        scaleY = backgroundScale
                    }
            ) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_TODAY,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(ROUTE_TODAY) {
                        NewsFeedScreen(
                            uiState = uiState,
                            chromeController = chromeController,
                            boundsRegistry = boundsRegistry,
                            onRefresh = { viewModel.refreshAllFeeds() },
                            onRefreshMarkets = { viewModel.refreshMarketQuotes(silent = false) },
                            onOpenWatchlistSheet = { showWatchlistSheet = true },
                            onRemoveMarketItem = viewModel::removeMarketWatchItem,
                            onOpenDiscoverFeeds = { showSearchSheet = true },
                            onScopeSelected = viewModel::selectScope,
                            onOpenCityPicker = { showCityPickerSheet = true },
                            onLayoutSelected = viewModel::setFeedLayoutMode,
                            onReadFilterChange = viewModel::setReadFilter,
                            onTimeFilterChange = viewModel::setTimeFilter,
                            onSortOrderChange = viewModel::setSortOrder,
                            onImagesOnlyChange = viewModel::setImagesOnlyFilter,
                            onResetSmartFilters = viewModel::resetSmartFilters,
                            onCategorySelected = viewModel::selectCategory,
                            onClearSourceFilter = { viewModel.selectSourceFilter(null) },
                            onSearchQueryChange = viewModel::updateArticleSearchQuery,
                            onArticleClick = ::openArticleWithContainerTransform,
                            onBookmarkClick = viewModel::toggleBookmark,
                            onNavigateToSources = { navController.navigate(ROUTE_SOURCES) }
                        )
                    }

                    composable(ROUTE_SAVED) {
                        SavedScreen(
                            bookmarkedArticles = uiState.bookmarkedArticles,
                            noImageMode = uiState.noImageMode,
                            colorfulCards = uiState.colorfulCards,
                            chromeController = chromeController,
                            boundsRegistry = boundsRegistry,
                            onArticleClick = ::openArticleWithContainerTransform,
                            onToggleBookmark = viewModel::toggleBookmark,
                            onExploreFeed = { navigateTopLevel(ROUTE_TODAY) }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            chromeController = chromeController,
                            onOpenSources = { navController.navigate(ROUTE_SOURCES) },
                            onCheckAllHealth = viewModel::checkAllSourcesHealth,
                            onThemeModeSelected = viewModel::setThemeMode,
                            onPaletteSelected = viewModel::setColorPalette,
                            onLayoutSelected = viewModel::setFeedLayoutMode,
                            onColorfulCardsChange = viewModel::setColorfulCards,
                            onShowMarketTickerChange = viewModel::setShowMarketTicker,
                            onOpenWatchlistSheet = { showWatchlistSheet = true },
                            onNoImageModeChange = viewModel::setNoImageMode,
                            onHighRefreshRateChange = viewModel::setHighRefreshRate,
                            onAutoExtractChange = viewModel::setAutoExtractEnabled,
                            onRunBackgroundExtractNow = viewModel::triggerFullArticleBackgroundSync,
                            onFontScaleChange = viewModel::setReaderFontScale,
                            onUseSerifChange = viewModel::setReaderUseSerif,
                            onOpenCityPicker = { showCityPickerSheet = true },
                            onMarkAllRead = viewModel::markAllRead,
                            onClearCache = viewModel::clearCachedArticles
                        )
                    }

                    composable(ROUTE_SOURCES) {
                        SourcesScreen(
                            uiState = uiState,
                            chromeController = chromeController,
                            onBack = { navController.popBackStack() },
                            onHealthFilterChange = viewModel::setSourceHealthFilter,
                            onCheckAllHealth = viewModel::checkAllSourcesHealth,
                            onCheckSourceHealth = viewModel::checkSingleSourceHealth,
                            onDeleteSource = viewModel::deleteSource,
                            onOpenSourceArticles = { sourceId ->
                                viewModel.selectSourceFilter(sourceId)
                                navigateTopLevel(ROUTE_TODAY)
                            },
                            onOpenSearchSheet = { showSearchSheet = true },
                            onOpenCustomUrlSheet = { showCustomUrlSheet = true },
                            onSubscribeFeed = viewModel::subscribeToDiscoveredFeed,
                            onSubscribePack = viewModel::subscribeToPack
                        )
                    }
                }
            }

            // Sources sub-screen floating Add action + popover (since bottom dock hides on sub-screens)
            if (currentRoute == ROUTE_SOURCES && activeArticleTransform == null) {
                FloatingActionPopover(
                    expanded = sourcesActionPopoverExpanded && chromeController.isVisible,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = 84.dp)
                ) {
                    FloatingActionPopoverItem(
                        icon = Icons.Rounded.Search,
                        label = "Search RSS Feeds",
                        onClick = {
                            sourcesActionPopoverExpanded = false
                            showSearchSheet = true
                        }
                    )
                    FloatingActionPopoverItem(
                        icon = Icons.Rounded.Link,
                        label = "Add Custom RSS Link",
                        onClick = {
                            sourcesActionPopoverExpanded = false
                            showCustomUrlSheet = true
                        }
                    )
                    if (uiState.sources.isNotEmpty()) {
                        FloatingActionPopoverItem(
                            icon = Icons.Rounded.MonitorHeart,
                            label = "Check All Health",
                            onClick = {
                                sourcesActionPopoverExpanded = false
                                viewModel.checkAllSourcesHealth()
                            }
                        )
                    }
                }

                if (chromeController.isVisible || sourcesActionPopoverExpanded) {
                    Surface(
                        onClick = { sourcesActionPopoverExpanded = !sourcesActionPopoverExpanded },
                        shape = RoundedCornerShape(if (sourcesActionPopoverExpanded) 18.dp else 28.dp),
                        color = if (sourcesActionPopoverExpanded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        contentColor = if (sourcesActionPopoverExpanded) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 16.dp, bottom = 14.dp)
                            .size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (sourcesActionPopoverExpanded) Icons.Rounded.Close else Icons.Rounded.Add,
                                contentDescription = if (sourcesActionPopoverExpanded) "Close menu" else "Add RSS source",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Playful 3-Tab Material 3 Expressive Floating Pill Nav + Detached Colorful Action Circle
            if (isTopLevel) {
                val dockActionIcon = when (currentRoute) {
                    ROUTE_TODAY -> if (uiState.isArticleSearchActive) Icons.Rounded.Close else Icons.Rounded.Search
                    ROUTE_SAVED -> Icons.Rounded.Refresh
                    ROUTE_SETTINGS -> Icons.Rounded.RssFeed
                    else -> Icons.Rounded.Search
                }
                val dockActionLabel = when (currentRoute) {
                    ROUTE_TODAY -> if (uiState.isArticleSearchActive) "Close search" else "Search headlines"
                    ROUTE_SAVED -> "Refresh feeds"
                    ROUTE_SETTINGS -> "Open RSS Sources"
                    else -> "Action"
                }
                val dockActionGradient = when (currentRoute) {
                    ROUTE_TODAY -> androidx.compose.ui.graphics.Color(0xFF2563EB) to androidx.compose.ui.graphics.Color(0xFF8B5CF6)
                    ROUTE_SAVED -> androidx.compose.ui.graphics.Color(0xFFEC4899) to androidx.compose.ui.graphics.Color(0xFFF97316)
                    ROUTE_SETTINGS -> androidx.compose.ui.graphics.Color(0xFFF97316) to androidx.compose.ui.graphics.Color(0xFFEC4899)
                    else -> androidx.compose.ui.graphics.Color(0xFF2563EB) to androidx.compose.ui.graphics.Color(0xFF8B5CF6)
                }
                val dockActionActive = currentRoute == ROUTE_TODAY && uiState.isArticleSearchActive

                ExpressiveFloatingBottomDock(
                    visible = activeArticleTransform == null && chromeController.isVisible,
                    destinations = destinations,
                    selectedRoute = currentRoute,
                    onSelectDestination = { dest -> navigateTopLevel(dest.route) },
                    actionIcon = dockActionIcon,
                    actionContentDescription = dockActionLabel,
                    actionActive = dockActionActive,
                    actionGradient = dockActionGradient,
                    onActionClick = {
                        when (currentRoute) {
                            ROUTE_TODAY -> {
                                viewModel.toggleArticleSearch(!uiState.isArticleSearchActive)
                                chromeController.show()
                            }
                            ROUTE_SAVED -> viewModel.refreshAllFeeds()
                            ROUTE_SETTINGS -> navController.navigate(ROUTE_SOURCES)
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Fluid Card-to-Fullscreen Expand & Back-Shrink Article Reader Overlay (works across all 4 layouts!)
            activeArticleTransform?.let { transform ->
                val article by viewModel.observeArticle(transform.articleId)
                    .collectAsStateWithLifecycle(initialValue = null)

                ExpandableArticleContainerOverlay(
                    transform = transform,
                    boundsRegistry = boundsRegistry,
                    onProgressChanged = { readerExpandProgress = it },
                    onDismissFinished = {
                        activeArticleTransform = null
                        readerExpandProgress = 0f
                    }
                ) { onRequestClose ->
                    ArticleReaderScreen(
                        article = article,
                        isExtractingFullArticle = transform.articleId in uiState.extractingArticleIds,
                        noImageMode = uiState.noImageMode,
                        fontScale = uiState.readerFontScale,
                        useSerif = uiState.readerUseSerif,
                        onRequestExtractFull = viewModel::ensureFullArticleExtracted,
                        onBack = onRequestClose,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onFontScaleChange = viewModel::setReaderFontScale,
                        onUseSerifChange = viewModel::setReaderUseSerif
                    )
                }
            }

            // Snackbar positioned cleanly above the floating dock / reader pill
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (isTopLevel || activeArticleTransform != null) 88.dp else 24.dp, start = 16.dp, end = 16.dp)
            )
        }
    }

    if (showCityPickerSheet) {
        CityPickerBottomSheet(
            selectedCity = uiState.selectedCity,
            onSelectCity = viewModel::selectLocalCity,
            onDismiss = { showCityPickerSheet = false }
        )
    }

    if (showWatchlistSheet) {
        MarketWatchlistSheet(
            showMarketTicker = uiState.showMarketTicker,
            watchlist = uiState.marketWatchlist,
            searchQuery = uiState.marketSearchQuery,
            searchResults = uiState.marketSearchResults,
            isSearching = uiState.isSearchingMarkets,
            onToggleShowTicker = viewModel::setShowMarketTicker,
            onSearchQueryChange = viewModel::updateMarketSearchQuery,
            onAddItem = viewModel::addMarketWatchItem,
            onRemoveItem = viewModel::removeMarketWatchItem,
            onResetDefaults = viewModel::resetMarketWatchlist,
            onDismiss = { showWatchlistSheet = false }
        )
    }

    if (showSearchSheet) {
        SearchFeedsBottomSheet(
            uiState = uiState,
            onQueryChange = viewModel::updateDiscoveryQuery,
            onCategoryFilterChange = viewModel::setDiscoveryCategoryFilter,
            onSubscribe = viewModel::subscribeToDiscoveredFeed,
            onSubscribePack = viewModel::subscribeToPack,
            onSwitchToCustomUrl = {
                showSearchSheet = false
                showCustomUrlSheet = true
            },
            onDismiss = { showSearchSheet = false }
        )
    }

    if (showCustomUrlSheet) {
        CustomRssBottomSheet(
            uiState = uiState,
            onUrlChange = viewModel::updateCustomUrlInput,
            onTitleChange = viewModel::updateCustomTitleInput,
            onCategoryChange = viewModel::updateCustomCategoryInput,
            onRegionChange = viewModel::updateCustomRegionInput,
            onValidate = viewModel::validateCustomRssUrl,
            onConfirmAdd = {
                viewModel.confirmAddCustomRss {
                    showCustomUrlSheet = false
                }
            },
            onDismiss = {
                showCustomUrlSheet = false
                viewModel.resetCustomRssForm()
            }
        )
    }
}
