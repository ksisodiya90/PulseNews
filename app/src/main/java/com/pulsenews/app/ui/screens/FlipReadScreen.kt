package com.pulsenews.app.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.domain.engine.NewsIntelligenceEngine
import com.pulsenews.app.domain.engine.StoryCluster
import com.pulsenews.app.domain.model.FlipAnimationStyle
import com.pulsenews.app.ui.components.ArticleBoundsRegistry
import com.pulsenews.app.ui.components.AudioMiniPlayerBar
import com.pulsenews.app.ui.components.CompareCoverageSheet
import com.pulsenews.app.ui.components.ExpressiveEmptyState
import com.pulsenews.app.ui.components.ExpressiveSourceAvatar
import com.pulsenews.app.ui.components.trackArticleBounds
import com.pulsenews.app.ui.theme.PlayfulBookmarkButton
import com.pulsenews.app.ui.theme.PlayfulPalette
import com.pulsenews.app.ui.theme.bouncyClickable
import com.pulsenews.app.ui.util.ArticleAudioController
import com.pulsenews.app.ui.util.Formatters
import com.pulsenews.app.ui.util.rememberAdaptiveImageModel
import com.pulsenews.app.ui.viewmodel.NewsScope
import com.pulsenews.app.ui.viewmodel.PulseUiState
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun FlipReadScreen(
    uiState: PulseUiState,
    boundsRegistry: ArticleBoundsRegistry,
    audioController: ArticleAudioController,
    showStyleSheet: Boolean,
    onOpenStyleSheet: () -> Unit,
    onDismissStyleSheet: () -> Unit,
    onFlipStyleSelected: (FlipAnimationStyle) -> Unit,
    onScopeSelected: (NewsScope) -> Unit,
    onOpenCityPicker: () -> Unit,
    onRefresh: () -> Unit,
    onArticleClick: (article: ArticleEntity, cornerDp: Float) -> Unit,
    onBookmarkClick: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    settingsBadgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var unreadOnly by remember { mutableStateOf(false) }
    var selectedClusterForCompare by remember { mutableStateOf<StoryCluster?>(null) }

    val flipClusters = remember(uiState.storyClusters, unreadOnly) {
        val base = uiState.storyClusters
        if (unreadOnly) base.filter { !it.lead.isRead } else base
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { flipClusters.size.coerceAtLeast(1) }
    )

    // Keep pager cleanly in range when filter changes
    LaunchedEffect(flipClusters.size, uiState.selectedScope, unreadOnly) {
        if (flipClusters.isNotEmpty() && pagerState.currentPage >= flipClusters.size) {
            pagerState.scrollToPage(0)
        }
    }

    // Subtle mechanical haptic tick on card snap in Flip Clock & Flipboard modes
    var lastSettledPage by remember { mutableStateOf(0) }
    LaunchedEffect(pagerState.settledPage, uiState.flipAnimationStyle) {
        if (pagerState.settledPage != lastSettledPage) {
            lastSettledPage = pagerState.settledPage
            if (uiState.flipAnimationStyle == FlipAnimationStyle.FLIP_CLOCK ||
                uiState.flipAnimationStyle == FlipAnimationStyle.FLIPBOARD
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    val activeIndex = pagerState.currentPage.coerceIn(0, (flipClusters.size - 1).coerceAtLeast(0))
    val progressFraction by animateFloatAsState(
        targetValue = if (flipClusters.isEmpty()) 0f else (activeIndex + 1).toFloat() / flipClusters.size.toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "flipProgress"
    )

    val bottomClearance = navBarBottom + if (audioController.isActive) 156.dp else 94.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusBarTop + 8.dp, bottom = bottomClearance)
        ) {
            // Compact Top Floating Controls: Scope, Unread filter, Counter, Style & Settings
            FlipTopControlBar(
                selectedScope = uiState.selectedScope,
                selectedCity = uiState.selectedCity,
                unreadOnly = unreadOnly,
                currentIndex = if (flipClusters.isEmpty()) 0 else activeIndex + 1,
                totalCount = flipClusters.size,
                progressFraction = progressFraction,
                flipStyle = uiState.flipAnimationStyle,
                isRefreshing = uiState.isRefreshing,
                settingsBadgeCount = settingsBadgeCount,
                onScopeSelected = { newScope ->
                    onScopeSelected(newScope)
                    scope.launch { pagerState.scrollToPage(0) }
                },
                onOpenCityPicker = onOpenCityPicker,
                onToggleUnreadOnly = {
                    unreadOnly = !unreadOnly
                    scope.launch { pagerState.scrollToPage(0) }
                },
                onOpenStyleSheet = onOpenStyleSheet,
                onRefresh = onRefresh,
                onOpenSettings = onOpenSettings
            )

            Spacer(Modifier.height(6.dp))

            if (flipClusters.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.Flip,
                        title = if (unreadOnly) "You're all caught up!" else "No stories ready to flip",
                        subtitle = if (unreadOnly) {
                            "Every story in this edition has been read. Switch back to All stories or pull fresh headlines."
                        } else {
                            "Tap refresh or switch editions above to load fresh floating story cards."
                        },
                        actionLabel = if (unreadOnly) "Show All Stories" else "Refresh Feeds",
                        onAction = {
                            if (unreadOnly) unreadOnly = false else onRefresh()
                        }
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapPositionalThreshold = 0.24f
                    )
                    val pageSpacingDp = 12.dp
                    val pageSpacingPx = with(density) { pageSpacingDp.toPx() }
                    val deckPeekPx = with(density) { 14.dp.toPx() }
                    val bottomCardPad = if (uiState.flipAnimationStyle == FlipAnimationStyle.CARD_DECK) 22.dp else 8.dp

                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        flingBehavior = flingBehavior,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomCardPad),
                        pageSpacing = pageSpacingDp,
                        key = { index -> flipClusters.getOrNull(index)?.lead?.id ?: index.toLong() },
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val cluster = flipClusters[page]
                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        val absOffset = abs(pageOffset)
                        val style = uiState.flipAnimationStyle

                        // Critical: later pages in Compose VerticalPager draw on top by default.
                        // Explicit zIndex guarantees the active/outgoing card stays strictly in front
                        // of upcoming stacked or unfolding cards with zero ghosting or bleed-through.
                        val pageZIndex = when (style) {
                            FlipAnimationStyle.CARD_DECK,
                            FlipAnimationStyle.FLIPBOARD -> -page.toFloat()
                            FlipAnimationStyle.FLIP_CLOCK -> if (absOffset < 0.5f) 10f - absOffset else 0f
                            FlipAnimationStyle.REELS -> 2f - absOffset.coerceAtMost(2f)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(pageZIndex)
                                .graphicsLayer {
                                    val stride = size.height + pageSpacingPx
                                    when (style) {
                                        FlipAnimationStyle.FLIPBOARD -> {
                                            cameraDistance = 14f * density.density
                                            if (pageOffset >= 0f) {
                                                // Active/outgoing card folds smoothly upward in 3D like Flipboard
                                                transformOrigin = TransformOrigin(0.5f, 0.20f)
                                                rotationX = (pageOffset * 68f).coerceIn(0f, 88f)
                                                val sc = (1f - pageOffset * 0.08f).coerceIn(0.86f, 1f)
                                                scaleX = sc
                                                scaleY = sc
                                                alpha = (1f - pageOffset * 1.15f).coerceIn(0f, 1f)
                                            } else {
                                                // Next card sits cleanly behind active card and unfolds as top folds away
                                                val depth = -pageOffset
                                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                                                translationY = pageOffset * stride
                                                val sc = (1f - depth.coerceAtMost(1f) * 0.07f).coerceIn(0.92f, 1f)
                                                scaleX = sc
                                                scaleY = sc
                                                rotationX = (-depth * 14f).coerceIn(-18f, 0f)
                                                alpha = if (depth > 1.05f) 0f else 1f
                                            }
                                        }

                                        FlipAnimationStyle.FLIP_CLOCK -> {
                                            cameraDistance = 11f * density.density
                                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                                            // Anchor card strictly in the clock frame using exact stride
                                            translationY = pageOffset * stride
                                            rotationX = (pageOffset * 180f).coerceIn(-90f, 90f)
                                            val sc = (1f - absOffset.coerceAtMost(0.5f) * 0.06f).coerceIn(0.94f, 1f)
                                            scaleX = sc
                                            scaleY = sc
                                            // Crisp mechanical snap: hidden once edge-on past 90 deg
                                            alpha = if (absOffset >= 0.5f) 0f else 1f
                                        }

                                        FlipAnimationStyle.REELS -> {
                                            // Silky Instagram Reels vertical momentum glide & subtle scale
                                            val clamped = absOffset.coerceAtMost(1.2f)
                                            val sc = (1f - clamped * 0.045f).coerceIn(0.92f, 1f)
                                            scaleX = sc
                                            scaleY = sc
                                            alpha = (1f - clamped * 0.22f).coerceIn(0.55f, 1f)
                                        }

                                        FlipAnimationStyle.CARD_DECK -> {
                                            cameraDistance = 16f * density.density
                                            if (pageOffset >= 0f) {
                                                // Top card peels naturally upward with slight lift
                                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                                                val sc = (1f - pageOffset * 0.04f).coerceIn(0.92f, 1f)
                                                scaleX = sc
                                                scaleY = sc
                                                alpha = (1f - pageOffset * 1.05f).coerceIn(0f, 1f)
                                            } else {
                                                // Upcoming card stacks cleanly BEHIND active card with a crisp 14dp bottom lip
                                                val depth = -pageOffset
                                                if (depth > 1.35f) {
                                                    alpha = 0f
                                                } else {
                                                    val d = depth.coerceIn(0f, 1f)
                                                    transformOrigin = TransformOrigin(0.5f, 1.0f)
                                                    val sc = 1f - d * 0.06f
                                                    scaleX = sc
                                                    scaleY = sc
                                                    translationY = pageOffset * stride + d * deckPeekPx
                                                    alpha = 1f
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                            FlipFloatingStoryCard(
                                cluster = cluster,
                                noImageMode = uiState.noImageMode,
                                dataSaverMode = uiState.dataSaverMode,
                                colorfulCards = uiState.colorfulCards,
                                readerUseSerif = uiState.readerUseSerif,
                                flipStyle = style,
                                foldShadeFraction = when (style) {
                                    FlipAnimationStyle.FLIPBOARD -> (absOffset.coerceAtMost(1f) * 0.42f)
                                    FlipAnimationStyle.FLIP_CLOCK -> (absOffset.coerceAtMost(0.5f) * 0.72f)
                                    FlipAnimationStyle.CARD_DECK -> if (pageOffset < 0f) ((-pageOffset).coerceAtMost(1f) * 0.24f) else 0f
                                    FlipAnimationStyle.REELS -> 0f
                                },
                                showSwipeHint = page == 0 && flipClusters.size > 1 && pagerState.settledPage == 0,
                                audioController = audioController,
                                onReadFullStory = { onArticleClick(cluster.lead, 32f) },
                                onBookmarkClick = { onBookmarkClick(cluster.lead.id) },
                                onCompareCoverage = if (cluster.outletCount >= 2) {
                                    { selectedClusterForCompare = cluster }
                                } else null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .trackArticleBounds(boundsRegistry, cluster.lead.id)
                            )
                        }
                    }
                }
            }
        }

        // Floating Audio Mini-Player above bottom dock when narrating
        AnimatedVisibility(
            visible = audioController.isActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = navBarBottom + 86.dp)
        ) {
            AudioMiniPlayerBar(audioController = audioController)
        }
    }

    if (showStyleSheet) {
        FlipStylePickerSheet(
            selectedStyle = uiState.flipAnimationStyle,
            onSelect = { style ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onFlipStyleSelected(style)
                onDismissStyleSheet()
            },
            onDismiss = onDismissStyleSheet
        )
    }

    selectedClusterForCompare?.let { cluster ->
        CompareCoverageSheet(
            cluster = cluster,
            onOpenArticle = { art -> onArticleClick(art, 28f) },
            onDismiss = { selectedClusterForCompare = null }
        )
    }
}

