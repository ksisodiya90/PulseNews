package com.pulsenews.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsenews.app.data.remote.FeedDiscoveryService
import com.pulsenews.app.data.remote.FeedStarterPack
import com.pulsenews.app.domain.model.DiscoveredFeed
import com.pulsenews.app.ui.components.ExpressiveSourceAvatar
import com.pulsenews.app.ui.components.HealthStatusBadge
import com.pulsenews.app.ui.theme.LocalHealthColors
import com.pulsenews.app.ui.theme.PlayfulPalette
import com.pulsenews.app.ui.theme.bouncyClickable
import com.pulsenews.app.ui.viewmodel.PulseUiState

private val DiscoveryCategories = listOf("All", "Tech", "World", "India", "Science", "Business", "Design", "Sports")
private val CustomCategories = listOf("Custom", "Tech", "World", "India", "Science", "Business", "Design", "Sports")

@Composable
fun SearchFeedsBottomSheet(
    uiState: PulseUiState,
    onQueryChange: (String) -> Unit,
    onCategoryFilterChange: (String) -> Unit,
    onSubscribe: (DiscoveredFeed) -> Unit,
    onSubscribePack: (FeedStarterPack) -> Unit,
    onSwitchToCustomUrl: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val displayedFeeds = if (uiState.discoveryQuery.isBlank() && uiState.discoveryCategoryFilter != "All") {
        uiState.discoveredFeeds.filter {
            it.category.equals(uiState.discoveryCategoryFilter, ignoreCase = true)
        }
    } else {
        uiState.discoveredFeeds
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .imePadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Search & Discover RSS",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "One-tap packs, publications, or any website domain",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            var localQuery by remember { mutableStateOf(uiState.discoveryQuery) }
            OutlinedTextField(
                value = localQuery,
                onValueChange = { next ->
                    localQuery = next
                    onQueryChange(next)
                },
                placeholder = { Text("Try \"Moneycontrol\", \"AI\", \"Cricket\", or \"wired.com\"…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.isSearchingFeeds) {
                        LoadingIndicator(modifier = Modifier.size(22.dp))
                    } else if (localQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            localQuery = ""
                            onQueryChange("")
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth()
            )

            if (localQuery.isBlank()) {
                // Quick Starter Packs Strip
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FeedDiscoveryService.starterPacks, key = { "sheet_pack_${it.id}" }) { pack ->
                        val remaining = pack.feeds.count {
                            it.feedUrl.trim().lowercase().trimEnd('/') !in uiState.subscribedFeedUrls
                        }
                        val isBusy = pack.id in uiState.subscribingPackIds
                        val accent = PlayfulPalette.categoryGradient(pack.category).accent
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.bouncyClickable(
                                enabled = remaining > 0 && !isBusy,
                                pressedScale = 0.94f
                            ) {
                                onSubscribePack(pack)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = PlayfulPalette.categoryIcon(pack.category),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = pack.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isBusy) {
                                    LoadingIndicator(modifier = Modifier.size(14.dp))
                                } else {
                                    Text(
                                        text = if (remaining > 0) "+$remaining" else "✓",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (remaining > 0) accent else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DiscoveryCategories, key = { it }) { cat ->
                        FilterChip(
                            selected = uiState.discoveryCategoryFilter == cat,
                            onClick = { onCategoryFilterChange(cat) },
                            label = { Text(cat) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (displayedFeeds.isEmpty() && !uiState.isSearchingFeeds) {
                    item(key = "no_results") {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "No matching feeds found",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Have a direct RSS/Atom URL or website address? Add it as a custom link with automatic feed discovery.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onSwitchToCustomUrl,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Custom RSS Link")
                                }
                            }
                        }
                    }
                } else {
                    items(displayedFeeds, key = { it.feedUrl }) { feed ->
                        val normalized = feed.feedUrl.trim().lowercase().trimEnd('/')
                        val isSubscribed = normalized in uiState.subscribedFeedUrls
                        val isSubscribing = normalized in uiState.subscribingUrls

                        DiscoveredFeedRow(
                            feed = feed,
                            isSubscribed = isSubscribed,
                            isSubscribing = isSubscribing,
                            onSubscribe = { onSubscribe(feed) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoveredFeedRow(
    feed: DiscoveredFeed,
    isSubscribed: Boolean,
    isSubscribing: Boolean,
    onSubscribe: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveSourceAvatar(
                title = feed.title,
                iconUrl = feed.iconUrl,
                size = 44.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = feed.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (feed.isFromOnlineSearch) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Live",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
                if (feed.description.isNotBlank()) {
                    Text(
                        text = feed.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${feed.category} · ${feed.feedUrl}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSubscribed) {
                FilledTonalButton(
                    onClick = {},
                    enabled = false,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Added")
                }
            } else {
                Button(
                    onClick = onSubscribe,
                    enabled = !isSubscribing,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    if (isSubscribing) {
                        Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                            LoadingIndicator(modifier = Modifier.size(16.dp))
                        }
                    } else {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }
    }
}

@Composable
fun CustomRssBottomSheet(
    uiState: PulseUiState,
    onUrlChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onRegionChange: (com.pulsenews.app.domain.model.NewsRegion) -> Unit,
    onValidate: () -> Unit,
    onConfirmAdd: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val healthColors = LocalHealthColors.current
    val validation = uiState.customValidationResult

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Custom RSS Link",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Paste an RSS/Atom URL or any website to auto-discover its feed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            var localUrl by remember { mutableStateOf(uiState.customUrlInput) }
            OutlinedTextField(
                value = localUrl,
                onValueChange = { next ->
                    localUrl = next
                    onUrlChange(next)
                },
                label = { Text("RSS Feed or Website URL") },
                placeholder = { Text("https://example.com/rss.xml") },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                trailingIcon = {
                    if (localUrl.isNotEmpty()) {
                        IconButton(onClick = {
                            localUrl = ""
                            onUrlChange("")
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear URL")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onValidate() }),
                modifier = Modifier.fillMaxWidth()
            )

            FilledTonalButton(
                onClick = onValidate,
                enabled = localUrl.isNotBlank() && !uiState.isValidatingCustomUrl,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isValidatingCustomUrl) {
                    LoadingIndicator(modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Validating & checking feed health…")
                } else {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Validate & Preview Feed")
                }
            }

            if (validation != null) {
                if (validation.parsedFeed != null) {
                    val parsed = validation.parsedFeed
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HealthStatusBadge(
                                    status = validation.healthReport.status,
                                    httpCode = validation.healthReport.httpCode,
                                    latencyMs = validation.healthReport.latencyMs
                                )
                                Text(
                                    text = "${parsed.articles.size} articles found",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                text = "Resolved URL: ${validation.resolvedFeedUrl}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            parsed.articles.firstOrNull()?.let { latest ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "LATEST HEADLINE PREVIEW",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = latest.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            var localTitle by remember(validation.resolvedFeedUrl) {
                                mutableStateOf(uiState.customTitleInput.ifBlank { parsed.title })
                            }
                            OutlinedTextField(
                                value = localTitle,
                                onValueChange = { next ->
                                    localTitle = next
                                    onTitleChange(next)
                                },
                                label = { Text("Display Name") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Region",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                com.pulsenews.app.domain.model.NewsRegion.entries.forEach { region ->
                                    FilterChip(
                                        selected = uiState.customRegionInput == region,
                                        onClick = { onRegionChange(region) },
                                        label = { Text(region.label) },
                                        shape = RoundedCornerShape(50)
                                    )
                                }
                            }

                            Text(
                                text = "Category",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CustomCategories, key = { it }) { cat ->
                                    FilterChip(
                                        selected = uiState.customCategoryInput == cat,
                                        onClick = { onCategoryChange(cat) },
                                        label = { Text(cat) },
                                        shape = RoundedCornerShape(50)
                                    )
                                }
                            }

                            Button(
                                onClick = onConfirmAdd,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add RSS Source")
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = healthColors.errorContainer,
                        contentColor = healthColors.onErrorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Feed Validation Failed",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = validation.healthReport.errorMessage
                                        ?: "Could not parse a valid RSS or Atom feed from this URL.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
