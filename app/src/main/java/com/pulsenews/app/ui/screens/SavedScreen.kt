package com.pulsenews.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.ui.components.ArticleListCard
import com.pulsenews.app.ui.components.ExpressiveEmptyState

@Composable
fun SavedScreen(
    bookmarkedArticles: List<ArticleEntity>,
    onArticleClick: (ArticleEntity) -> Unit,
    onToggleBookmark: (Long) -> Unit,
    onExploreFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = {
                    Text(
                        text = "Saved",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                subtitle = {
                    Text(
                        text = "${bookmarkedArticles.size} bookmarked ${if (bookmarkedArticles.size == 1) "story" else "stories"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        if (bookmarkedArticles.isEmpty()) {
            ExpressiveEmptyState(
                icon = Icons.Rounded.Bookmarks,
                title = "Your reading list is empty",
                subtitle = "Tap the bookmark icon on any story in Today to save it for offline reading later.",
                actionLabel = "Browse Today",
                onAction = onExploreFeed,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(bookmarkedArticles, key = { it.id }) { article ->
                    ArticleListCard(
                        article = article,
                        onClick = { onArticleClick(article) },
                        onBookmarkClick = { onToggleBookmark(article.id) }
                    )
                }
            }
        }
    }
}
