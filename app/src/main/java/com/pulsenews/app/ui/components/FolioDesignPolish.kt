package com.pulsenews.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pulsenews.app.ui.theme.innerTopHighlight
import com.pulsenews.app.ui.theme.playfulGentleFloat
import com.pulsenews.app.ui.theme.softTintedShadow

private val SEARCH_STOP_WORDS = setOf(
    "about", "after", "again", "against", "among", "around", "because", "before", "being",
    "between", "breaking", "could", "daily", "during", "every", "first", "found", "from",
    "great", "hours", "india", "indian", "latest", "major", "makes", "making", "might",
    "month", "months", "never", "news", "other", "people", "report", "reports", "says",
    "second", "should", "since", "state", "still", "story", "their", "there", "these",
    "thing", "things", "think", "third", "those", "three", "through", "today", "under",
    "update", "updates", "watch", "week", "weeks", "where", "which", "while", "world",
    "would", "year", "years", "yours", "ahead", "amid", "back", "best", "down", "high",
    "into", "just", "know", "last", "like", "live", "long", "look", "more", "most",
    "much", "must", "need", "next", "only", "over", "part", "plan", "post", "real",
    "said", "same", "show", "some", "soon", "take", "than", "that", "them", "then",
    "they", "this", "time", "told", "took", "turn", "very", "want", "what", "when",
    "will", "with", "work"
)

private val DEFAULT_FALLBACK_TOPICS = listOf(
    "Markets", "Tech", "AI", "Cricket", "Economy", "Space", "Climate", "Science"
)

/**
 * Extracts recurring meaningful headline topics from the user's loaded articles so
 * Smart Search is always populated with relevant 1-tap suggestions instead of an empty state.
 */
fun extractTrendingFeedKeywords(
    titles: List<String>,
    maxCount: Int = 8
): List<String> {
    if (titles.isEmpty()) return DEFAULT_FALLBACK_TOPICS.take(maxCount)

    val counts = LinkedHashMap<String, Pair<Int, String>>()
    val tokenRegex = Regex("[A-Za-z][A-Za-z0-9'-]{2,}")

    titles.take(80).forEach { title ->
        val seenInTitle = HashSet<String>()
        tokenRegex.findAll(title).forEach { match ->
            val raw = match.value.trim('\'', '-')
            val lower = raw.lowercase()
            if (lower.length < 3 || lower in SEARCH_STOP_WORDS) return@forEach
            val isAcronym = raw.length in 2..5 && raw.all { it.isUpperCase() }
            val isMeaningfulWord = isAcronym || lower.length >= 4
            if (!isMeaningfulWord || !seenInTitle.add(lower)) return@forEach

            val display = if (isAcronym) raw else raw.replaceFirstChar { it.uppercaseChar() }
            val prev = counts[lower]
            counts[lower] = if (prev == null) 1 to display else (prev.first + 1) to prev.second
        }
    }

    val ranked = counts.entries
        .filter { it.value.first >= 2 }
        .sortedByDescending { it.value.first }
        .map { it.value.second }
        .take(maxCount)

    return if (ranked.size >= 3) ranked else (ranked + DEFAULT_FALLBACK_TOPICS).distinct().take(maxCount)
}

/**
 * Smart Search Companion Strip — shows Recent Searches plus live Trending Topics from the feed
 * so the search state is immediately helpful instead of blank.
 */
