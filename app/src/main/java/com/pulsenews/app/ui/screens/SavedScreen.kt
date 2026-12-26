package com.pulsenews.app.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.ui.components.ArticleBigCard
import com.pulsenews.app.ui.components.ArticleBoundsRegistry
import com.pulsenews.app.ui.components.ExpressiveEmptyState
import com.pulsenews.app.ui.components.ExpressiveFloatingHeader
import com.pulsenews.app.ui.components.HeaderPillIconButton
import com.pulsenews.app.ui.components.ScrollChromeController
import com.pulsenews.app.ui.components.trackArticleBounds
import com.pulsenews.app.ui.theme.bouncyClickable

@Composable
fun SavedScreen(
    bookmarkedArticles: List<ArticleEntity>,
    filteredArticles: List<ArticleEntity>,
    availableReadingLists: List<String>,
    selectedReadingList: String,
    noImageMode: Boolean,
    dataSaverMode: Boolean,
    colorfulCards: Boolean,
    chromeController: ScrollChromeController,
    boundsRegistry: ArticleBoundsRegistry,
    onSelectReadingList: (String) -> Unit,
    onSaveToReadingList: (articleId: Long, listName: String) -> Unit,
    onCreateReadingList: (String) -> Unit,
    onExportSyncSnapshot: () -> Unit,
    onArticleClick: (article: ArticleEntity, cornerDp: Float) -> Unit,
    onToggleBookmark: (Long) -> Unit,
    onExploreFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var showCreateListDialog by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var articleForListPicker by remember { mutableStateOf<ArticleEntity?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .nestedScroll(chromeController.nestedScrollConnection)
    ) {
        if (bookmarkedArticles.isEmpty()) {
            ExpressiveEmptyState(
                icon = Icons.Rounded.Bookmarks,
                title = "Your reading lists are empty",
                subtitle = "Tap the bookmark icon on any story in Today to organize it into Reading Lists for offline commute reading.",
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
                // Reading Lists Filter Carousel
                item(key = "reading_lists_bar") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "list_all") {
                            FilterChip(
                                selected = selectedReadingList == "All",
                                onClick = { onSelectReadingList("All") },
                                label = { Text("All (${bookmarkedArticles.size})") },
                                shape = RoundedCornerShape(50)
                            )
                        }
                        items(availableReadingLists, key = { "list_$it" }) { listName ->
                            val count = bookmarkedArticles.count { it.readingList.equals(listName, ignoreCase = true) }
                            FilterChip(
                                selected = selectedReadingList.equals(listName, ignoreCase = true),
                                onClick = { onSelectReadingList(listName) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.FolderSpecial, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                label = { Text("$listName ($count)") },
                                shape = RoundedCornerShape(50)
                            )
                        }
                        item(key = "create_new_list") {
                            FilterChip(
                                selected = false,
                                onClick = { showCreateListDialog = true },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("New List") },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }

                if (filteredArticles.isEmpty()) {
                    item(key = "empty_list") {
                        ExpressiveEmptyState(
                            icon = Icons.Rounded.FolderSpecial,
                            title = "No stories in \"$selectedReadingList\"",
                            subtitle = "Tap the list pill on any saved story or inside the Reader to move it here.",
                            actionLabel = "Show All Saved",
                            onAction = { onSelectReadingList("All") }
                        )
                    }
                } else {
                    items(filteredArticles, key = { it.id }) { article ->
                        Column(
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                fadeOutSpec = tween(160)
                            ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ArticleBigCard(
                                article = article,
                                isFeatured = false,
                                noImageMode = noImageMode,
                                dataSaverMode = dataSaverMode,
                                colorfulCards = colorfulCards,
                                onClick = { onArticleClick(article, 26f) },
                                onBookmarkClick = { onToggleBookmark(article.id) },
                                modifier = Modifier.trackArticleBounds(boundsRegistry, article.id)
                            )
                            // Compact Reading List pill to quickly move between collections
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                    modifier = Modifier.bouncyClickable(pressedScale = 0.94f) {
                                        articleForListPicker = article
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Rounded.FolderSpecial, contentDescription = null, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "List: ${article.readingList.ifBlank { "Saved" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ExpressiveFloatingHeader(
            visible = chromeController.isVisible,
            title = "Reading Lists",
            subtitle = "${bookmarkedArticles.size} saved · ${availableReadingLists.size} lists",
            leadingIcon = Icons.Rounded.Bookmarks,
            leadingShape = MaterialShapes.Cookie9Sided.toShape(),
            leadingGradient = androidx.compose.ui.graphics.Color(0xFFBE185D) to androidx.compose.ui.graphics.Color(0xFFD9532F),
            actions = {
                HeaderPillIconButton(
                    icon = Icons.Rounded.Sync,
                    contentDescription = "Export sync snapshot",
                    onClick = onExportSyncSnapshot
                )
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (showCreateListDialog) {
        AlertDialog(
            onDismissRequest = { showCreateListDialog = false },
            title = { Text("New Reading List") },
            text = {
                OutlinedTextField(
                    value = newListName,
                    onValueChange = { newListName = it },
                    placeholder = { Text("e.g. Weekend Reads, Research…") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newListName.trim().length >= 2) {
                            onCreateReadingList(newListName.trim())
                            newListName = ""
                            showCreateListDialog = false
                        }
                    },
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateListDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    articleForListPicker?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { articleForListPicker = null },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Move to Reading List",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
                availableReadingLists.forEach { listName ->
                    val active = target.readingList.equals(listName, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable {
                                onSaveToReadingList(target.id, listName)
                                articleForListPicker = null
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.FolderSpecial, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = listName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}
