package com.pulsenews.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Captures each article card's exact live screen bounds across any layout
 * (Big List, Small List, Uniform Grid, Pinterest Staggered Grid, Saved) without triggering recomposition.
 */
@Stable
class ArticleBoundsRegistry {
    private val map = HashMap<Long, Rect>(64)

    fun update(articleId: Long, rect: Rect) {
        if (rect.width > 0f && rect.height > 0f) {
            map[articleId] = rect
        }
    }

    fun get(articleId: Long): Rect? = map[articleId]
}

@Composable
fun rememberArticleBoundsRegistry(): ArticleBoundsRegistry = remember { ArticleBoundsRegistry() }

fun Modifier.trackArticleBounds(
    registry: ArticleBoundsRegistry,
    articleId: Long
): Modifier = this.onGloballyPositioned { coords ->
    if (coords.isAttached) {
        registry.update(articleId, coords.boundsInRoot())
    }
}

data class ActiveArticleTransform(
    val articleId: Long,
    val fallbackRect: Rect?,
    val sourceCornerDp: Float
)

/**
 * Fluid Material 3 Container Transform Overlay:
 * Expands an article card from its exact on-screen rectangle (width, height, position, corner radius)
 * to full-screen Reader Mode using 120fps spring physics, and smoothly shrinks it right back
 * into the exact article card block when navigating back (button or Android system Back gesture).
 */
@Composable
fun ExpandableArticleContainerOverlay(
    transform: ActiveArticleTransform,
    boundsRegistry: ArticleBoundsRegistry,
    onProgressChanged: (Float) -> Unit,
    onDismissFinished: () -> Unit,
    content: @Composable (onRequestClose: () -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val progress = remember(transform.articleId) { Animatable(0f) }
    var isClosing by remember(transform.articleId) { mutableStateOf(false) }

    fun triggerClose() {
        if (isClosing) return
        isClosing = true
        scope.launch {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.90f,
                    stiffness = 430f
                )
            )
            onProgressChanged(0f)
            onDismissFinished()
        }
    }

    BackHandler(enabled = true) {
        triggerClose()
    }

    LaunchedEffect(transform.articleId) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.86f,
                stiffness = 380f
            )
        )
    }

    val p = progress.value.coerceIn(0f, 1f)
    LaunchedEffect(p) {
        onProgressChanged(p)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val fullWidthPx = with(density) { maxWidth.toPx() }
        val fullHeightPx = with(density) { maxHeight.toPx() }

        val targetRect = boundsRegistry.get(transform.articleId)
            ?: transform.fallbackRect
            ?: Rect(
                left = fullWidthPx * 0.1f,
                top = fullHeightPx * 0.35f,
                right = fullWidthPx * 0.9f,
                bottom = fullHeightPx * 0.65f
            )

        val currentLeft = lerp(targetRect.left, 0f, p)
        val currentTop = lerp(targetRect.top, 0f, p)
        val currentWidthPx = lerp(targetRect.width.coerceAtLeast(1f), fullWidthPx, p)
        val currentHeightPx = lerp(targetRect.height.coerceAtLeast(1f), fullHeightPx, p)
        val currentCornerDp = lerp(transform.sourceCornerDp, 0f, p).dp

        val currentWidthDp = with(density) { currentWidthPx.toDp() }
        val currentHeightDp = with(density) { currentHeightPx.toDp() }

        val containerColor = lerp(
            MaterialTheme.colorScheme.surfaceContainerLow,
            MaterialTheme.colorScheme.background,
            p
        )

        // Subtle dark scrim behind the expanding card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (p * 0.52f).coerceIn(0f, 0.52f)))
        )

        // Morphing Container Surface
        Surface(
            modifier = Modifier
                .offset { IntOffset(currentLeft.roundToInt(), currentTop.roundToInt()) }
                .size(width = currentWidthDp, height = currentHeightDp)
                .clip(RoundedCornerShape(currentCornerDp)),
            shape = RoundedCornerShape(currentCornerDp),
            color = containerColor,
            contentColor = MaterialTheme.colorScheme.onBackground,
            shadowElevation = (16f * (1f - kotlin.math.abs(p - 0.5f) * 2f).coerceAtLeast(0f)).dp
        ) {
            val contentAlpha = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = contentAlpha }
            ) {
                content { triggerClose() }
            }
        }
    }
}
