package com.pulsenews.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.ui.components.ArticleBigCard
import com.pulsenews.app.ui.components.ArticleBoundsRegistry
import com.pulsenews.app.ui.components.ExpressiveEmptyState
import com.pulsenews.app.ui.components.ExpressiveFloatingHeader
import com.pulsenews.app.ui.components.ScrollChromeController
import com.pulsenews.app.ui.components.trackArticleBounds

@Composable
fun SavedScreen(
    bookmarkedArticles: List<ArticleEntity>,
    noImageMode: Boolean,
    colorfulCards: Boolean,
    chromeController: ScrollChromeController,
    boundsRegistry: ArticleBoundsRegistry,
    onArticleClick: (article: ArticleEntity, cornerDp: Float) -> Unit,
    onToggleBookmark: (Long) -> Unit,
    onExploreFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .nestedScroll(chromeController.nestedScrollConnection)
    ) {
        if (bookmarkedArticles.isEmpty()) {
            ExpressiveEmptyState(
                icon = Icons.Rounded.Bookmarks,
                title = "Your reading list is empty",
                subtitle = "Tap the bookmark icon on any story in Today to save it for offline reading later.",
                actionLabel = "Browse Today",
                onAction = onExploreFeed,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusBarTop + 72.dp, bottom = navBarBottom + 80.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusBarTop + 86.dp,
                    bottom = navBarBottom + 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(bookmarkedArticles, key = { it.id }) { article ->
                    ArticleBigCard(
                        article = article,
                        isFeatured = false,
                        noImageMode = noImageMode,
                        colorfulCards = colorfulCards,
                        onClick = { onArticleClick(article, 26f) },
                        onBookmarkClick = { onToggleBookmark(article.id) },
                        modifier = Modifier.trackArticleBounds(boundsRegistry, article.id)
                    )
                }
            }
        }

        ExpressiveFloatingHeader(
            visible = chromeController.isVisible,
            title = "Saved",
            subtitle = "${bookmarkedArticles.size} bookmarked ${if (bookmarkedArticles.size == 1) "story" else "stories"}",
            leadingIcon = Icons.Rounded.Bookmarks,
            leadingShape = MaterialShapes.Cookie9Sided.toShape(),
            leadingGradient = androidx.compose.ui.graphics.Color(0xFFEC4899) to androidx.compose.ui.graphics.Color(0xFFF97316),
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
