package com.pulsenews.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.domain.model.FeedLayoutMode
import com.pulsenews.app.ui.components.ArticleBigCard
import com.pulsenews.app.ui.components.ArticleBoundsRegistry
import com.pulsenews.app.ui.components.ArticleGridCard
import com.pulsenews.app.ui.components.ArticlePinterestCard
import com.pulsenews.app.ui.components.ArticleSmallListCard
import com.pulsenews.app.ui.components.ExpressiveEmptyState
import com.pulsenews.app.ui.components.ExpressiveFloatingHeader
import com.pulsenews.app.ui.components.HeaderPillIconButton
import com.pulsenews.app.ui.components.ScrollChromeController
import com.pulsenews.app.ui.components.trackArticleBounds
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.ui.text.input.ImeAction
import com.pulsenews.app.domain.engine.StoryCluster
import com.pulsenews.app.domain.model.MarketQuote
import com.pulsenews.app.domain.model.MarketWatchItem
import com.pulsenews.app.ui.components.AudioMiniPlayerBar
import com.pulsenews.app.ui.components.CompareCoverageSheet
import com.pulsenews.app.ui.components.MarketQuoteDetailSheet
import com.pulsenews.app.ui.components.MarketTickerStrip
import com.pulsenews.app.ui.theme.PlayfulPalette
import com.pulsenews.app.ui.util.ArticleAudioController
import com.pulsenews.app.ui.util.Formatters
import com.pulsenews.app.ui.viewmodel.ArticleReadFilter
import com.pulsenews.app.ui.viewmodel.ArticleSortOrder
import com.pulsenews.app.ui.viewmodel.ArticleTimeFilter
import com.pulsenews.app.ui.viewmodel.NewsScope
import com.pulsenews.app.ui.viewmodel.PulseUiState

