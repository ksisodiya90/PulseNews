package com.pulsenews.app.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class CardGradientPalette(
    val startColor: Color,
    val endColor: Color,
    val accent: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val borderColor: Color,
    val titleColor: Color,
    val bodyColor: Color
) {
    val brush: Brush get() = Brush.linearGradient(listOf(startColor, endColor))
}

/**
 * Cohesive, theme-unified surface & accent palette resolver.
 * Derives every card surface, badge, border, and ink color strictly from the active
 * [MaterialTheme.colorScheme] so colors stay calm and consistent across the entire app.
 */
object PlayfulPalette {

    @Composable
    fun cardGradientFor(seed: Long, category: String = ""): CardGradientPalette {
        val cs = MaterialTheme.colorScheme
        return CardGradientPalette(
            startColor = cs.surfaceContainerLow,
            endColor = cs.surfaceContainer,
            accent = cs.primary,
            badgeBg = cs.secondaryContainer,
            badgeFg = cs.onSecondaryContainer,
            borderColor = cs.outlineVariant.copy(alpha = 0.65f),
            titleColor = cs.onSurface,
            bodyColor = cs.onSurfaceVariant
        )
    }

    @Composable
    fun categoryGradient(category: String): CardGradientPalette {
        val cs = MaterialTheme.colorScheme
        return CardGradientPalette(
            startColor = cs.surfaceContainerLow,
            endColor = cs.surfaceContainer,
            accent = cs.primary,
            badgeBg = cs.primaryContainer,
            badgeFg = cs.onPrimaryContainer,
            borderColor = cs.outlineVariant.copy(alpha = 0.65f),
            titleColor = cs.onSurface,
            bodyColor = cs.onSurfaceVariant
        )
    }

    fun categoryIcon(category: String): ImageVector = when (category.lowercase()) {
        "india" -> Icons.Rounded.Flag
        "local" -> Icons.Rounded.LocationOn
        "world" -> Icons.Rounded.Public
        "tech" -> Icons.Rounded.Memory
        "science" -> Icons.Rounded.Science
        "business", "markets" -> Icons.Rounded.BusinessCenter
        "sports" -> Icons.Rounded.SportsCricket
        "design" -> Icons.Rounded.Brush
        "all" -> Icons.Rounded.AutoAwesome
        else -> Icons.Rounded.Newspaper
    }

    /**
     * Refined theme-harmonized accent brush (calmer than rainbow, crisp in Light & Dark).
     */
    @Composable
    fun cheerfulAccentBrush(): Brush {
        val cs = MaterialTheme.colorScheme
        return Brush.horizontalGradient(
            listOf(cs.primary, cs.tertiary, cs.secondary)
        )
    }

    /**
     * Playful, warm greeting based on the user's local hour of day.
     */
    fun timeOfDayGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late-night read"
        }
    }

    /**
     * Cycles through playful Material 3 Expressive organic shapes deterministically.
     */
    @Composable
    fun expressiveShapeFor(seed: Int): Shape = when (abs(seed) % 5) {
        0 -> MaterialShapes.Cookie9Sided.toShape()
        1 -> MaterialShapes.Clover4Leaf.toShape()
        2 -> MaterialShapes.SoftBurst.toShape()
        3 -> MaterialShapes.Sunny.toShape()
        else -> MaterialShapes.Pill.toShape()
    }
}

/**
 * Refined Material 3 Expressive icon medallion with dialed-back tonal softness and playful shape.
 * Optionally spins/bounces playfully on tap!
 */
