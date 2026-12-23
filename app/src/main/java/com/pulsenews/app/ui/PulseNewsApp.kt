package com.pulsenews.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pulsenews.app.ui.components.ExpressiveFloatingBottomDock
import com.pulsenews.app.ui.components.FloatingActionPopover
import com.pulsenews.app.ui.components.FloatingActionPopoverItem
import com.pulsenews.app.ui.components.FloatingNavDestination
import com.pulsenews.app.ui.components.rememberScrollChromeController
import com.pulsenews.app.ui.screens.ArticleReaderScreen
import com.pulsenews.app.ui.screens.CityPickerBottomSheet
import com.pulsenews.app.ui.screens.CustomRssBottomSheet
import com.pulsenews.app.ui.screens.NewsFeedScreen
import com.pulsenews.app.ui.screens.SavedScreen
import com.pulsenews.app.ui.screens.SearchFeedsBottomSheet
import com.pulsenews.app.ui.screens.SourcesScreen
import com.pulsenews.app.ui.screens.ThemeStudioBottomSheet
import com.pulsenews.app.ui.viewmodel.PulseViewModel

private const val ROUTE_TODAY = "today"
private const val ROUTE_SAVED = "saved"
private const val ROUTE_SOURCES = "sources"
private const val ROUTE_READER = "reader/{articleId}"

