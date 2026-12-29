package com.pulsenews.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.ui.components.ActiveArticleTransform
import com.pulsenews.app.ui.components.AudioHubBottomSheet
import com.pulsenews.app.ui.components.AudioMiniPlayerBar
import com.pulsenews.app.ui.components.DailyDigestAndArchiveSheet
import com.pulsenews.app.ui.components.DynamicAmbientBackground
import com.pulsenews.app.ui.components.ExpandableArticleContainerOverlay
import com.pulsenews.app.ui.components.ExpressiveFloatingBottomDock
import com.pulsenews.app.ui.components.FloatingActionPopover
import com.pulsenews.app.ui.components.FloatingActionPopoverItem
import com.pulsenews.app.ui.components.FloatingNavDestination
import com.pulsenews.app.ui.components.MarketWatchlistSheet
import com.pulsenews.app.ui.components.TopicControlsSheet
import com.pulsenews.app.ui.components.rememberArticleBoundsRegistry
import com.pulsenews.app.ui.components.rememberScrollChromeController
import com.pulsenews.app.ui.screens.ArticleReaderScreen
import com.pulsenews.app.ui.screens.CityPickerBottomSheet
import com.pulsenews.app.ui.screens.CustomRssBottomSheet
import com.pulsenews.app.ui.screens.FlipReadScreen
import com.pulsenews.app.ui.screens.NewsFeedScreen
import com.pulsenews.app.ui.screens.SavedScreen
import com.pulsenews.app.ui.screens.SearchFeedsBottomSheet
import com.pulsenews.app.ui.screens.SettingsScreen
import com.pulsenews.app.ui.screens.SourcesScreen
import com.pulsenews.app.ui.util.rememberArticleAudioController
import com.pulsenews.app.ui.viewmodel.PulseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

private const val ROUTE_TODAY = "today"
private const val ROUTE_FLIP = "flip"
private const val ROUTE_SAVED = "saved"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_SOURCES = "sources"
private const val MAX_IMPORT_BYTES = 2 * 1024 * 1024

