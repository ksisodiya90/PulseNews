package com.pulsenews.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsenews.app.data.remote.MarketDataService
import com.pulsenews.app.domain.model.MarketAssetType
import com.pulsenews.app.domain.model.MarketQuote
import com.pulsenews.app.domain.model.MarketWatchItem
import com.pulsenews.app.ui.theme.bouncyClickable
import com.pulsenews.app.ui.util.Formatters
import java.util.Locale

private val PositiveLight = Color(0xFF0E8A5F)
private val PositiveDark = Color(0xFF4ADE80)
private val NegativeLight = Color(0xFFD13B47)
private val NegativeDark = Color(0xFFFF7B85)
private val GoldAccentLight = Color(0xFFB5780B)
private val GoldAccentDark = Color(0xFFF6C65B)
private val SilverAccentLight = Color(0xFF56657A)
private val SilverAccentDark = Color(0xFFBAC8DC)

@Composable
fun MarketTickerStrip(
    watchlist: List<MarketWatchItem>,
    quotesBySymbol: Map<String, MarketQuote>,
    isRefreshing: Boolean,
    onQuoteClick: (MarketWatchItem, MarketQuote?) -> Unit,
    onRefreshMarkets: () -> Unit,
    onOpenCustomize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val pulseTransition = rememberInfiniteTransition(label = "marketLivePulse")
            val pulseScale by pulseTransition.animateFloat(
                initialValue = 0.85f,
                targetValue = 1.65f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "pulseScale"
            )
            val pulseAlpha by pulseTransition.animateFloat(
                initialValue = 0.55f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "pulseAlpha"
            )
            val liveColor = if (isRefreshing) cs.primary else Color(0xFF10B981)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.size(14.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size((8f * pulseScale).dp)
                            .clip(CircleShape)
                            .background(liveColor.copy(alpha = pulseAlpha))
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(liveColor)
                    )
                }
                Text(
                    text = "Markets & Bullion",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurfaceVariant
                )
                if (isRefreshing) {
                    LoadingIndicator(modifier = Modifier.size(16.dp))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = cs.primary.copy(alpha = 0.06f),
                    contentColor = cs.onSurfaceVariant,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .size(36.dp)
                        .bouncyClickable(pressedScale = 0.92f, onClick = onRefreshMarkets)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh prices",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = cs.primaryContainer.copy(alpha = 0.88f),
                    contentColor = cs.onPrimaryContainer,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.14f)),
                    modifier = Modifier.bouncyClickable(pressedScale = 0.93f, onClick = onOpenCustomize)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Watchlist",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(watchlist, key = { it.symbol }) { item ->
                MarketTickerCard(
                    item = item,
                    quote = quotesBySymbol[item.symbol],
                    onClick = { onQuoteClick(item, quotesBySymbol[item.symbol]) }
                )
            }

            item(key = "add_more_ticker") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerLow,
                    contentColor = cs.primary,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .height(88.dp)
                        .bouncyClickable(pressedScale = 0.94f, onClick = onOpenCustomize)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(MaterialShapes.Clover4Leaf.toShape())
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Customize watchlist",
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Edit List",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketTickerCard(
    item: MarketWatchItem,
    quote: MarketQuote?,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    val posColor = if (isDark) PositiveDark else PositiveLight
    val negColor = if (isDark) NegativeDark else NegativeLight
    val deltaColor = when {
        quote == null -> cs.onSurfaceVariant
        quote.isPositive -> posColor
        else -> negColor
    }

    val (badgeIcon, badgeColor, badgeShape) = assetVisualStyle(item, isDark)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.08f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .width(160.dp)
            .height(88.dp)
            .bouncyClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(badgeShape)
                            .background(badgeColor.copy(alpha = if (isDark) 0.24f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = item.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (item.unitLabel.isNotBlank()) {
                    Text(
                        text = "/${item.unitLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurface.copy(alpha = 0.56f),
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val priceText = quote?.let {
                        MarketDataService.formatPrice(it.price, item.currencySymbol)
                    } ?: "—"

                    AnimatedContent(
                        targetState = priceText,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tickerPrice"
                    ) { txt ->
                        Text(
                            text = txt,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val pctText = quote?.let {
                        val arrow = if (it.isPositive) "▲" else "▼"
                        val sign = if (it.isPositive) "+" else ""
                        "$arrow $sign${String.format(Locale.US, "%.2f", it.changePercent)}%"
                    } ?: "Tap to sync"

                    Text(
                        text = pctText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = deltaColor,
                        maxLines = 1
                    )
                }

                if (quote != null && quote.sparkline.size >= 2) {
                    MiniSparkline(
                        points = quote.sparkline,
                        lineColor = deltaColor,
                        modifier = Modifier
                            .width(40.dp)
                            .height(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MiniSparkline(
    points: List<Double>,
    lineColor: Color,
    strokeWidthDp: Float = 2f,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    Canvas(modifier = modifier) {
        val min = points.minOrNull() ?: return@Canvas
        val max = points.maxOrNull() ?: return@Canvas
        val range = (max - min).takeIf { it > 0.00001 } ?: 1.0
        val padY = size.height * 0.12f
        val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normalized = ((value - min) / range).toFloat()
            val y = size.height - padY - (normalized * usableH)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == points.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.22f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(
                width = strokeWidthDp.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        // Highlight latest point with a crisp dot
        val lastNorm = ((points.last() - min) / range).toFloat()
        val lastY = size.height - padY - (lastNorm * usableH)
        drawCircle(
            color = lineColor,
            radius = (strokeWidthDp + 1.2f).dp.toPx(),
            center = Offset(size.width, lastY)
        )
    }
}

@Composable
fun MarketQuoteDetailSheet(
    item: MarketWatchItem,
    quote: MarketQuote?,
    onRefresh: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    val posColor = if (isDark) PositiveDark else PositiveLight
    val negColor = if (isDark) NegativeDark else NegativeLight
    val deltaColor = if (quote?.isPositive != false) posColor else negColor
    val (badgeIcon, badgeColor, badgeShape) = assetVisualStyle(item, isDark)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(badgeShape)
                        .background(badgeColor.copy(alpha = if (isDark) 0.24f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface
                    )
                    Text(
                        text = buildString {
                            append(item.symbol)
                            if (item.exchange.isNotBlank()) append(" · ${item.exchange}")
                            if (item.unitLabel.isNotBlank()) append(" · per ${item.unitLabel}")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            if (quote != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = MarketDataService.formatPrice(quote.price, item.currencySymbol),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = deltaColor.copy(alpha = 0.14f),
                        contentColor = deltaColor
                    ) {
                        val sign = if (quote.isPositive) "+" else ""
                        Text(
                            text = "${if (quote.isPositive) "▲" else "▼"} $sign${String.format(Locale.US, "%.2f", quote.changePercent)}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                if (quote.sparkline.size >= 2) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "5-Day Trend",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant
                            )
                            MiniSparkline(
                                points = quote.sparkline,
                                lineColor = deltaColor,
                                strokeWidthDp = 3f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "5D Low: ${MarketDataService.formatPrice(quote.sparkline.min(), item.currencySymbol)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Text(
                                    text = "5D High: ${MarketDataService.formatPrice(quote.sparkline.max(), item.currencySymbol)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Updated ${Formatters.relativeTime(quote.updatedAt)} · Indicative market data",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Quote not loaded yet. Tap Refresh to fetch live pricing.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Refresh")
                }
                OutlinedButton(
                    onClick = {
                        onRemove()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Remove")
                }
            }
        }
    }
}

@Composable
fun MarketWatchlistSheet(
    showMarketTicker: Boolean,
    watchlist: List<MarketWatchItem>,
    searchQuery: String,
    searchResults: List<MarketWatchItem>,
    isSearching: Boolean,
    onToggleShowTicker: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddItem: (MarketWatchItem) -> Unit,
    onRemoveItem: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    var selectedTypeFilter by remember { mutableStateOf<MarketAssetType?>(null) }

    val pinnedSymbols = remember(watchlist) { watchlist.map { it.symbol.uppercase() }.toSet() }
    val displayedResults = remember(searchResults, selectedTypeFilter, searchQuery) {
        if (searchQuery.isBlank() && selectedTypeFilter != null) {
            searchResults.filter { it.assetType == selectedTypeFilter }
        } else {
            searchResults
        }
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
                        text = "Market & Bullion Watchlist",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Pin Gold, Silver, indices & stocks to your top ticker",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // Show/Hide Toggle Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show Ticker on Today Feed",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Text(
                            text = "${watchlist.size} items pinned",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Switch(checked = showMarketTicker, onCheckedChange = onToggleShowTicker)
                }
            }

            // Active Pinned Items Row
            if (watchlist.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Pinned on Ticker",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant
                    )
                    TextButton(onClick = onResetDefaults) {
                        Text("Reset Defaults")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(watchlist, key = { "pin_${it.symbol}" }) { item ->
                        InputChip(
                            selected = true,
                            onClick = { onRemoveItem(item.symbol) },
                            label = { Text(item.shortLabel, fontWeight = FontWeight.SemiBold) },
                            trailingIcon = {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Remove ${item.shortLabel}",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            // Search Stocks / Indices / Metals (synchronous local state avoids async IME scrambling)
            var localQuery by remember { mutableStateOf(searchQuery) }
            OutlinedTextField(
                value = localQuery,
                onValueChange = { next ->
                    localQuery = next
                    onSearchQueryChange(next)
                },
                placeholder = { Text("Search \"TCS\", \"Gold\", \"NASDAQ\", \"NVDA\"…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (isSearching) {
                        LoadingIndicator(modifier = Modifier.size(22.dp))
                    } else if (localQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            localQuery = ""
                            onSearchQueryChange("")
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

            // Type filter chips when not actively searching
            if (localQuery.isBlank()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "filter_all") {
                        FilterChip(
                            selected = selectedTypeFilter == null,
                            onClick = { selectedTypeFilter = null },
                            label = { Text("All") },
                            shape = RoundedCornerShape(50)
                        )
                    }
                    items(MarketAssetType.entries, key = { it.name }) { type ->
                        FilterChip(
                            selected = selectedTypeFilter == type,
                            onClick = { selectedTypeFilter = if (selectedTypeFilter == type) null else type },
                            label = { Text(type.label) },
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayedResults, key = { it.symbol }) { item ->
                    val isPinned = item.symbol.uppercase() in pinnedSymbols
                    val (badgeIcon, badgeColor, badgeShape) = assetVisualStyle(item, isDark)
                    val btnBg by animateColorAsState(
                        if (isPinned) cs.secondaryContainer else cs.primaryContainer,
                        label = "watchBtnBg"
                    )
                    val btnFg by animateColorAsState(
                        if (isPinned) cs.onSecondaryContainer else cs.onPrimaryContainer,
                        label = "watchBtnFg"
                    )

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(badgeShape)
                                    .background(badgeColor.copy(alpha = if (isDark) 0.24f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(19.dp))
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(item.symbol)
                                        if (item.exchange.isNotBlank()) append(" · ${item.exchange}")
                                        if (item.unitLabel.isNotBlank()) append(" · /${item.unitLabel}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = btnBg,
                                contentColor = btnFg,
                                modifier = Modifier.bouncyClickable(pressedScale = 0.90f) {
                                    if (isPinned) onRemoveItem(item.symbol) else onAddItem(item)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPinned) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isPinned) "Pinned" else "Add",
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
private fun assetVisualStyle(
    item: MarketWatchItem,
    isDark: Boolean
): Triple<ImageVector, Color, androidx.compose.ui.graphics.Shape> {
    val cs = MaterialTheme.colorScheme
    return when {
        item.isGoldInr10g || item.symbol.equals("GC=F", true) -> Triple(
            Icons.Rounded.Diamond,
            if (isDark) GoldAccentDark else GoldAccentLight,
            MaterialShapes.Sunny.toShape()
        )
        item.isSilverInrKg || item.symbol.equals("SI=F", true) -> Triple(
            Icons.Rounded.Diamond,
            if (isDark) SilverAccentDark else SilverAccentLight,
            MaterialShapes.Cookie9Sided.toShape()
        )
        item.assetType == MarketAssetType.INDEX -> Triple(
            Icons.AutoMirrored.Rounded.ShowChart,
            cs.primary,
            MaterialShapes.Clover4Leaf.toShape()
        )
        item.assetType == MarketAssetType.FOREX || item.assetType == MarketAssetType.CRYPTO -> Triple(
            Icons.Rounded.CurrencyExchange,
            cs.tertiary,
            MaterialShapes.SoftBurst.toShape()
        )
        else -> Triple(
            Icons.AutoMirrored.Rounded.TrendingUp,
            cs.secondary,
            MaterialShapes.Cookie9Sided.toShape()
        )
    }
}