@Composable
private fun FlipTopControlBar(
    selectedScope: NewsScope,
    selectedCity: String,
    unreadOnly: Boolean,
    currentIndex: Int,
    totalCount: Int,
    progressFraction: Float,
    flipStyle: FlipAnimationStyle,
    isRefreshing: Boolean,
    settingsBadgeCount: Int,
    onScopeSelected: (NewsScope) -> Unit,
    onOpenCityPicker: () -> Unit,
    onToggleUnreadOnly: () -> Unit,
    onOpenStyleSheet: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Top row: Brand pill + story counter + Animation style switcher + Refresh + Settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = cs.surfaceContainerHigh.copy(alpha = 0.92f),
                contentColor = cs.onSurface,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flip,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Flip",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface
                    )
                    if (totalCount > 0) {
                        Text(
                            text = "$currentIndex / $totalCount",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Instant Animation Style Pill
            Surface(
                shape = RoundedCornerShape(50),
                color = cs.primaryContainer.copy(alpha = 0.94f),
                contentColor = cs.onPrimaryContainer,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)),
                modifier = Modifier.bouncyClickable(pressedScale = 0.94f, onClick = onOpenStyleSheet)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = flipStyleIcon(flipStyle),
                        contentDescription = "Change flip animation",
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = flipStyle.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            Surface(
                onClick = onRefresh,
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = 0.92f),
                contentColor = cs.onSurface,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh stories",
                        tint = if (isRefreshing) cs.primary else cs.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                onClick = onOpenSettings,
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = 0.92f),
                contentColor = cs.onSurface,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = if (settingsBadgeCount > 0) cs.primary else cs.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Second compact row: Quick Edition pills + Unread Only pill
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "unread_toggle") {
                FlipMiniChip(
                    label = if (unreadOnly) "Unread Only" else "Unread",
                    selected = unreadOnly,
                    accent = cs.tertiary,
                    onClick = onToggleUnreadOnly
                )
            }
            item(key = "scope_all") {
                FlipMiniChip(
                    label = "All",
                    selected = selectedScope == NewsScope.ALL,
                    onClick = { onScopeSelected(NewsScope.ALL) }
                )
            }
            item(key = "scope_india") {
                FlipMiniChip(
                    label = "India",
                    selected = selectedScope == NewsScope.INDIA,
                    onClick = { onScopeSelected(NewsScope.INDIA) }
                )
            }
            item(key = "scope_world") {
                FlipMiniChip(
                    label = "World",
                    selected = selectedScope == NewsScope.INTERNATIONAL,
                    onClick = { onScopeSelected(NewsScope.INTERNATIONAL) }
                )
            }
            item(key = "scope_local") {
                FlipMiniChip(
                    label = selectedCity,
                    selected = selectedScope == NewsScope.LOCAL,
                    icon = Icons.Rounded.LocationOn,
                    onClick = {
                        if (selectedScope == NewsScope.LOCAL) onOpenCityPicker()
                        else onScopeSelected(NewsScope.LOCAL)
                    }
                )
            }
        }

        // Ultra-slim reading progress ribbon
        if (totalCount > 1) {
            LinearProgressIndicator(
                progress = { progressFraction },
                color = cs.primary,
                trackColor = cs.surfaceContainerHighest.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun FlipMiniChip(
    label: String,
    selected: Boolean,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) accent.copy(alpha = 0.18f) else cs.surfaceContainerHigh.copy(alpha = 0.78f),
        contentColor = if (selected) accent else cs.onSurfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent.copy(alpha = 0.50f) else cs.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier.bouncyClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FlipFloatingStoryCard(
    cluster: StoryCluster,
    noImageMode: Boolean,
    dataSaverMode: Boolean,
    colorfulCards: Boolean,
    readerUseSerif: Boolean,
    flipStyle: FlipAnimationStyle,
    foldShadeFraction: Float,
    showSwipeHint: Boolean,
    audioController: ArticleAudioController,
    onReadFullStory: () -> Unit,
    onBookmarkClick: () -> Unit,
    onCompareCoverage: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val article = cluster.lead
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val palette = PlayfulPalette.cardGradientFor(article.id, article.sourceCategory)

    val cardBgBrush = if (colorfulCards) {
        Brush.verticalGradient(listOf(palette.startColor, palette.endColor))
    } else {
        Brush.verticalGradient(listOf(cs.surfaceContainerLow, cs.surfaceContainer))
    }
    val cardBorder = if (colorfulCards) palette.borderColor else cs.outlineVariant.copy(alpha = 0.45f)
    val titleColor = if (colorfulCards) palette.titleColor else cs.onSurface
    val bodyColor = if (colorfulCards) palette.bodyColor else cs.onSurfaceVariant
    val accentColor = if (colorfulCards) palette.accent else cs.primary
    val badgeBg = if (colorfulCards) palette.badgeBg else cs.secondaryContainer
    val badgeFg = if (colorfulCards) palette.badgeFg else cs.onSecondaryContainer

    val briefText = remember(article.id, article.summary, article.fullContentText) {
        buildFlipCardBrief(article)
    }
    val isNarratingThis = audioController.isActive && audioController.currentTitle == article.title

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = if (colorfulCards) palette.startColor else cs.surfaceContainerLow,
        tonalElevation = 6.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cardBgBrush)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. Hero Visual Section (or crisp editorial accent header in No-Image Mode)
                if (!noImageMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.42f)
                            .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    ) {
                        val imageModel = rememberAdaptiveImageModel(
                            url = article.imageUrl,
                            dataSaverMode = dataSaverMode,
                            isHero = true
                        )
                        if (imageModel != null) {
                            AsyncImage(
                                model = imageModel,
                                contentDescription = article.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            // Calm editorial gradient fallback when RSS item has no hero image
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                accentColor.copy(alpha = 0.85f),
                                                cs.primary.copy(alpha = 0.72f),
                                                cs.tertiary.copy(alpha = 0.65f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(74.dp)
                                        .clip(MaterialShapes.SoftBurst.toShape())
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Newspaper,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }

                        // Subtle dark bottom scrim for high-contrast floating pills over any photo
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                                    )
                                )
                        )

                        // Top-left category badge + Top-right offline ready badge
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.56f),
                                contentColor = Color.White
                            ) {
                                Text(
                                    text = article.sourceCategory.ifBlank { "Top Story" },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }

                            if (article.fullContentFetched) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = cs.primaryContainer.copy(alpha = 0.94f),
                                    contentColor = cs.onPrimaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.OfflinePin, contentDescription = null, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "Offline Ready",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom-left time + read duration overlay on hero
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.50f),
                                contentColor = Color.White
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = "${Formatters.relativeTime(article.publishedAt)} · ${article.readTimeMinutes.coerceAtLeast(1)} min read",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Clean typography header strip in No-Image Mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeBg,
                            contentColor = badgeFg
                        ) {
                            Text(
                                text = article.sourceCategory.ifBlank { "Top Story" },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            text = "${Formatters.relativeTime(article.publishedAt)} · ${article.readTimeMinutes.coerceAtLeast(1)} min",
                            style = MaterialTheme.typography.labelMedium,
                            color = bodyColor
                        )
                    }
                }

                // 2. Editorial Headline, Concise Brief & Action Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(if (noImageMode) 1f else 0.58f)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Source Attribution Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExpressiveSourceAvatar(
                                title = article.sourceTitle,
                                iconUrl = null,
                                size = 28.dp
                            )
                            Text(
                                text = article.sourceTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (!article.isRead) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                            }
                        }

                        // Bold Editorial Headline (inherits unified app-wide font)
                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 29.sp
                            ),
                            color = titleColor,
                            maxLines = if (noImageMode) 5 else 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Easy-to-Read Concise Story Brief (inherits unified app-wide font)
                        if (briefText.isNotBlank()) {
                            Text(
                                text = briefText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineHeight = 22.sp
                                ),
                                color = bodyColor,
                                maxLines = if (noImageMode) 9 else 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Multi-Source Cluster Compare Pill (if 2+ outlets covered this story)
                        if (onCompareCoverage != null && cluster.outletCount >= 2) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = badgeBg,
                                contentColor = badgeFg,
                                modifier = Modifier.bouncyClickable(pressedScale = 0.94f, onClick = onCompareCoverage)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Compare ${cluster.outletCount} outlets · ${cluster.outletNames.take(2).joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Action Bar inside Card: "Read Full Story" + Listen + Bookmark + Share
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onReadFullStory,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Read Full Story",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            // Instant TTS Listen Button
                            Surface(
                                shape = CircleShape,
                                color = if (isNarratingThis) accentColor.copy(alpha = 0.20f) else cs.surfaceContainerHighest.copy(alpha = 0.80f),
                                contentColor = if (isNarratingThis) accentColor else titleColor,
                                modifier = Modifier
                                    .size(42.dp)
                                    .bouncyClickable(pressedScale = 0.90f) {
                                        if (isNarratingThis) {
                                            audioController.stop()
                                        } else {
                                            audioController.startNarration(
                                                title = article.title,
                                                paragraphs = listOf(
                                                    "${article.sourceTitle}. ${article.title}.",
                                                    briefText.ifBlank { article.summary }
                                                )
                                            )
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isNarratingThis) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (isNarratingThis) "Stop listening" else "Listen to story",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Bookmark with Playful Sparkle Burst
                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerHighest.copy(alpha = 0.80f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    PlayfulBookmarkButton(
                                        isBookmarked = article.isBookmarked,
                                        activeTint = accentColor,
                                        inactiveTint = bodyColor,
                                        onClick = onBookmarkClick,
                                        iconSize = 20.dp
                                    )
                                }
                            }

                            // Clean Excerpt Share
                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerHighest.copy(alpha = 0.80f),
                                contentColor = titleColor,
                                modifier = Modifier
                                    .size(42.dp)
                                    .bouncyClickable(pressedScale = 0.90f) {
                                        val shareBody = NewsIntelligenceEngine.formatCleanQuoteShare(
                                            quoteText = briefText.ifBlank { NewsIntelligenceEngine.conciseTakeaway(article) },
                                            articleTitle = article.title,
                                            sourceTitle = article.sourceTitle,
                                            articleUrl = article.link,
                                            includeCleanLink = true
                                        )
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, article.title)
                                            putExtra(Intent.EXTRA_TEXT, shareBody)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(intent, "Share story"))
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share clean excerpt",
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        // Gentle upward swipe cue on card 0
                        if (showSwipeHint) {
                            SwipeUpHintPill(tint = bodyColor)
                        }
                    }
                }
            }

            // Mechanical Split-Flap Center Hinge Line & Notches (only in Flip Clock mode!)
            if (flipStyle == FlipAnimationStyle.FLIP_CLOCK) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(7.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                            .background(Color.Black.copy(alpha = 0.28f))
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.5.dp)
                            .background(Color.Black.copy(alpha = 0.14f))
                    )
                    Box(
                        modifier = Modifier
                            .width(7.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp))
                            .background(Color.Black.copy(alpha = 0.28f))
                    )
                }
            }

            // Realistic 3D fold shading overlay during active Flipboard / Flip Clock / Deck motion
            if (foldShadeFraction > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = foldShadeFraction))
                )
            }
        }
    }
}

