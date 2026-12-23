package com.pulsenews.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.ui.components.ArticleHeroCard
import com.pulsenews.app.ui.components.ArticleListCard
import com.pulsenews.app.ui.components.ExpressiveEmptyState
import com.pulsenews.app.ui.util.Formatters
import com.pulsenews.app.ui.viewmodel.ArticleReadFilter
import com.pulsenews.app.ui.viewmodel.PulseUiState

@Composable
fun NewsFeedScreen(
    uiState: PulseUiState,
    onRefresh: () -> Unit,
    onReadFilterChange: (ArticleReadFilter) -> Unit,
    onCategorySelected: (String) -> Unit,
    onClearSourceFilter: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onArticleClick: (ArticleEntity) -> Unit,
    onBookmarkClick: (Long) -> Unit,
    onNavigateToSources: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pullRefreshState = rememberPullToRefreshState()
    val todayLabel = remember { Formatters.todayHeaderDate() }
    val filteredArticles = uiState.filteredArticles
    val activeSource = uiState.selectedSourceId?.let { id ->
        uiState.sources.firstOrNull { it.id == id }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = activeSource?.title ?: "Today",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                subtitle = {
                    Text(
                        text = if (activeSource != null) {
                            "${filteredArticles.size} stories from this source"
                        } else {
                            "$todayLabel · ${uiState.sources.size} RSS sources"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                actions = {
                    IconButton(onClick = { onToggleSearch(!uiState.isArticleSearchActive) }) {
                        Icon(
                            imageVector = if (uiState.isArticleSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Search headlines"
                        )
                    }
                    IconButton(onClick = onMarkAllRead) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = "Mark all read"
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh feeds"
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            state = pullRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullRefreshState,
                    isRefreshing = uiState.isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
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
                            text = "Fetching live headlines…",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Animated inline search box
                    item(key = "search_bar") {
                        AnimatedVisibility(
                            visible = uiState.isArticleSearchActive,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            OutlinedTextField(
                                value = uiState.articleSearchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = { Text("Search headlines, topics, or sources…") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null)
                                },
                                trailingIcon = {
                                    if (uiState.articleSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchQueryChange("") }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )
                        }
                    }

                    // Expressive shape-morphing read filters + active source filter + category chips
                    item(key = "filter_strip") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TonalToggleButton(
                                    checked = uiState.readFilter == ArticleReadFilter.ALL,
                                    onCheckedChange = { onReadFilterChange(ArticleReadFilter.ALL) },
                                    shapes = ToggleButtonDefaults.shapes()
                                ) {
                                    Text("All Stories")
                                }
                                TonalToggleButton(
                                    checked = uiState.readFilter == ArticleReadFilter.UNREAD,
                                    onCheckedChange = { onReadFilterChange(ArticleReadFilter.UNREAD) },
                                    shapes = ToggleButtonDefaults.shapes()
                                ) {
                                    val unreadCount = uiState.articles.count { !it.isRead }
                                    Text("Unread ($unreadCount)")
                                }
                                if (activeSource != null) {
                                    InputChip(
                                        selected = true,
                                        onClick = onClearSourceFilter,
                                        label = { Text(activeSource.title) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Clear source filter",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }

                            if (activeSource == null && uiState.availableCategories.size > 2) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(uiState.availableCategories, key = { it }) { category ->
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
                    }

                    if (filteredArticles.isEmpty()) {
                        item(key = "empty") {
                            if (uiState.sources.isEmpty()) {
                                ExpressiveEmptyState(
                                    icon = Icons.Rounded.Newspaper,
                                    title = "No RSS sources yet",
                                    subtitle = "Add your favorite publications by searching our directory or pasting any custom RSS link.",
                                    actionLabel = "Explore RSS Sources",
                                    onAction = onNavigateToSources
                                )
                            } else {
                                ExpressiveEmptyState(
                                    icon = Icons.Rounded.Newspaper,
                                    title = "All caught up",
                                    subtitle = "No headlines match your current filter. Pull down to refresh or adjust your topic filter.",
                                    actionLabel = "Refresh Feeds",
                                    onAction = onRefresh
                                )
                            }
                        }
                    } else {
                        val hero = filteredArticles.first()
                        val rest = filteredArticles.drop(1)

                        item(key = "hero_${hero.id}") {
                            ArticleHeroCard(
                                article = hero,
                                onClick = { onArticleClick(hero) },
                                onBookmarkClick = { onBookmarkClick(hero.id) }
                            )
                        }

                        if (rest.isNotEmpty()) {
                            item(key = "latest_header") {
                                Text(
                                    text = "Latest Headlines",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                                )
                            }
                        }

                        items(rest, key = { it.id }) { article ->
                            ArticleListCard(
                                article = article,
                                onClick = { onArticleClick(article) },
                                onBookmarkClick = { onBookmarkClick(article.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