@Composable
fun NewsFeedScreen(
    uiState: PulseUiState,
    chromeController: ScrollChromeController,
    boundsRegistry: ArticleBoundsRegistry,
    audioController: ArticleAudioController,
    onRefresh: () -> Unit,
    onRefreshMarkets: () -> Unit,
    onOpenWatchlistSheet: () -> Unit,
    onRemoveMarketItem: (String) -> Unit,
    onOpenDiscoverFeeds: () -> Unit,
    onOpenTopicControls: () -> Unit,
    onOpenDailyDigest: () -> Unit,
    onCommitRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onScopeSelected: (NewsScope) -> Unit,
    onOpenCityPicker: () -> Unit,
    onLayoutSelected: (FeedLayoutMode) -> Unit,
    onReadFilterChange: (ArticleReadFilter) -> Unit,
    onTimeFilterChange: (ArticleTimeFilter) -> Unit,
    onSortOrderChange: (ArticleSortOrder) -> Unit,
    onImagesOnlyChange: (Boolean) -> Unit,
    onResetSmartFilters: () -> Unit,
    onCategorySelected: (String) -> Unit,
    onClearSourceFilter: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onArticleClick: (article: ArticleEntity, cornerDp: Float) -> Unit,
    onBookmarkClick: (Long) -> Unit,
    onNavigateToSources: () -> Unit,
    onOpenSettings: () -> Unit,
    settingsBadgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val pullRefreshState = rememberPullToRefreshState()
    val coroutineScope = rememberCoroutineScope()
    val bigListState = rememberLazyListState()
    val smallListState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val staggeredState = rememberLazyStaggeredGridState()

    val showScrollToTop by remember(uiState.feedLayoutMode) {
        derivedStateOf {
            when (uiState.feedLayoutMode) {
                FeedLayoutMode.BIG_LIST -> bigListState.firstVisibleItemIndex >= 3
                FeedLayoutMode.SMALL_LIST -> smallListState.firstVisibleItemIndex >= 5
                FeedLayoutMode.GRID -> gridState.firstVisibleItemIndex >= 4
                FeedLayoutMode.STAGGERED_GRID -> staggeredState.firstVisibleItemIndex >= 4
            }
        }
    }

    val todayLabel = remember { Formatters.todayHeaderDate() }
    val greeting = remember { PlayfulPalette.timeOfDayGreeting() }
    val clusters = uiState.storyClusters
    val activeSource = uiState.selectedSourceId?.let { id ->
        uiState.sources.firstOrNull { it.id == id }
    }
    var showFeedControlsSheet by remember { mutableStateOf(false) }
    var selectedMarketItem by remember { mutableStateOf<MarketWatchItem?>(null) }
    var selectedClusterForCompare by remember { mutableStateOf<StoryCluster?>(null) }

    val activeControlsBadge = uiState.activeSmartFilterCount +
        (if (uiState.selectedCategory != "All") 1 else 0)

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val feedTopPadding = statusBarTop + 86.dp
    val feedBottomPadding = navBarBottom + if (audioController.isActive) 172.dp else 96.dp

    val headerTitle = when {
        activeSource != null -> activeSource.title
        uiState.selectedScope == NewsScope.LOCAL -> uiState.selectedCity
        uiState.selectedScope == NewsScope.INDIA -> "India"
        uiState.selectedScope == NewsScope.INTERNATIONAL -> "International"
        else -> "Today"
    }

    val headerSubtitle = when {
        activeSource != null -> "${clusters.size} stories"
        uiState.selectedScope == NewsScope.LOCAL -> "Local · tap icon to change city"
        uiState.selectedScope == NewsScope.INDIA -> "$greeting · India"
        uiState.selectedScope == NewsScope.INTERNATIONAL -> "$greeting · World"
        else -> "$greeting · $todayLabel"
    }

    val headerIcon = when {
        uiState.selectedScope == NewsScope.LOCAL -> Icons.Rounded.LocationOn
        uiState.selectedScope == NewsScope.INTERNATIONAL -> Icons.Rounded.Public
        else -> Icons.Rounded.Newspaper
    }

    val headerShape = when (uiState.selectedScope) {
        NewsScope.LOCAL -> MaterialShapes.Clover4Leaf.toShape()
        NewsScope.INDIA -> MaterialShapes.Sunny.toShape()
        NewsScope.INTERNATIONAL -> MaterialShapes.Cookie9Sided.toShape()
        NewsScope.ALL -> MaterialShapes.SoftBurst.toShape()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .nestedScroll(chromeController.nestedScrollConnection)
    ) {
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            state = pullRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullRefreshState,
                    isRefreshing = uiState.isRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = feedTopPadding - 12.dp)
                )
            },
            modifier = Modifier.fillMaxSize()
        ) {
            if (uiState.isInitialLoading && uiState.articles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ContainedLoadingIndicator()
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Curating India, World & ${uiState.selectedCity} news…",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val headerContent: @Composable () -> Unit = {
                    FeedHeaderControls(
                        uiState = uiState,
                        activeSourceTitle = activeSource?.title,
                        onSearchQueryChange = onSearchQueryChange,
                        onCommitRecentSearch = onCommitRecentSearch,
                        onClearRecentSearches = onClearRecentSearches,
                        onMarketQuoteClick = { item, _ -> selectedMarketItem = item },
                        onRefreshMarkets = onRefreshMarkets,
                        onOpenWatchlistSheet = onOpenWatchlistSheet,
                        onScopeSelected = onScopeSelected,
                        onOpenCityPicker = onOpenCityPicker,
                        onClearCategory = { onCategorySelected("All") },
                        onResetSmartFilters = onResetSmartFilters,
                        onClearSourceFilter = onClearSourceFilter
                    )
                }

                val emptyContent: @Composable () -> Unit = {
                    if (uiState.sources.isEmpty()) {
                        ExpressiveEmptyState(
                            icon = Icons.Rounded.Newspaper,
                            title = "No RSS sources yet",
                            subtitle = "Add publications by searching or pasting a custom RSS link in Settings → RSS Sources.",
                            actionLabel = "Manage Sources",
                            onAction = onNavigateToSources
                        )
                    } else if (uiState.selectedScope == NewsScope.LOCAL && !uiState.isSwitchingCity) {
                        ExpressiveEmptyState(
                            icon = Icons.Rounded.LocationOn,
                            title = "No cached news for ${uiState.selectedCity}",
                            subtitle = "Tap refresh or choose another city, state, or region to load live local headlines.",
                            actionLabel = "Choose Edition",
                            onAction = onOpenCityPicker
                        )
                    } else {
                        ExpressiveEmptyState(
                            icon = Icons.Rounded.Newspaper,
                            title = "All caught up",
                            subtitle = "No headlines match your active filters. Reset filters or pull down to refresh.",
                            actionLabel = if (uiState.activeSmartFilterCount > 0) "Reset Filters" else "Refresh Feeds",
                            onAction = if (uiState.activeSmartFilterCount > 0) onResetSmartFilters else onRefresh
                        )
                    }
                }

                AnimatedContent(
                    targetState = uiState.feedLayoutMode,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(
                            initialScale = 0.97f,
                            animationSpec = tween(240)
                        )) togetherWith fadeOut(tween(150))
                    },
                    label = "layoutModeTransition"
                ) { layoutMode ->
                    when (layoutMode) {
                        FeedLayoutMode.BIG_LIST -> {
                            LazyColumn(
                                state = bigListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = feedTopPadding,
                                    bottom = feedBottomPadding
                                ),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item(key = "header", contentType = "header") { headerContent() }
                                if (clusters.isEmpty()) {
                                    item(key = "empty", contentType = "empty") { emptyContent() }
                                } else {
                                    val firstCluster = clusters.first()
                                    val first = firstCluster.lead
                                    item(key = "featured_${first.id}", contentType = "featured_article") {
                                        ArticleBigCard(
                                            article = first,
                                            isFeatured = true,
                                            noImageMode = uiState.noImageMode,
                                            dataSaverMode = uiState.dataSaverMode,
                                            colorfulCards = uiState.colorfulCards,
                                            clusterOutletCount = firstCluster.outletCount,
                                            clusterOutletNames = firstCluster.outletNames,
                                            onCompareCoverage = if (firstCluster.outletCount >= 2) {
                                                { selectedClusterForCompare = firstCluster }
                                            } else null,
                                            onClick = { onArticleClick(first, 34f) },
                                            onBookmarkClick = { onBookmarkClick(first.id) },
                                            modifier = Modifier
                                                .animateItem(
                                                    fadeInSpec = tween(240),
                                                    placementSpec = spring(
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    ),
                                                    fadeOutSpec = tween(160)
                                                )
                                                .trackArticleBounds(boundsRegistry, first.id)
                                        )
                                    }
                                    items(
                                        items = clusters.drop(1),
                                        key = { it.lead.id },
                                        contentType = { "big_article" }
                                    ) { cluster ->
                                        val article = cluster.lead
                                        ArticleBigCard(
                                            article = article,
                                            isFeatured = false,
                                            noImageMode = uiState.noImageMode,
                                            dataSaverMode = uiState.dataSaverMode,
                                            colorfulCards = uiState.colorfulCards,
                                            clusterOutletCount = cluster.outletCount,
                                            clusterOutletNames = cluster.outletNames,
                                            onCompareCoverage = if (cluster.outletCount >= 2) {
                                                { selectedClusterForCompare = cluster }
                                            } else null,
                                            onClick = { onArticleClick(article, 26f) },
                                            onBookmarkClick = { onBookmarkClick(article.id) },
                                            modifier = Modifier
                                                .animateItem(
                                                    fadeInSpec = tween(240),
                                                    placementSpec = spring(
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    ),
                                                    fadeOutSpec = tween(160)
                                                )
                                                .trackArticleBounds(boundsRegistry, article.id)
                                        )
                                    }
                                }
                            }
                        }

                        FeedLayoutMode.SMALL_LIST -> {
                            LazyColumn(
                                state = smallListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = feedTopPadding,
                                    bottom = feedBottomPadding
                                ),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                item(key = "header", contentType = "header") { headerContent() }
                                if (clusters.isEmpty()) {
                                    item(key = "empty", contentType = "empty") { emptyContent() }
                                } else {
                                    items(
                                        items = clusters,
                                        key = { it.lead.id },
                                        contentType = { "small_article" }
                                    ) { cluster ->
                                        val article = cluster.lead
                                        ArticleSmallListCard(
                                            article = article,
                                            noImageMode = uiState.noImageMode,
                                            dataSaverMode = uiState.dataSaverMode,
                                            colorfulCards = uiState.colorfulCards,
                                            clusterOutletCount = cluster.outletCount,
                                            onCompareCoverage = if (cluster.outletCount >= 2) {
                                                { selectedClusterForCompare = cluster }
                                            } else null,
                                            onClick = { onArticleClick(article, 20f) },
                                            onBookmarkClick = { onBookmarkClick(article.id) },
                                            modifier = Modifier
                                                .animateItem(
                                                    fadeInSpec = tween(220),
                                                    placementSpec = spring(
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    ),
                                                    fadeOutSpec = tween(150)
                                                )
                                                .trackArticleBounds(boundsRegistry, article.id)
                                        )
                                    }
                                }
                            }
                        }

                        FeedLayoutMode.GRID -> {
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = feedTopPadding,
                                    bottom = feedBottomPadding
                                ),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item(key = "header", span = { GridItemSpan(2) }, contentType = "header") { headerContent() }
                                if (clusters.isEmpty()) {
                                    item(key = "empty", span = { GridItemSpan(2) }, contentType = "empty") { emptyContent() }
                                } else {
                                    items(
                                        items = clusters,
                                        key = { it.lead.id },
                                        contentType = { "grid_article" }
                                    ) { cluster ->
                                        val article = cluster.lead
                                        ArticleGridCard(
                                            article = article,
                                            noImageMode = uiState.noImageMode,
                                            dataSaverMode = uiState.dataSaverMode,
                                            colorfulCards = uiState.colorfulCards,
                                            clusterOutletCount = cluster.outletCount,
                                            onCompareCoverage = if (cluster.outletCount >= 2) {
                                                { selectedClusterForCompare = cluster }
                                            } else null,
                                            onClick = { onArticleClick(article, 26f) },
                                            onBookmarkClick = { onBookmarkClick(article.id) },
                                            modifier = Modifier
                                                .animateItem(
                                                    fadeInSpec = tween(220),
                                                    placementSpec = spring(
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    ),
                                                    fadeOutSpec = tween(150)
                                                )
                                                .trackArticleBounds(boundsRegistry, article.id)
                                        )
                                    }
                                }
                            }
                        }

                        FeedLayoutMode.STAGGERED_GRID -> {
                            LazyVerticalStaggeredGrid(
                                state = staggeredState,
                                columns = StaggeredGridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = feedTopPadding,
                                    bottom = feedBottomPadding
                                ),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalItemSpacing = 10.dp
                            ) {
                                item(key = "header", span = StaggeredGridItemSpan.FullLine, contentType = "header") { headerContent() }
                                if (clusters.isEmpty()) {
                                    item(key = "empty", span = StaggeredGridItemSpan.FullLine, contentType = "empty") { emptyContent() }
                                } else {
                                    items(
                                        items = clusters,
                                        key = { it.lead.id },
                                        contentType = { "pinterest_article" }
                                    ) { cluster ->
                                        val article = cluster.lead
                                        ArticlePinterestCard(
                                            article = article,
                                            noImageMode = uiState.noImageMode,
                                            dataSaverMode = uiState.dataSaverMode,
                                            colorfulCards = uiState.colorfulCards,
                                            clusterOutletCount = cluster.outletCount,
                                            onCompareCoverage = if (cluster.outletCount >= 2) {
                                                { selectedClusterForCompare = cluster }
                                            } else null,
                                            onClick = { onArticleClick(article, 26f) },
                                            onBookmarkClick = { onBookmarkClick(article.id) },
                                            modifier = Modifier
                                                .animateItem(
                                                    fadeInSpec = tween(220),
                                                    placementSpec = spring(
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    ),
                                                    fadeOutSpec = tween(150)
                                                )
                                                .trackArticleBounds(boundsRegistry, article.id)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1-Tap Scroll-to-Top Expressive Floating Pill when scrolled down the feed
        AnimatedVisibility(
            visible = showScrollToTop,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f, animationSpec = tween(200)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.85f, animationSpec = tween(140)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 16.dp,
                    bottom = navBarBottom + if (audioController.isActive) 156.dp else 90.dp
                )
        ) {
            Surface(
                onClick = {
                    chromeController.show()
                    coroutineScope.launch {
                        when (uiState.feedLayoutMode) {
                            FeedLayoutMode.BIG_LIST -> bigListState.animateScrollToItem(0)
                            FeedLayoutMode.SMALL_LIST -> smallListState.animateScrollToItem(0)
                            FeedLayoutMode.GRID -> gridState.animateScrollToItem(0)
                            FeedLayoutMode.STAGGERED_GRID -> staggeredState.animateScrollToItem(0)
                        }
                    }
                },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Scroll to top",
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Top",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Floating Audio Mini-Player above bottom dock when narrating a Daily Briefing
        AnimatedVisibility(
            visible = audioController.isActive,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = navBarBottom + 86.dp)
        ) {
            AudioMiniPlayerBar(audioController = audioController)
        }

        // Clean, theme-unified Floating Header with Feed Controls, Refresh & Settings buttons
        ExpressiveFloatingHeader(
            visible = chromeController.isVisible || uiState.isArticleSearchActive,
            title = headerTitle,
            subtitle = headerSubtitle,
            leadingIcon = headerIcon,
            leadingShape = headerShape,
            onLeadingClick = if (uiState.selectedScope == NewsScope.LOCAL) onOpenCityPicker else null,
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            HeaderPillIconButton(
                icon = Icons.Rounded.Tune,
                contentDescription = "Feed controls, layout & filters",
                highlighted = activeControlsBadge > 0,
                badgeCount = activeControlsBadge,
                onClick = { showFeedControlsSheet = true }
            )
            HeaderPillIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Refresh feeds",
                isSpinning = uiState.isRefreshing,
                onClick = onRefresh
            )
            HeaderPillIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Settings",
                badgeCount = settingsBadgeCount,
                onClick = onOpenSettings
            )
        }
    }

    if (showFeedControlsSheet) {
        FeedControlsBottomSheet(
            uiState = uiState,
            onLayoutSelected = onLayoutSelected,
            onCategorySelected = onCategorySelected,
            onReadFilterChange = onReadFilterChange,
            onTimeFilterChange = onTimeFilterChange,
            onSortOrderChange = onSortOrderChange,
            onImagesOnlyChange = onImagesOnlyChange,
            onOpenDailyDigest = {
                showFeedControlsSheet = false
                onOpenDailyDigest()
            },
            onOpenTopicControls = {
                showFeedControlsSheet = false
                onOpenTopicControls()
            },
            onOpenWatchlistSheet = {
                showFeedControlsSheet = false
                onOpenWatchlistSheet()
            },
            onOpenDiscoverFeeds = {
                showFeedControlsSheet = false
                onOpenDiscoverFeeds()
            },
            onReset = {
                onResetSmartFilters()
                onCategorySelected("All")
            },
            onDismiss = { showFeedControlsSheet = false }
        )
    }

    selectedMarketItem?.let { item ->
        MarketQuoteDetailSheet(
            item = item,
            quote = uiState.marketQuotes[item.symbol],
            onRefresh = onRefreshMarkets,
            onRemove = { onRemoveMarketItem(item.symbol) },
            onDismiss = { selectedMarketItem = null }
        )
    }

    selectedClusterForCompare?.let { cluster ->
        CompareCoverageSheet(
            cluster = cluster,
            onOpenArticle = { art -> onArticleClick(art, 26f) },
            onDismiss = { selectedClusterForCompare = null }
        )
    }
}