@Composable
private fun SwipeUpHintPill(tint: Color) {
    val transition = rememberInfiniteTransition(label = "swipeHint")
    val bounceY by transition.animateFloat(
        initialValue = 2f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swipeHintY"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowUp,
            contentDescription = null,
            tint = tint.copy(alpha = 0.72f),
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { translationY = bounceY }
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = "Swipe up for next story",
            style = MaterialTheme.typography.labelSmall,
            color = tint.copy(alpha = 0.72f)
        )
    }
}

@Composable
private fun FlipStylePickerSheet(
    selectedStyle: FlipAnimationStyle,
    onSelect: (FlipAnimationStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(MaterialShapes.Sunny.toShape())
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesomeMotion,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column {
                    Text(
                        text = "Flip Animation Style",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Switch card transition physics anytime",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            FlipAnimationStyle.entries.forEach { style ->
                val isSelected = style == selectedStyle
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isSelected) cs.primaryContainer else cs.surfaceContainerLow,
                    contentColor = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) cs.primary.copy(alpha = 0.55f) else cs.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bouncyClickable(pressedScale = 0.97f) { onSelect(style) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) cs.primary else cs.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = flipStyleIcon(style),
                                contentDescription = null,
                                tint = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = style.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) cs.onPrimaryContainer.copy(alpha = 0.82f)
                                else cs.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = cs.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun flipStyleIcon(style: FlipAnimationStyle): ImageVector = when (style) {
    FlipAnimationStyle.FLIPBOARD -> Icons.Rounded.Flip
    FlipAnimationStyle.FLIP_CLOCK -> Icons.Rounded.ViewCarousel
    FlipAnimationStyle.REELS -> Icons.Rounded.SwipeVertical
    FlipAnimationStyle.CARD_DECK -> Icons.Rounded.Layers
}

/**
 * Distills an easy-to-scan 2–3 sentence news brief (~280–340 chars) from extracted article text
 * or RSS summary so readers immediately grasp the story inside a single floating card.
 */
internal fun buildFlipCardBrief(article: ArticleEntity): String {
    val extracted = article.fullContentText
    val raw = when {
        article.fullContentFetched && !extracted.isNullOrBlank() && extracted.length > 140 -> {
            extracted
                .split("\n\n")
                .map { it.trim() }
                .filter { it.length >= 45 && !it.startsWith("[GALLERY:") && !it.startsWith("[VIDEO:") && !it.startsWith("http") }
                .take(2)
                .joinToString(" ")
        }
        else -> article.summary
    }
    val cleaned = raw
        .replace(Regex("<[^>]+>"), " ")
        .replace(Regex("\\s+"), " ")
        .replace(Regex("(?i)(read more|continue reading|click here).*$"), "")
        .trim()

    if (cleaned.length <= 320) return cleaned

    // Prefer ending cleanly on a sentence boundary within 320 chars
    val slice = cleaned.take(320)
    val lastSentenceEnd = maxOf(slice.lastIndexOf(". "), slice.lastIndexOf("! "), slice.lastIndexOf("? "))
    return if (lastSentenceEnd >= 120) {
        slice.substring(0, lastSentenceEnd + 1).trim()
    } else {
        val lastSpace = slice.lastIndexOf(' ')
        if (lastSpace >= 120) slice.substring(0, lastSpace).trimEnd(',', ';', ':') + "…"
        else "$slice…"
    }
}