@Composable
fun SmartSearchCompanionStrip(
    recentSearches: List<String>,
    trendingKeywords: List<String>,
    currentQuery: String,
    onSelectQuery: (String) -> Unit,
    onClearRecent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (recentSearches.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = cs.onSurface.copy(alpha = 0.64f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Recent",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface.copy(alpha = 0.64f)
                    )
                }
                TextButton(
                    onClick = onClearRecent,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("Clear", style = MaterialTheme.typography.labelSmall)
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(recentSearches, key = { "rec_$it" }) { recent ->
                    FilterChip(
                        selected = currentQuery.equals(recent, ignoreCase = true),
                        onClick = { onSelectQuery(recent) },
                        label = { Text(recent) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }

        if (currentQuery.isBlank() && trendingKeywords.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TrendingUp,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Trending in your feed",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface.copy(alpha = 0.64f)
                )
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(trendingKeywords, key = { "trend_$it" }) { topic ->
                    FilterChip(
                        selected = false,
                        onClick = { onSelectQuery(topic) },
                        label = { Text(topic) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }
    }
}

/**
 * Breathing 8pt-grid Skeleton Shimmer Feed — replaces bare spinners on initial load
 * to reduce negative wait peaks and keep visual continuity with real story cards.
 */
@Composable
fun FolioSkeletonFeedList(
    subtitle: String,
    topPadding: Dp,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "skeletonPulse")
    val shimmerAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerAlpha"
    )
    val placeholderColor = cs.surfaceContainerHighest.copy(alpha = shimmerAlpha)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topPadding,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "skel_caption") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurface.copy(alpha = 0.72f)
                )
            }
        }

        items(3, key = { "skel_card_$it" }) { idx ->
            Surface(
                shape = if (idx == 0) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.06f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .padding(if (idx == 0) 0.dp else 12.dp)
                            .clip(if (idx == 0) RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) else MaterialTheme.shapes.medium)
                            .background(placeholderColor)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(112.dp)
                                .height(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(placeholderColor)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(placeholderColor)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.74f)
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(placeholderColor)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.5f)
                                .height(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(placeholderColor)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Peak-End Rule Closure Card at the bottom of the Today feed:
 * celebrates completion, affirms the user's reading habit, and offers calm next actions.
 */
@Composable
fun FeedClosureCard(
    editionTitle: String,
    storyCount: Int,
    streakDays: Int,
    onOpenDigest: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val cardShape = RoundedCornerShape(28.dp)

    Surface(
        shape = cardShape,
        color = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.12f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .softTintedShadow(elevation = 8.dp, shape = cardShape, tint = cs.primary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .playfulGentleFloat(amplitudeDp = 3f)
                    .clip(MaterialShapes.Sunny.toShape())
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "You're all caught up",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = cs.onSurface
                )
                val habitNote = if (streakDays >= 2) {
                    "$storyCount stories in $editionTitle · $streakDays-day reading streak"
                } else {
                    "$storyCount stories in $editionTitle · You showed up today"
                }
                Text(
                    text = habitNote,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    textAlign = TextAlign.Center,
                    color = cs.onSurface.copy(alpha = 0.68f)
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenDigest,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Daily Digest", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Refresh", maxLines = 1)
                }
            }
        }
    }
}

/**
 * Peak-End Rule Closure Card at the end of every full article in ArticleReaderScreen:
 * replaces an abrupt dead-end with a rewarding milestone card & thumb-zone actions.
 */
@Composable
fun ArticleFinishedClosureCard(
    sourceTitle: String,
    readTimeMinutes: Int,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onBackToFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val cardShape = RoundedCornerShape(28.dp)
    val pillShape = RoundedCornerShape(50)

    Surface(
        shape = cardShape,
        color = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.14f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .softTintedShadow(elevation = 8.dp, shape = cardShape, tint = cs.primary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(MaterialShapes.SoftBurst.toShape())
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Story complete",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = cs.onSurface
                )
                Text(
                    text = "$readTimeMinutes min read · Published by $sourceTitle",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    textAlign = TextAlign.Center,
                    color = cs.onSurface.copy(alpha = 0.68f)
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onToggleBookmark,
                    shape = pillShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBookmarked) "Saved" else "Save", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = pillShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share", maxLines = 1)
                }
            }

            Button(
                onClick = onBackToFeed,
                shape = pillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .innerTopHighlight(pillShape, alpha = 0.20f)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Back to Headlines", fontWeight = FontWeight.Bold)
            }
        }
    }
}