@Composable
fun ColorfulIconBadge(
    icon: ImageVector,
    startColor: Color,
    endColor: Color,
    iconTint: Color = Color.White,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = MaterialShapes.Cookie9Sided.toShape(),
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    // Soften saturated tones slightly for a calmer, modern editorial look
    val softStart = if (isDark) startColor.copy(alpha = 0.24f) else startColor.copy(alpha = 0.14f)
    val softEnd = if (isDark) endColor.copy(alpha = 0.30f) else endColor.copy(alpha = 0.20f)
    val resolvedTint = if (iconTint == Color.White) {
        if (isDark) startColor.copy(alpha = 0.95f) else startColor
    } else {
        iconTint
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(softStart, softEnd))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Playful interactive Material 3 Expressive emblem that wiggles & rotates with bouncy spring
 * physics whenever [triggerKey] changes or the user taps it!
 */
@Composable
fun PlayfulSpinningEmblem(
    icon: ImageVector,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    triggerKey: Any? = null,
    size: Dp = 42.dp,
    iconSize: Dp = 21.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var tapCount by remember { mutableIntStateOf(0) }
    val rotation = remember { Animatable(0f) }
    val bounce = remember { Animatable(1f) }

    LaunchedEffect(triggerKey, tapCount) {
        if (tapCount > 0 || triggerKey != null) {
            bounce.snapTo(0.86f)
            rotation.animateTo(
                targetValue = rotation.value + 45f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            bounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable {
            tapCount++
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    } else {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) {
            tapCount++
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            }
            .then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer { rotationZ = rotation.value }
                .clip(shape)
                .background(containerColor)
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Gentle floating breathing modifier for playful empty states and decorative accents.
 */
fun Modifier.playfulGentleFloat(amplitudeDp: Float = 5f): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "gentleFloat")
    val offsetY by transition.animateFloat(
        initialValue = -amplitudeDp,
        targetValue = amplitudeDp,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val rot by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatRot"
    )
    this.graphicsLayer {
        translationY = offsetY * density
        rotationZ = rot
    }
}

/**
 * Juicy 120Hz Material 3 Expressive spring-bounce click modifier with lively tactile squish
 * and subtle haptic tick.
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.955f,
    hapticOnClick: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bouncyPressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            if (hapticOnClick) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        }
}

/**
 * Playful popping bookmark button with expressive spring scale burst,
 * celebratory 6-dot sparkle burst ring, and tactile haptic click!
 */
@Composable
fun PlayfulBookmarkButton(
    isBookmarked: Boolean,
    activeTint: Color,
    inactiveTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp
) {
    val haptic = LocalHapticFeedback.current
    val popScale = remember { Animatable(1f) }
    val sparkProgress = remember { Animatable(0f) }
    var userTriggered by remember { mutableIntStateOf(0) }

    LaunchedEffect(userTriggered) {
        if (userTriggered > 0 && isBookmarked) {
            sparkProgress.snapTo(0.01f)
            popScale.snapTo(0.70f)
            popScale.animateTo(
                targetValue = 1.32f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
    }

    LaunchedEffect(userTriggered) {
        if (userTriggered > 0 && isBookmarked) {
            sparkProgress.snapTo(0f)
            sparkProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
            )
            sparkProgress.snapTo(0f)
        }
    }

    IconButton(
        onClick = {
            userTriggered++
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.size(iconSize + 18.dp),
            contentAlignment = Alignment.Center
        ) {
            // Celebratory sparkle dots burst on save
            val p = sparkProgress.value
            if (p > 0.01f && p < 0.99f) {
                Canvas(modifier = Modifier.size(iconSize + 18.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = size.minDimension * 0.48f
                    val radius = maxRadius * (0.35f + 0.65f * p)
                    val dotAlpha = (1f - p).coerceIn(0f, 1f)
                    val dotRadius = 2.6.dp.toPx() * (1f - 0.55f * p)
                    for (i in 0 until 6) {
                        val angle = (i * 60.0 - 30.0) * PI / 180.0
                        val x = center.x + (radius * cos(angle)).toFloat()
                        val y = center.y + (radius * sin(angle)).toFloat()
                        drawCircle(
                            color = activeTint.copy(alpha = dotAlpha),
                            radius = dotRadius,
                            center = Offset(x, y)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(iconSize + 10.dp)
                    .clip(CircleShape)
                    .background(if (isBookmarked) activeTint.copy(alpha = 0.14f) else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isBookmarked) "Remove bookmark" else "Save story",
                    tint = if (isBookmarked) activeTint else inactiveTint,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            scaleX = popScale.value
                            scaleY = popScale.value
                        }
                )
            }
        }
    }
}

/**
 * Strict 8-point grid spacing tokens (divisible by 4 or 8) for consistent visual rhythm.
 */
object FolioSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
}

/**
 * Soft background/brand-matched shadow instead of harsh pure-black drop shadows.
 */
fun Modifier.softTintedShadow(
    elevation: Dp,
    shape: Shape,
    tint: Color
): Modifier = composed {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val resolvedTint = if (isDark) tint.copy(alpha = 0.45f) else tint.copy(alpha = 0.28f)
    this.shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = resolvedTint,
        spotColor = resolvedTint,
        clip = false
    )
}

/**
 * Subtle translucent top-edge highlight that gives primary CTAs and floating pills tactile depth.
 */
fun Modifier.innerTopHighlight(
    shape: Shape,
    alpha: Float = 0.22f
): Modifier = composed {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val topAlpha = if (isDark) alpha * 0.65f else alpha
    this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = topAlpha),
                    0.32f to Color.Transparent,
                    1.0f to Color.Transparent
                )
            )
        )
}

/**
 * Vanity-Mirror identity tagline celebrating who the reader is rather than raw counts alone.
 */
fun readerPersonaInsight(
    streakDays: Int,
    totalReadCount: Int,
    totalMinutesRead: Int
): String {
    val avgMin = if (totalReadCount > 0) totalMinutesRead / totalReadCount else 0
    return when {
        streakDays >= 7 -> "Dedicated Daily Briefing Reader · $streakDays-day streak"
        avgMin >= 5 && totalReadCount >= 3 -> "Deep-Dive Thinker · prefers thoughtful long reads"
        totalReadCount >= 15 -> "Sharp News Curator · always ahead of the curve"
        streakDays >= 2 -> "Building a Calm Reading Habit · $streakDays days strong"
        else -> "Mindful Reader · you showed up today"
    }
}