@Composable
private fun FeedHeaderControls(
    uiState: PulseUiState,
    activeSourceTitle: String?,
    onSearchQueryChange: (String) -> Unit,
    onCommitRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onMarketQuoteClick: (MarketWatchItem, MarketQuote?) -> Unit,
    onRefreshMarkets: () -> Unit,
    onOpenWatchlistSheet: () -> Unit,
    onScopeSelected: (NewsScope) -> Unit,
    onOpenCityPicker: () -> Unit,
    onClearCategory: () -> Unit,
    onResetSmartFilters: () -> Unit,
    onClearSourceFilter: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        var localSearchQuery by rememberSaveable { mutableStateOf(uiState.articleSearchQuery) }
        LaunchedEffect(uiState.isArticleSearchActive) {
            if (!uiState.isArticleSearchActive) {
                localSearchQuery = ""
            }
        }

        AnimatedVisibility(
            visible = uiState.isArticleSearchActive,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = localSearchQuery,
                    onValueChange = { next ->
                        localSearchQuery = next
                        onSearchQueryChange(next)
                    },
                    placeholder = { Text("Search headlines, topics, or outlets…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (localSearchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                localSearchQuery = ""
                                onSearchQueryChange("")
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            onSearchQueryChange(localSearchQuery)
                            onCommitRecentSearch(localSearchQuery)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.recentSearches.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(uiState.recentSearches, key = { "rec_$it" }) { recent ->
                            FilterChip(
                                selected = localSearchQuery.equals(recent, true),
                                onClick = {
                                    localSearchQuery = recent
                                    onSearchQueryChange(recent)
                                },
                                label = { Text(recent) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                        item(key = "clear_recent") {
                            TextButton(onClick = onClearRecentSearches) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }

        // Single clean, airy Scope row: All | India | International | Local City
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(NewsScope.entries, key = { it.name }) { scope ->
                val isSelected = activeSourceTitle == null && uiState.selectedScope == scope
                TonalToggleButton(
                    checked = isSelected,
                    onCheckedChange = {
                        if (scope == NewsScope.LOCAL && isSelected) {
                            onOpenCityPicker()
                        } else {
                            onScopeSelected(scope)
                        }
                    },
                    shapes = ToggleButtonDefaults.shapes()
                ) {
                    if (scope == NewsScope.LOCAL) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(uiState.selectedCity, maxLines = 1)
                    } else if (scope == NewsScope.INTERNATIONAL) {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("World", maxLines = 1)
                    } else {
                        Text(scope.label, maxLines = 1)
                    }
                }
            }
        }

        if (uiState.isSwitchingCity) {
            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Optional sleek Market & Bullion Ticker (hidden when turned off in Settings / Controls)
        AnimatedVisibility(
            visible = uiState.showMarketTicker && activeSourceTitle == null && uiState.marketWatchlist.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            MarketTickerStrip(
                watchlist = uiState.marketWatchlist,
                quotesBySymbol = uiState.marketQuotes,
                isRefreshing = uiState.isRefreshingMarkets,
                onQuoteClick = onMarketQuoteClick,
                onRefreshMarkets = onRefreshMarkets,
                onOpenCustomize = onOpenWatchlistSheet
            )
        }

        // Only surface dismissible chips when a specific source, category, or smart filter is active
        val hasActivePills = activeSourceTitle != null ||
            uiState.selectedCategory != "All" ||
            uiState.activeSmartFilterCount > 0
        if (hasActivePills) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeSourceTitle != null) {
                    item(key = "active_source") {
                        InputChip(
                            selected = true,
                            onClick = onClearSourceFilter,
                            label = { Text("Source: $activeSourceTitle") },
                            trailingIcon = {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear source", modifier = Modifier.size(15.dp))
                            },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
                if (uiState.selectedCategory != "All") {
                    item(key = "active_category") {
                        InputChip(
                            selected = true,
                            onClick = onClearCategory,
                            label = { Text(uiState.selectedCategory) },
                            trailingIcon = {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear category", modifier = Modifier.size(15.dp))
                            },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
                if (uiState.activeSmartFilterCount > 0) {
                    item(key = "active_filters") {
                        InputChip(
                            selected = true,
                            onClick = onResetSmartFilters,
                            label = { Text("${uiState.activeSmartFilterCount} active filters") },
                            trailingIcon = {
                                Icon(Icons.Rounded.Close, contentDescription = "Reset filters", modifier = Modifier.size(15.dp))
                            },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedControlsBottomSheet(
    uiState: PulseUiState,
    onLayoutSelected: (FeedLayoutMode) -> Unit,
    onCategorySelected: (String) -> Unit,
    onReadFilterChange: (ArticleReadFilter) -> Unit,
    onTimeFilterChange: (ArticleTimeFilter) -> Unit,
    onSortOrderChange: (ArticleSortOrder) -> Unit,
    onImagesOnlyChange: (Boolean) -> Unit,
    onOpenDailyDigest: () -> Unit,
    onOpenTopicControls: () -> Unit,
    onOpenWatchlistSheet: () -> Unit,
    onOpenDiscoverFeeds: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = cs.primary)
                    Text("Feed Controls", style = MaterialTheme.typography.headlineSmall)
                }
                if (uiState.activeSmartFilterCount > 0 || uiState.selectedCategory != "All") {
                    TextButton(onClick = onReset) {
                        Text("Reset")
                    }
                }
            }

            // 1. Feed Layout Mode (hidden out of the main feed bar for an uncluttered look)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("LAYOUT", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val layouts = listOf(
                        Triple(FeedLayoutMode.BIG_LIST, Icons.Rounded.ViewAgenda, "Big"),
                        Triple(FeedLayoutMode.SMALL_LIST, Icons.AutoMirrored.Rounded.ViewList, "List"),
                        Triple(FeedLayoutMode.GRID, Icons.Rounded.GridView, "Grid"),
                        Triple(FeedLayoutMode.STAGGERED_GRID, Icons.Rounded.Dashboard, "Board")
                    )
                    layouts.forEach { (mode, icon, shortLabel) ->
                        TonalToggleButton(
                            checked = uiState.feedLayoutMode == mode,
                            onCheckedChange = { onLayoutSelected(mode) },
                            shapes = ToggleButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(icon, contentDescription = mode.label, modifier = Modifier.size(18.dp))
                                Text(shortLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 2. Quick Tools (Audio Briefing, Topics & Mutes, Markets, Discover Feeds)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("QUICK TOOLS", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickToolTile(
                        icon = Icons.Rounded.Headphones,
                        label = "Daily Briefing",
                        onClick = onOpenDailyDigest,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolTile(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Topics & Mutes",
                        onClick = onOpenTopicControls,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickToolTile(
                        icon = Icons.AutoMirrored.Rounded.ShowChart,
                        label = "Market Ticker",
                        onClick = onOpenWatchlistSheet,
                        modifier = Modifier.weight(1f)
                    )
                    QuickToolTile(
                        icon = Icons.Rounded.Add,
                        label = "Discover Feeds",
                        onClick = onOpenDiscoverFeeds,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Categories (clean monochrome theme pills)
            if (uiState.availableCategories.size > 2) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CATEGORY", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.availableCategories, key = { "sheet_cat_$it" }) { category ->
                            FilterChip(
                                selected = uiState.selectedCategory == category,
                                onClick = { onCategorySelected(category) },
                                label = { Text(category) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }
            }

            // 4. Smart Filters
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("STATUS", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArticleReadFilter.entries.forEach { filter ->
                        TonalToggleButton(
                            checked = uiState.readFilter == filter,
                            onCheckedChange = { onReadFilterChange(filter) },
                            shapes = ToggleButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(filter.label, maxLines = 1)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TIMEFRAME", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArticleTimeFilter.entries.forEach { tf ->
                        TonalToggleButton(
                            checked = uiState.timeFilter == tf,
                            onCheckedChange = { onTimeFilterChange(tf) },
                            shapes = ToggleButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(tf.label, maxLines = 1)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SORT BY", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArticleSortOrder.entries.forEach { sort ->
                        TonalToggleButton(
                            checked = uiState.sortOrder == sort,
                            onCheckedChange = { onSortOrderChange(sort) },
                            shapes = ToggleButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(sort.label, maxLines = 1)
                        }
                    }
                }
            }

            if (!uiState.noImageMode) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = cs.surfaceContainerLow,
                    contentColor = cs.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = cs.primary)
                            Column {
                                Text("Stories with Photos Only", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Great for Grid and Board layouts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = uiState.imagesOnlyFilter,
                            onCheckedChange = onImagesOnlyChange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToolTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
