package com.pulsenews.app.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.domain.engine.NewsIntelligenceEngine
import com.pulsenews.app.domain.model.ArticleHighlight
import com.pulsenews.app.domain.model.ReadingStats
import com.pulsenews.app.ui.components.ArticleBigCard
import com.pulsenews.app.ui.components.ArticleBoundsRegistry
import com.pulsenews.app.ui.components.ExpressiveEmptyState
import com.pulsenews.app.ui.components.ExpressiveFloatingHeader
import com.pulsenews.app.ui.components.HeaderPillIconButton
import com.pulsenews.app.ui.components.ScrollChromeController
import com.pulsenews.app.ui.components.trackArticleBounds
import com.pulsenews.app.ui.theme.bouncyClickable
import com.pulsenews.app.ui.util.Formatters

@Composable
fun SavedScreen(
    bookmarkedArticles: List<ArticleEntity>,
    filteredArticles: List<ArticleEntity>,
    availableReadingLists: List<String>,
    selectedReadingList: String,
    highlights: List<ArticleHighlight>,
    readingStats: ReadingStats,
    noImageMode: Boolean,
    dataSaverMode: Boolean,
    colorfulCards: Boolean,
    chromeController: ScrollChromeController,
    boundsRegistry: ArticleBoundsRegistry,
    onSelectReadingList: (String) -> Unit,
    onSaveToReadingList: (articleId: Long, listName: String) -> Unit,
    onCreateReadingList: (String) -> Unit,
    onRemoveHighlight: (String) -> Unit,
    onExportSyncSnapshot: () -> Unit,
    onArticleClick: (article: ArticleEntity, cornerDp: Float) -> Unit,
    onToggleBookmark: (Long) -> Unit,
    onExploreFeed: () -> Unit,
    onOpenSettings: () -> Unit,
    settingsBadgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val context = LocalContext.current
    var showCreateListDialog by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var articleForListPicker by remember { mutableStateOf<ArticleEntity?>(null) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Reading Lists, 1 = Highlights

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .nestedScroll(chromeController.nestedScrollConnection)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusBarTop + 86.dp,
                bottom = navBarBottom + 102.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Reading Habits & Insights Strip (Streak · Stories Read · Minutes · Highlights)
            if (readingStats.totalReadCount > 0 || highlights.isNotEmpty()) {
                item(key = "reading_stats_bar", contentType = "stats") {
                    ReadingHabitsStrip(
                        stats = readingStats,
                        highlightCount = highlights.size
                    )
                }
            }

            // Segmented Switcher: Reading Lists vs Highlights
            item(key = "saved_mode_tabs", contentType = "tabs") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TonalToggleButton(
                        checked = activeTab == 0,
                        onCheckedChange = { activeTab = 0 },
                        shapes = ToggleButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Bookmarks, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Stories (${bookmarkedArticles.size})", maxLines = 1)
                    }
                    TonalToggleButton(
                        checked = activeTab == 1,
                        onCheckedChange = { activeTab = 1 },
                        shapes = ToggleButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.FormatQuote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Highlights (${highlights.size})", maxLines = 1)
                    }
                }
            }

            if (activeTab == 0) {
                if (bookmarkedArticles.isEmpty()) {
                    item(key = "empty_bookmarks", contentType = "empty") {
                        ExpressiveEmptyState(
                            icon = Icons.Rounded.Bookmarks,
                            title = "Your reading lists are empty",
                            subtitle = "Tap the bookmark icon on any story in Today or Flip to organize it into Reading Lists for offline commute reading.",
                            actionLabel = "Browse Today",
                            onAction = onExploreFeed
                        )
                    }
                } else {
                    // Reading Lists Filter Carousel
                    item(key = "reading_lists_bar", contentType = "chips") {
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
                        item(key = "empty_list", contentType = "empty") {
                            ExpressiveEmptyState(
                                icon = Icons.Rounded.FolderSpecial,
                                title = "No stories in \"$selectedReadingList\"",
                                subtitle = "Tap the list pill on any saved story or inside the Reader to move it here.",
                                actionLabel = "Show All Saved",
                                onAction = { onSelectReadingList("All") }
                            )
                        }
                    } else {
                        items(
                            items = filteredArticles,
                            key = { it.id },
                            contentType = { "saved_article" }
                        ) { article ->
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
            } else {
                // Readwise-style Saved Passage Highlights Collection
                if (highlights.isEmpty()) {
                    item(key = "empty_highlights", contentType = "empty") {
                        ExpressiveEmptyState(
                            icon = Icons.Rounded.FormatQuote,
                            title = "No saved highlights yet",
                            subtitle = "Long-press any paragraph while reading an article and tap Highlight to save memorable quotes here.",
                            actionLabel = "Browse Today",
                            onAction = onExploreFeed
                        )
                    }
                } else {
                    items(
                        items = highlights,
                        key = { it.id },
                        contentType = { "highlight_card" }
                    ) { item ->
                        HighlightCard(
                            highlight = item,
                            onShare = {
                                val formatted = NewsIntelligenceEngine.formatCleanQuoteShare(
                                    quoteText = item.quoteText,
                                    articleTitle = item.articleTitle,
                                    sourceTitle = item.sourceTitle,
                                    articleUrl = item.articleUrl,
                                    includeCleanLink = true
                                )
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, item.articleTitle)
                                    putExtra(Intent.EXTRA_TEXT, formatted)
                                }
                                runCatching { context.startActivity(Intent.createChooser(intent, "Share highlight")) }
                            },
                            onDelete = { onRemoveHighlight(item.id) },
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                fadeOutSpec = tween(160)
                            )
                        )
                    }
                }
            }
        }

        ExpressiveFloatingHeader(
            visible = chromeController.isVisible,
            title = "Library",
            subtitle = "${bookmarkedArticles.size} saved · ${highlights.size} highlights",
            leadingIcon = Icons.Rounded.Bookmarks,
            leadingShape = MaterialShapes.Cookie9Sided.toShape(),
            actions = {
                HeaderPillIconButton(
                    icon = Icons.Rounded.Sync,
                    contentDescription = "Export sync snapshot",
                    onClick = onExportSyncSnapshot
                )
                HeaderPillIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    badgeCount = settingsBadgeCount,
                    onClick = onOpenSettings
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.FolderSpecial, contentDescription = null)
                            Text(
                                text = listName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            if (active) {
                                Text(
                                    text = "Current",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingHabitsStrip(
    stats: ReadingStats,
    highlightCount: Int
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = com.pulsenews.app.ui.theme.readerPersonaInsight(
                    streakDays = stats.streakDays,
                    totalReadCount = stats.totalReadCount,
                    totalMinutesRead = stats.totalMinutesRead
                ),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = cs.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HabitStatTile(
                    icon = Icons.Rounded.LocalFireDepartment,
                    value = "${stats.streakDays}d",
                    label = "Streak",
                    tint = cs.primary,
                    modifier = Modifier.weight(1f)
                )
                HabitStatTile(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    value = "${stats.totalReadCount}",
                    label = "Read",
                    tint = cs.primary,
                    modifier = Modifier.weight(1f)
                )
                HabitStatTile(
                    icon = Icons.Rounded.Schedule,
                    value = "${stats.totalMinutesRead}m",
                    label = "Time",
                    tint = cs.secondary,
                    modifier = Modifier.weight(1f)
                )
                HabitStatTile(
                    icon = Icons.Rounded.FormatQuote,
                    value = "$highlightCount",
                    label = "Quotes",
                    tint = cs.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HabitStatTile(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.primary.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.08f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurface.copy(alpha = 0.66f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HighlightCard(
    highlight: ArticleHighlight,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.08f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(48.dp)
                        .background(cs.primary, RoundedCornerShape(50))
                )
                Text(
                    text = "“${highlight.quoteText}”",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontStyle = FontStyle.Italic
                    ),
                    color = cs.onSurface.copy(alpha = 0.88f),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = highlight.articleTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${highlight.sourceTitle} · ${Formatters.relativeTime(highlight.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurface.copy(alpha = 0.64f)
                    )
                }

                IconButton(onClick = onShare, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share highlight", modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete highlight",
                        tint = cs.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