@Composable
fun PulseNewsApp(viewModel: PulseViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val chromeController = rememberScrollChromeController()

    var showSearchSheet by rememberSaveable { mutableStateOf(false) }
    var showCustomUrlSheet by rememberSaveable { mutableStateOf(false) }
    var showThemeStudioSheet by rememberSaveable { mutableStateOf(false) }
    var showCityPickerSheet by rememberSaveable { mutableStateOf(false) }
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
                route = ROUTE_SOURCES,
                label = "Sources",
                selectedIcon = Icons.Rounded.RssFeed,
                unselectedIcon = Icons.Outlined.RssFeed,
                badgeCount = issueCount
            )
        )
    }

    val isTopLevel = currentRoute == ROUTE_TODAY || currentRoute == ROUTE_SAVED || currentRoute == ROUTE_SOURCES

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = ROUTE_TODAY,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(ROUTE_TODAY) {
                NewsFeedScreen(
                    uiState = uiState,
                    chromeController = chromeController,
                    onRefresh = { viewModel.refreshAllFeeds() },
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
                    onMarkAllRead = viewModel::markAllRead,
                    onOpenThemeStudio = { showThemeStudioSheet = true },
                    onArticleClick = { article ->
                        viewModel.markArticleRead(article.id)
                        navController.navigate("reader/${article.id}")
                    },
                    onBookmarkClick = viewModel::toggleBookmark,
                    onNavigateToSources = { navigateTopLevel(ROUTE_SOURCES) }
                )
            }

            composable(ROUTE_SAVED) {
                SavedScreen(
                    bookmarkedArticles = uiState.bookmarkedArticles,
                    chromeController = chromeController,
                    onOpenThemeStudio = { showThemeStudioSheet = true },
                    onArticleClick = { article ->
                        viewModel.markArticleRead(article.id)
                        navController.navigate("reader/${article.id}")
                    },
                    onToggleBookmark = viewModel::toggleBookmark,
                    onExploreFeed = { navigateTopLevel(ROUTE_TODAY) }
                )
            }

            composable(ROUTE_SOURCES) {
                SourcesScreen(
                    uiState = uiState,
                    chromeController = chromeController,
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
                    onOpenThemeStudio = { showThemeStudioSheet = true }
                )
            }

            composable(
                route = ROUTE_READER,
                arguments = listOf(navArgument("articleId") { type = NavType.LongType })
            ) { entry ->
                val articleId = entry.arguments?.getLong("articleId") ?: 0L
                val article by viewModel.observeArticle(articleId)
                    .collectAsStateWithLifecycle(initialValue = null)

                ArticleReaderScreen(
                    article = article,
                    isExtractingFullArticle = articleId in uiState.extractingArticleIds,
                    fontScale = uiState.readerFontScale,
                    useSerif = uiState.readerUseSerif,
                    onRequestExtractFull = viewModel::ensureFullArticleExtracted,
                    onBack = { navController.popBackStack() },
                    onToggleBookmark = viewModel::toggleBookmark,
                    onFontScaleChange = viewModel::setReaderFontScale,
                    onUseSerifChange = viewModel::setReaderUseSerif
                )
            }
        }

        // Sources quick-action popover anchored right above the detached right dock button
        if (currentRoute == ROUTE_SOURCES) {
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
        }

        // Signature Material 3 Expressive Floating Pill Nav + Detached Circular Action Button
        if (isTopLevel) {
            val dockActionIcon = when (currentRoute) {
                ROUTE_TODAY -> if (uiState.isArticleSearchActive) Icons.Rounded.Close else Icons.Rounded.Search
                ROUTE_SAVED -> Icons.Rounded.Palette
                ROUTE_SOURCES -> if (sourcesActionPopoverExpanded) Icons.Rounded.Close else Icons.Rounded.Add
                else -> Icons.Rounded.Search
            }
            val dockActionLabel = when (currentRoute) {
                ROUTE_TODAY -> if (uiState.isArticleSearchActive) "Close search" else "Search headlines"
                ROUTE_SAVED -> "Open Theme Studio"
                ROUTE_SOURCES -> if (sourcesActionPopoverExpanded) "Close menu" else "Add RSS source"
                else -> "Action"
            }
            val dockActionActive = (currentRoute == ROUTE_TODAY && uiState.isArticleSearchActive) ||
                (currentRoute == ROUTE_SOURCES && sourcesActionPopoverExpanded)

            ExpressiveFloatingBottomDock(
                visible = chromeController.isVisible || sourcesActionPopoverExpanded,
                destinations = destinations,
                selectedRoute = currentRoute,
                onSelectDestination = { dest ->
                    sourcesActionPopoverExpanded = false
                    navigateTopLevel(dest.route)
                },
                actionIcon = dockActionIcon,
                actionContentDescription = dockActionLabel,
                actionActive = dockActionActive,
                onActionClick = {
                    when (currentRoute) {
                        ROUTE_TODAY -> {
                            viewModel.toggleArticleSearch(!uiState.isArticleSearchActive)
                            chromeController.show()
                        }
                        ROUTE_SAVED -> showThemeStudioSheet = true
                        ROUTE_SOURCES -> sourcesActionPopoverExpanded = !sourcesActionPopoverExpanded
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Snackbar positioned cleanly above the floating dock
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (isTopLevel) 84.dp else 92.dp, start = 16.dp, end = 16.dp)
        )
    }

    if (showThemeStudioSheet) {
        ThemeStudioBottomSheet(
            currentThemeMode = uiState.themeMode,
            currentPalette = uiState.colorPalette,
            currentLayoutMode = uiState.feedLayoutMode,
            onThemeModeSelected = viewModel::setThemeMode,
            onPaletteSelected = viewModel::setColorPalette,
            onLayoutSelected = viewModel::setFeedLayoutMode,
            onDismiss = { showThemeStudioSheet = false }
        )
    }

    if (showCityPickerSheet) {
        CityPickerBottomSheet(
            selectedCity = uiState.selectedCity,
            onSelectCity = viewModel::selectLocalCity,
            onDismiss = { showCityPickerSheet = false }
        )
    }

    if (showSearchSheet) {
        SearchFeedsBottomSheet(
            uiState = uiState,
            onQueryChange = viewModel::updateDiscoveryQuery,
            onCategoryFilterChange = viewModel::setDiscoveryCategoryFilter,
            onSubscribe = viewModel::subscribeToDiscoveredFeed,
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
