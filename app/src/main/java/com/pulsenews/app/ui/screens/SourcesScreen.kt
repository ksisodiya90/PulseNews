package com.pulsenews.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsenews.app.data.local.RssSourceEntity
import com.pulsenews.app.domain.model.HealthStatus
import com.pulsenews.app.ui.components.ExpressiveEmptyState
import com.pulsenews.app.ui.components.ExpressiveFloatingHeader
import com.pulsenews.app.ui.components.ExpressiveSourceAvatar
import com.pulsenews.app.ui.components.HeaderPillIconButton
import com.pulsenews.app.ui.components.HealthStatusBadge
import com.pulsenews.app.ui.components.ScrollChromeController
import com.pulsenews.app.ui.theme.LocalHealthColors
import com.pulsenews.app.ui.util.Formatters
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import com.pulsenews.app.data.remote.FeedDiscoveryService
import com.pulsenews.app.data.remote.FeedStarterPack
import com.pulsenews.app.domain.model.DiscoveredFeed
import com.pulsenews.app.ui.theme.PlayfulPalette
import com.pulsenews.app.ui.theme.bouncyClickable
import com.pulsenews.app.ui.viewmodel.PulseUiState
import com.pulsenews.app.ui.viewmodel.SourceHealthFilter

@Composable
fun SourcesScreen(
    uiState: PulseUiState,
    chromeController: ScrollChromeController,
    onBack: () -> Unit,
    onHealthFilterChange: (SourceHealthFilter) -> Unit,
    onCheckAllHealth: () -> Unit,
    onCheckSourceHealth: (RssSourceEntity) -> Unit,
    onDeleteSource: (RssSourceEntity) -> Unit,
    onOpenSourceArticles: (Long) -> Unit,
    onOpenSearchSheet: () -> Unit,
    onOpenCustomUrlSheet: () -> Unit,
    onSubscribeFeed: (DiscoveredFeed) -> Unit,
    onSubscribePack: (FeedStarterPack) -> Unit,
    modifier: Modifier = Modifier
) {
    var sourcePendingDeletion by remember { mutableStateOf<RssSourceEntity?>(null) }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val suggestedFeeds = uiState.suggestedFeeds

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .nestedScroll(chromeController.nestedScrollConnection)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusBarTop + 86.dp,
                bottom = navBarBottom + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "health_overview", contentType = "health_overview") {
                HealthOverviewCard(
                    uiState = uiState,
                    onCheckAllHealth = onCheckAllHealth,
                    onOpenSearchSheet = onOpenSearchSheet,
                    onOpenCustomUrlSheet = onOpenCustomUrlSheet
                )
            }

            // One-tap Curated Starter Packs
            item(key = "starter_packs_section", contentType = "starter_packs") {
                StarterPacksCarousel(
                    subscribedUrls = uiState.subscribedFeedUrls,
                    subscribingPackIds = uiState.subscribingPackIds,
                    onSubscribePack = onSubscribePack
                )
            }

            // Personalized Suggested Feeds Shelf (only unsubscribed high-signal feeds)
            if (suggestedFeeds.isNotEmpty()) {
                item(key = "suggested_feeds_section", contentType = "suggested_feeds") {
                    SuggestedFeedsShelf(
                        feeds = suggestedFeeds,
                        subscribingUrls = uiState.subscribingUrls,
                        onSubscribeFeed = onSubscribeFeed,
                        onSeeAll = onOpenSearchSheet
                    )
                }
            }

            if (uiState.sources.isNotEmpty()) {
                item(key = "health_filters", contentType = "health_filters") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TonalToggleButton(
                            checked = uiState.sourceHealthFilter == SourceHealthFilter.ALL,
                            onCheckedChange = { onHealthFilterChange(SourceHealthFilter.ALL) },
                            shapes = ToggleButtonDefaults.shapes()
                        ) {
                            Text("All (${uiState.sources.size})")
                        }
                        TonalToggleButton(
                            checked = uiState.sourceHealthFilter == SourceHealthFilter.HEALTHY,
                            onCheckedChange = { onHealthFilterChange(SourceHealthFilter.HEALTHY) },
                            shapes = ToggleButtonDefaults.shapes()
                        ) {
                            Text("Healthy (${uiState.healthyCount})")
                        }
                        TonalToggleButton(
                            checked = uiState.sourceHealthFilter == SourceHealthFilter.ISSUES,
                            onCheckedChange = { onHealthFilterChange(SourceHealthFilter.ISSUES) },
                            shapes = ToggleButtonDefaults.shapes()
                        ) {
                            val issues = uiState.degradedCount + uiState.errorCount
                            Text("Issues ($issues)")
                        }
                    }
                }
            }

            if (uiState.sources.isEmpty()) {
                item(key = "no_sources", contentType = "empty") {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.RssFeed,
                        title = "Add your first RSS source",
                        subtitle = "Search thousands of publications or paste any custom RSS/Atom/JSON feed link.",
                        actionLabel = "Search Feeds",
                        onAction = onOpenSearchSheet
                    )
                }
            } else if (uiState.filteredSources.isEmpty()) {
                item(key = "no_filtered_sources", contentType = "empty") {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.HealthAndSafety,
                        title = "Nothing matches this health filter",
                        subtitle = if (uiState.sourceHealthFilter == SourceHealthFilter.ISSUES) {
                            "Great news! None of your RSS sources currently report issues."
                        } else {
                            "Run a health check to inspect latency and availability across all feeds."
                        },
                        actionLabel = "Show All Sources",
                        onAction = { onHealthFilterChange(SourceHealthFilter.ALL) }
                    )
                }
            } else {
                items(
                    items = uiState.filteredSources,
                    key = { it.id },
                    contentType = { "source_card" }
                ) { source ->
                    Box(
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            fadeOutSpec = tween(160)
                        )
                    ) {
                        RssSourceCard(
                            source = source,
                            isChecking = source.id in uiState.checkingSourceIds,
                            onOpenArticles = { onOpenSourceArticles(source.id) },
                            onCheckHealth = { onCheckSourceHealth(source) },
                            onRequestDelete = { sourcePendingDeletion = source }
                        )
                    }
                }
            }
        }

        ExpressiveFloatingHeader(
            visible = chromeController.isVisible,
            title = "RSS Sources",
            subtitle = "${uiState.sources.size} subscribed · ${uiState.healthyCount} healthy",
            leadingIcon = androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack,
            leadingShape = androidx.compose.foundation.shape.CircleShape,
            leadingContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            leadingContentColor = MaterialTheme.colorScheme.onSurface,
            onLeadingClick = onBack,
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            HeaderPillIconButton(
                icon = Icons.Rounded.MonitorHeart,
                contentDescription = "Check all feed health",
                onClick = onCheckAllHealth
            )
            HeaderPillIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Search feeds",
                onClick = onOpenSearchSheet,
                highlighted = true
            )
        }
    }

    sourcePendingDeletion?.let { target ->
        AlertDialog(
            onDismissRequest = { sourcePendingDeletion = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Remove RSS source?") },
            text = {
                Text(
                    "\"${target.title}\" and its cached headlines will be removed from Folio. You can subscribe again anytime."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSource(target)
                        sourcePendingDeletion = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { sourcePendingDeletion = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun HealthOverviewCard(
    uiState: PulseUiState,
    onCheckAllHealth: () -> Unit,
    onOpenSearchSheet: () -> Unit,
    onOpenCustomUrlSheet: () -> Unit
) {
    val healthColors = LocalHealthColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Feed Health Center",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Monitor uptime, HTTP status & speed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onCheckAllHealth,
                    enabled = uiState.sources.isNotEmpty() && !uiState.isCheckingAllHealth,
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonitorHeart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (uiState.isCheckingAllHealth) "Scanning…" else "Check All")
                }
            }

            AnimatedVisibility(
                visible = uiState.isCheckingAllHealth,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Checking live RSS endpoints…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${uiState.healthCheckCheckedCount}/${uiState.healthCheckTotalCount}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearWavyProgressIndicator(
                        progress = { uiState.healthCheckProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HealthMetricTile(
                    label = "Healthy",
                    value = uiState.healthyCount.toString(),
                    containerColor = healthColors.healthyContainer,
                    contentColor = healthColors.onHealthyContainer,
                    modifier = Modifier.weight(1f)
                )
                HealthMetricTile(
                    label = "Issues",
                    value = (uiState.degradedCount + uiState.errorCount).toString(),
                    containerColor = if (uiState.errorCount > 0) healthColors.errorContainer else healthColors.degradedContainer,
                    contentColor = if (uiState.errorCount > 0) healthColors.onErrorContainer else healthColors.onDegradedContainer,
                    modifier = Modifier.weight(1f)
                )
                HealthMetricTile(
                    label = "Avg Speed",
                    value = Formatters.formatLatency(uiState.averageLatencyMs),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenSearchSheet,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Search Feeds", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenCustomUrlSheet,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Custom URL", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun HealthMetricTile(
    label: String,
    value: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RssSourceCard(
    source: RssSourceEntity,
    isChecking: Boolean,
    onOpenArticles: () -> Unit,
    onCheckHealth: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val healthColors = LocalHealthColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveSourceAvatar(
                    title = source.title,
                    iconUrl = source.iconUrl,
                    size = 48.dp,
                    shapeSeed = source.id.toInt()
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = source.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = source.cityName ?: source.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = source.feedUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HealthStatusBadge(
                    status = source.healthEnum,
                    httpCode = source.lastHttpCode,
                    latencyMs = source.lastLatencyMs
                )
                val metaText = buildString {
                    append("${source.articleCount} items")
                    if (source.lastCheckedAt != null) {
                        append(" · ${Formatters.relativeTime(source.lastCheckedAt)}")
                    }
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!source.lastErrorMessage.isNullOrBlank() &&
                (source.healthEnum == HealthStatus.ERROR || source.healthEnum == HealthStatus.DEGRADED)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (source.healthEnum == HealthStatus.ERROR) {
                        healthColors.errorContainer
                    } else {
                        healthColors.degradedContainer
                    },
                    contentColor = if (source.healthEnum == HealthStatus.ERROR) {
                        healthColors.onErrorContainer
                    } else {
                        healthColors.onDegradedContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = source.lastErrorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenArticles,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Article,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Stories", style = MaterialTheme.typography.labelLarge)
                }

                FilledTonalButton(
                    onClick = onCheckHealth,
                    enabled = !isChecking,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isChecking) {
                        Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                            LoadingIndicator(modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Checking…", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Check Health", style = MaterialTheme.typography.labelLarge)
                    }
                }

                FilledTonalIconButton(
                    onClick = onRequestDelete,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${source.title}"
                    )
                }
            }
        }
    }
}

@Composable
private fun StarterPacksCarousel(
    subscribedUrls: Set<String>,
    subscribingPackIds: Set<String>,
    onSubscribePack: (FeedStarterPack) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Starter Packs",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface
            )
            Text(
                text = "· One-tap bundles",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(FeedDiscoveryService.starterPacks, key = { it.id }) { pack ->
                val remainingCount = pack.feeds.count {
                    it.feedUrl.trim().lowercase().trimEnd('/') !in subscribedUrls
                }
                val isBusy = pack.id in subscribingPackIds
                val allAdded = remainingCount == 0
                val palette = PlayfulPalette.categoryGradient(pack.category)

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = cs.surfaceContainerLow,
                    contentColor = cs.onSurface,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.width(214.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = PlayfulPalette.expressiveShapeFor(pack.id.hashCode()),
                                color = palette.badgeBg,
                                contentColor = palette.badgeFg,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = PlayfulPalette.categoryIcon(pack.category),
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pack.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pack.feeds.size} verified feeds",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = pack.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (allAdded) cs.secondaryContainer else cs.primaryContainer,
                            contentColor = if (allAdded) cs.onSecondaryContainer else cs.onPrimaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable(enabled = !allAdded && !isBusy, pressedScale = 0.94f) {
                                    onSubscribePack(pack)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isBusy) {
                                    LoadingIndicator(modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Adding…", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                } else if (allAdded) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Following Pack", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Add $remainingCount ${if (remainingCount == 1) "Feed" else "Feeds"}",
                                        style = MaterialTheme.typography.labelMedium,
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
}

@Composable
private fun SuggestedFeedsShelf(
    feeds: List<DiscoveredFeed>,
    subscribingUrls: Set<String>,
    onSubscribeFeed: (DiscoveredFeed) -> Unit,
    onSeeAll: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Suggested for You",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface
            )
            TextButton(onClick = onSeeAll) {
                Text("Browse All")
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(feeds, key = { "suggest_${it.feedUrl}" }) { feed ->
                val key = feed.feedUrl.trim().lowercase().trimEnd('/')
                val isBusy = key in subscribingUrls

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLow,
                    contentColor = cs.onSurface,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.width(196.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            ExpressiveSourceAvatar(
                                title = feed.title,
                                iconUrl = feed.iconUrl,
                                size = 34.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = feed.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = feed.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = feed.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        FilledTonalButton(
                            onClick = { onSubscribeFeed(feed) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isBusy) {
                                LoadingIndicator(modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Follow", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
