package com.pulsenews.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pulsenews.app.ui.screens.ArticleReaderScreen
import com.pulsenews.app.ui.screens.CityPickerBottomSheet
import com.pulsenews.app.ui.screens.CustomRssBottomSheet
import com.pulsenews.app.ui.screens.NewsFeedScreen
import com.pulsenews.app.ui.screens.SavedScreen
import com.pulsenews.app.ui.screens.SearchFeedsBottomSheet
import com.pulsenews.app.ui.screens.SourcesScreen
import com.pulsenews.app.ui.screens.ThemeStudioBottomSheet
import com.pulsenews.app.ui.viewmodel.PulseViewModel

private enum class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", "Today", Icons.Rounded.Newspaper, Icons.Outlined.Newspaper),
    SAVED("saved", "Saved", Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks),
    SOURCES("sources", "Sources", Icons.Rounded.RssFeed, Icons.Outlined.RssFeed)
}

private const val ROUTE_READER = "reader/{articleId}"

@Composable
fun PulseNewsApp(viewModel: PulseViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }

    var showSearchSheet by rememberSaveable { mutableStateOf(false) }
    var showCustomUrlSheet by rememberSaveable { mutableStateOf(false) }
    var showThemeStudioSheet by rememberSaveable { mutableStateOf(false) }
    var showCityPickerSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbar()
        }
    }

    val isTopLevel = TopDestination.entries.any { it.route == currentRoute }

    fun navigateTopLevel(dest: TopDestination) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (isTopLevel) {
                NavigationBar {
                    TopDestination.entries.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val issueCount = uiState.errorCount + uiState.degradedCount
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest) },
                            icon = {
                                if (dest == TopDestination.SOURCES && issueCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge { Text(issueCount.toString()) }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                }
                            },
                            label = { Text(dest.label) }
                        )
                    }
                }
            }
        }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = outerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = TopDestination.TODAY.route
            ) {
                composable(TopDestination.TODAY.route) {
                    NewsFeedScreen(
                        uiState = uiState,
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
                        onToggleSearch = viewModel::toggleArticleSearch,
                        onSearchQueryChange = viewModel::updateArticleSearchQuery,
                        onMarkAllRead = viewModel::markAllRead,
                        onOpenThemeStudio = { showThemeStudioSheet = true },
                        onArticleClick = { article ->
                            viewModel.markArticleRead(article.id)
                            navController.navigate("reader/${article.id}")
                        },
                        onBookmarkClick = viewModel::toggleBookmark,
                        onNavigateToSources = { navigateTopLevel(TopDestination.SOURCES) }
                    )
                }

                composable(TopDestination.SAVED.route) {
                    SavedScreen(
                        bookmarkedArticles = uiState.bookmarkedArticles,
                        onArticleClick = { article ->
                            viewModel.markArticleRead(article.id)
                            navController.navigate("reader/${article.id}")
                        },
                        onToggleBookmark = viewModel::toggleBookmark,
                        onExploreFeed = { navigateTopLevel(TopDestination.TODAY) }
                    )
                }

                composable(TopDestination.SOURCES.route) {
                    SourcesScreen(
                        uiState = uiState,
                        onHealthFilterChange = viewModel::setSourceHealthFilter,
                        onCheckAllHealth = viewModel::checkAllSourcesHealth,
                        onCheckSourceHealth = viewModel::checkSingleSourceHealth,
                        onDeleteSource = viewModel::deleteSource,
                        onOpenSourceArticles = { sourceId ->
                            viewModel.selectSourceFilter(sourceId)
                            navigateTopLevel(TopDestination.TODAY)
                        },
                        onOpenSearchSheet = { showSearchSheet = true },
                        onOpenCustomUrlSheet = { showCustomUrlSheet = true }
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
        }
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