@Composable
fun PulseNewsApp(
    viewModel: PulseViewModel,
    externalLaunchRoute: String? = null,
    externalArticleId: Long? = null,
    onExternalLaunchConsumed: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val chromeController = rememberScrollChromeController()
    val boundsRegistry = rememberArticleBoundsRegistry()
    val audioController = rememberArticleAudioController()

    var activeArticleTransform by remember { mutableStateOf<ActiveArticleTransform?>(null) }
    var readerExpandProgress by remember { mutableFloatStateOf(0f) }

    var showSearchSheet by rememberSaveable { mutableStateOf(false) }
    var showCustomUrlSheet by rememberSaveable { mutableStateOf(false) }
    var showCityPickerSheet by rememberSaveable { mutableStateOf(false) }
    var showWatchlistSheet by rememberSaveable { mutableStateOf(false) }
    var showTopicControlsSheet by rememberSaveable { mutableStateOf(false) }
    var showDailyDigestSheet by rememberSaveable { mutableStateOf(false) }
    var showFlipStyleSheet by rememberSaveable { mutableStateOf(false) }
    var showVoiceStudioSheet by rememberSaveable { mutableStateOf(false) }
    var audioHubInitialTab by rememberSaveable { mutableStateOf(0) }
    var sourcesActionPopoverExpanded by rememberSaveable { mutableStateOf(false) }

    // Cross-Device Sync & OPML Storage Access Framework Launchers
    fun writeTextToUri(uri: Uri, content: String, successMsg: String) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(StandardCharsets.UTF_8))
                    } != null
                }.getOrDefault(false)
            }
            viewModel.notifyUser(if (ok) successMsg else "Could not save file")
        }
    }

    fun readBoundedTextFromUri(uri: Uri, onRead: (String) -> Unit) {
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val bytes = input.readNBytes(MAX_IMPORT_BYTES)
                        String(bytes, StandardCharsets.UTF_8)
                    }
                }.getOrNull()
            }
            if (!text.isNullOrBlank()) {
                onRead(text)
            } else {
                viewModel.notifyUser("Selected file was empty or unreadable")
            }
        }
    }

    val exportSyncLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.generateSyncSnapshotExport()
                writeTextToUri(uri, json, "Exported Folio Sync Snapshot (.json)")
            }
        }
    }

    val importSyncLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            readBoundedTextFromUri(uri) { json ->
                viewModel.importSyncSnapshotText(json)
            }
        }
    }

    val exportOpmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/xml")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val opml = viewModel.generateOpmlExport()
                writeTextToUri(uri, opml, "Exported OPML subscriptions (.opml)")
            }
        }
    }

    val importOpmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            readBoundedTextFromUri(uri) { xml ->
                viewModel.importOpmlText(xml)
            }
        }
    }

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
    val destinations = remember {
        listOf(
            FloatingNavDestination(
                route = ROUTE_TODAY,
                label = "Today",
                selectedIcon = Icons.Rounded.Newspaper,
                unselectedIcon = Icons.Outlined.Newspaper
            ),
            FloatingNavDestination(
                route = ROUTE_FLIP,
                label = "Flip",
                selectedIcon = Icons.Rounded.Flip,
                unselectedIcon = Icons.Outlined.Flip
            ),
            FloatingNavDestination(
                route = ROUTE_SAVED,
                label = "Saved",
                selectedIcon = Icons.Rounded.Bookmarks,
                unselectedIcon = Icons.Outlined.Bookmarks
            )
        )
    }

    val isTopLevel = currentRoute == ROUTE_TODAY ||
        currentRoute == ROUTE_FLIP ||
        currentRoute == ROUTE_SAVED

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

    // Predictive Back closes active headline search cleanly before navigating away
    BackHandler(
        enabled = currentRoute == ROUTE_TODAY &&
            uiState.isArticleSearchActive &&
            activeArticleTransform == null
    ) {
        viewModel.toggleArticleSearch(false)
    }

    // Deep-link handler for Home Screen Widget taps & Android Launcher App Shortcuts
    LaunchedEffect(externalLaunchRoute, externalArticleId) {
        if (externalLaunchRoute == null && externalArticleId == null) return@LaunchedEffect
        when (externalLaunchRoute) {
            ROUTE_FLIP -> navigateTopLevel(ROUTE_FLIP)
            ROUTE_SAVED -> navigateTopLevel(ROUTE_SAVED)
            ROUTE_SOURCES -> navController.navigate(ROUTE_SOURCES)
            "digest" -> {
                navigateTopLevel(ROUTE_TODAY)
                showDailyDigestSheet = true
            }
        }
        if (externalArticleId != null && externalArticleId > 0L) {
            viewModel.markArticleRead(externalArticleId)
            activeArticleTransform = ActiveArticleTransform(
                articleId = externalArticleId,
                fallbackRect = boundsRegistry.get(externalArticleId),
                sourceCornerDp = 26f
            )
        }
        onExternalLaunchConsumed()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Living 120Hz dynamic ambient aurora mesh + Matte Paper Grain texture
            DynamicAmbientBackground(
                enabled = uiState.dynamicBackground,
                matteGrainEnabled = uiState.matteGrainEnabled,
                currentRoute = currentRoute,
                selectedScope = uiState.selectedScope,
                themeMode = uiState.themeMode
            )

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
                    enterTransition = {
                        fadeIn(animationSpec = tween(250)) +
                            scaleIn(initialScale = 0.965f, animationSpec = tween(280))
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(180)) +
                            scaleOut(targetScale = 0.985f, animationSpec = tween(180))
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(240)) +
                            scaleIn(initialScale = 0.975f, animationSpec = tween(260))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(180)) +
                            scaleOut(targetScale = 0.965f, animationSpec = tween(180))
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(ROUTE_TODAY) {
                        NewsFeedScreen(
                            uiState = uiState,
                            chromeController = chromeController,
                            boundsRegistry = boundsRegistry,
                            audioController = audioController,
                            onRefresh = { viewModel.refreshAllFeeds() },
                            onRefreshMarkets = { viewModel.refreshMarketQuotes(silent = false) },
                            onOpenWatchlistSheet = { showWatchlistSheet = true },
                            onRemoveMarketItem = viewModel::removeMarketWatchItem,
                            onOpenDiscoverFeeds = { showSearchSheet = true },
                            onOpenTopicControls = { showTopicControlsSheet = true },
                            onOpenDailyDigest = { showDailyDigestSheet = true },
                            onCommitRecentSearch = viewModel::commitRecentSearch,
                            onClearRecentSearches = viewModel::clearRecentSearches,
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
                            onNavigateToSources = { navController.navigate(ROUTE_SOURCES) },
                            onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                            settingsBadgeCount = issueCount
                        )
                    }

                    composable(ROUTE_FLIP) {
                        FlipReadScreen(
                            uiState = uiState,
                            boundsRegistry = boundsRegistry,
                            audioController = audioController,
                            showStyleSheet = showFlipStyleSheet,
                            onOpenStyleSheet = { showFlipStyleSheet = true },
                            onDismissStyleSheet = { showFlipStyleSheet = false },
                            onFlipStyleSelected = viewModel::setFlipAnimationStyle,
                            onScopeSelected = viewModel::selectScope,
                            onOpenCityPicker = { showCityPickerSheet = true },
                            onRefresh = viewModel::refreshAllFeeds,
                            onArticleClick = ::openArticleWithContainerTransform,
                            onBookmarkClick = viewModel::toggleBookmark,
                            onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                            settingsBadgeCount = issueCount
                        )
                    }

                    composable(ROUTE_SAVED) {
                        SavedScreen(
                            bookmarkedArticles = uiState.bookmarkedArticles,
                            filteredArticles = uiState.filteredBookmarkedArticles,
                            availableReadingLists = uiState.availableReadingLists,
                            selectedReadingList = uiState.selectedReadingListFilter,
                            highlights = uiState.highlights,
                            readingStats = uiState.readingStats,
                            noImageMode = uiState.noImageMode,
                            dataSaverMode = uiState.dataSaverMode,
                            colorfulCards = uiState.colorfulCards,
                            chromeController = chromeController,
                            boundsRegistry = boundsRegistry,
                            onSelectReadingList = viewModel::selectReadingListFilter,
                            onSaveToReadingList = viewModel::saveArticleToReadingList,
                            onCreateReadingList = viewModel::createCustomReadingList,
                            onRemoveHighlight = viewModel::removeHighlight,
                            onExportSyncSnapshot = { exportSyncLauncher.launch("Folio-Sync.json") },
                            onArticleClick = ::openArticleWithContainerTransform,
                            onToggleBookmark = viewModel::toggleBookmark,
                            onExploreFeed = { navigateTopLevel(ROUTE_TODAY) },
                            onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                            settingsBadgeCount = issueCount
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            activeVoiceLabel = audioController.selectedVoiceLabel,
                            chromeController = chromeController,
                            onBack = { navController.popBackStack() },
                            onOpenSources = { navController.navigate(ROUTE_SOURCES) },
                            onCheckAllHealth = viewModel::checkAllSourcesHealth,
                            onThemeModeSelected = viewModel::setThemeMode,
                            onPaletteSelected = viewModel::setColorPalette,
                            onFontFamilySelected = viewModel::setAppFontFamily,
                            onLayoutSelected = viewModel::setFeedLayoutMode,
                            onFlipStyleSelected = viewModel::setFlipAnimationStyle,
                            onColorfulCardsChange = viewModel::setColorfulCards,
                            onDynamicBackgroundChange = viewModel::setDynamicBackground,
                            onMatteGrainChange = viewModel::setMatteGrainEnabled,
                            onOpenVoiceStudio = {
                                audioHubInitialTab = if (audioController.isActive) 0 else 2
                                showVoiceStudioSheet = true
                            },
                            onShowMarketTickerChange = viewModel::setShowMarketTicker,
                            onOpenWatchlistSheet = { showWatchlistSheet = true },
                            onOpenTopicControls = { showTopicControlsSheet = true },
                            onPersonalizedRankingChange = viewModel::setPersonalizedRanking,
                            onGroupClustersChange = viewModel::setGroupStoryClusters,
                            onNoImageModeChange = viewModel::setNoImageMode,
                            onDataSaverModeChange = viewModel::setDataSaverMode,
                            onWifiOnlyOfflineChange = viewModel::setWifiOnlyOfflineSync,
                            onDownloadCommutePack = viewModel::downloadOfflineCommutePack,
                            onHighRefreshRateChange = viewModel::setHighRefreshRate,
                            onAutoExtractChange = viewModel::setAutoExtractEnabled,
                            onFontScaleChange = viewModel::setReaderFontScale,
                            onOpenCityPicker = { showCityPickerSheet = true },
                            onExportSyncSnapshot = { exportSyncLauncher.launch("Folio-Sync.json") },
                            onImportSyncSnapshot = { importSyncLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            onExportOpml = { exportOpmlLauncher.launch("Folio-Feeds.opml") },
                            onImportOpml = { importOpmlLauncher.launch(arrayOf("text/xml", "application/xml", "text/x-opml", "*/*")) },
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

            if (isTopLevel) {
                val dockActionIcon = when (currentRoute) {
                    ROUTE_TODAY -> if (uiState.isArticleSearchActive) Icons.Rounded.Close else Icons.Rounded.Search
                    ROUTE_FLIP -> Icons.Rounded.AutoAwesomeMotion
                    ROUTE_SAVED -> Icons.Rounded.Refresh
                    ROUTE_SETTINGS -> Icons.Rounded.RssFeed
                    else -> Icons.Rounded.Search
                }
                val dockActionLabel = when (currentRoute) {
                    ROUTE_TODAY -> if (uiState.isArticleSearchActive) "Close search" else "Search headlines"
                    ROUTE_FLIP -> "Change flip animation style"
                    ROUTE_SAVED -> "Refresh feeds"
                    ROUTE_SETTINGS -> "Open RSS Sources"
                    else -> "Action"
                }
                val dockActionActive = (currentRoute == ROUTE_TODAY && uiState.isArticleSearchActive) ||
                    (currentRoute == ROUTE_FLIP && showFlipStyleSheet)

                ExpressiveFloatingBottomDock(
                    visible = activeArticleTransform == null && chromeController.isVisible,
                    destinations = destinations,
                    selectedRoute = currentRoute,
                    onSelectDestination = { dest -> navigateTopLevel(dest.route) },
                    actionIcon = dockActionIcon,
                    actionContentDescription = dockActionLabel,
                    actionActive = dockActionActive,
                    onActionClick = {
                        when (currentRoute) {
                            ROUTE_TODAY -> {
                                viewModel.toggleArticleSearch(!uiState.isArticleSearchActive)
                                chromeController.show()
                            }
                            ROUTE_FLIP -> showFlipStyleSheet = true
                            ROUTE_SAVED -> viewModel.refreshAllFeeds()
                            ROUTE_SETTINGS -> navController.navigate(ROUTE_SOURCES)
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Fluid Card-to-Fullscreen Expand & Back-Shrink Article Reader Overlay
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
                        dataSaverMode = uiState.dataSaverMode,
                        fontScale = uiState.readerFontScale,
                        appFontFamily = uiState.appFontFamily,
                        availableReadingLists = uiState.availableReadingLists,
                        audioController = audioController,
                        onRequestExtractFull = viewModel::ensureFullArticleExtracted,
                        onBack = onRequestClose,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onSaveToReadingList = viewModel::saveArticleToReadingList,
                        onSaveHighlight = viewModel::saveHighlight,
                        onLookupWord = viewModel::lookupDictionaryWord,
                        onLookupWebTerm = viewModel::lookupWebTerm,
                        onFontScaleChange = viewModel::setReaderFontScale,
                        onAppFontFamilyChange = viewModel::setAppFontFamily,
                        onNotifyUser = viewModel::notifyUser
                    )
                }
            }

            // Single Unified Global Floating Audio Mini-Pill (consistent across Today, Flip, Saved, Settings, Sources & Reader)
            val audioMiniBottomPadding by animateDpAsState(
                targetValue = when {
                    activeArticleTransform != null -> 78.dp
                    isTopLevel && chromeController.isVisible -> 86.dp
                    currentRoute == ROUTE_SOURCES -> 82.dp
                    else -> 16.dp
                },
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                label = "globalAudioMiniBottom"
            )
            AnimatedVisibility(
                visible = audioController.isActive && !showVoiceStudioSheet,
                enter = slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = audioMiniBottomPadding)
            ) {
                AudioMiniPlayerBar(
                    audioController = audioController,
                    onOpenHub = {
                        audioHubInitialTab = 0
                        showVoiceStudioSheet = true
                    }
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        bottom = when {
                            audioController.isActive && !showVoiceStudioSheet -> audioMiniBottomPadding + 68.dp
                            isTopLevel || activeArticleTransform != null -> 88.dp
                            else -> 24.dp
                        },
                        start = 16.dp,
                        end = 16.dp
                    )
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

    if (showTopicControlsSheet) {
        TopicControlsSheet(
            personalizedRanking = uiState.personalizedRanking,
            groupStoryClusters = uiState.groupStoryClusters,
            followedTopics = uiState.followedTopics,
            mutedKeywords = uiState.mutedKeywords,
            mutedHiddenCount = uiState.mutedHiddenCount,
            onPersonalizedRankingChange = viewModel::setPersonalizedRanking,
            onGroupClustersChange = viewModel::setGroupStoryClusters,
            onToggleFollowTopic = viewModel::toggleFollowTopic,
            onAddMutedKeyword = viewModel::addMutedKeyword,
            onRemoveMutedKeyword = viewModel::removeMutedKeyword,
            onDismiss = { showTopicControlsSheet = false }
        )
    }

    if (showDailyDigestSheet) {
        DailyDigestAndArchiveSheet(
            quickDigest = uiState.quickDigest,
            dailyArchives = uiState.dailyArchives,
            audioController = audioController,
            onOpenArticle = { art -> openArticleWithContainerTransform(art, 26f) },
            onDismiss = { showDailyDigestSheet = false }
        )
    }

    if (showVoiceStudioSheet) {
        AudioHubBottomSheet(
            audioController = audioController,
            initialTab = audioHubInitialTab,
            onOpenPlayingArticle = { articleId ->
                viewModel.markArticleRead(articleId)
                activeArticleTransform = ActiveArticleTransform(
                    articleId = articleId,
                    fallbackRect = boundsRegistry.get(articleId),
                    sourceCornerDp = 26f
                )
            },
            onPlayDailyBriefing = if (uiState.quickDigest.isNotEmpty()) {
                {
                    val digest = uiState.quickDigest
                    val script = buildList {
                        add("Here is your Folio daily briefing with ${digest.size} top stories.")
                        digest.forEachIndexed { idx, item ->
                            add("Story ${idx + 1}, from ${item.article.sourceTitle}. ${item.article.title}. ${item.conciseSummary}")
                        }
                        add("That wraps up your daily briefing.")
                    }
                    audioController.startNarration(
                        title = "Daily Audio Briefing",
                        paragraphs = script,
                        subtitle = "Daily Briefing · ${digest.size} stories"
                    )
                }
            } else null,
            onDismiss = { showVoiceStudioSheet = false }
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
