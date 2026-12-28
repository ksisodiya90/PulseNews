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
 * 8 calm, editorial whisper-tint Light palettes:
 * Dialed-back color saturation for effortless long-form scanning, paired with crisp accent ink.
 */
private val LightCardGradients = listOf(
    // 0. Soft Mist Blue
    CardGradientPalette(
        startColor = Color(0xFFF8FAFE),
        endColor = Color(0xFFF1F5FC),
        accent = Color(0xFF2563EB),
        badgeBg = Color(0xFFE4EDFF),
        badgeFg = Color(0xFF1D4ED8),
        borderColor = Color(0xFFD6E2F5),
        titleColor = Color(0xFF111827),
        bodyColor = Color(0xFF475569)
    ),
    // 1. Warm Sand Coral
    CardGradientPalette(
        startColor = Color(0xFFFFFAF7),
        endColor = Color(0xFFFCF3EE),
        accent = Color(0xFFD9532F),
        badgeBg = Color(0xFFFFE8DF),
        badgeFg = Color(0xFFB83B1A),
        borderColor = Color(0xFFF3DDD3),
        titleColor = Color(0xFF1C1917),
        bodyColor = Color(0xFF57534E)
    ),
    // 2. Sage Mist
    CardGradientPalette(
        startColor = Color(0xFFF6FBF9),
        endColor = Color(0xFFEEF7F3),
        accent = Color(0xFF0F766E),
        badgeBg = Color(0xFFDCF4EE),
        badgeFg = Color(0xFF0D635C),
        borderColor = Color(0xFFD0E9E1),
        titleColor = Color(0xFF102420),
        bodyColor = Color(0xFF475E59)
    ),
    // 3. Soft Lavender Paper
    CardGradientPalette(
        startColor = Color(0xFFFAF8FE),
        endColor = Color(0xFFF4F0FC),
        accent = Color(0xFF6D28D9),
        badgeBg = Color(0xFFECE4FF),
        badgeFg = Color(0xFF5B21B6),
        borderColor = Color(0xFFE1D8F5),
        titleColor = Color(0xFF1A1626),
        bodyColor = Color(0xFF524B66)
    ),
    // 4. Warm Ivory Amber
    CardGradientPalette(
        startColor = Color(0xFFFFFCF5),
        endColor = Color(0xFFFBF5E8),
        accent = Color(0xFFB45309),
        badgeBg = Color(0xFFFEF0D1),
        badgeFg = Color(0xFF92400E),
        borderColor = Color(0xFFEEE0C4),
        titleColor = Color(0xFF1F1A11),
        bodyColor = Color(0xFF5C5242)
    ),
    // 5. Blush Linen
    CardGradientPalette(
        startColor = Color(0xFFFFF8FA),
        endColor = Color(0xFFFCF0F4),
        accent = Color(0xFFBE185D),
        badgeBg = Color(0xFFFCE2EC),
        badgeFg = Color(0xFF9D174D),
        borderColor = Color(0xFFF2D5E0),
        titleColor = Color(0xFF21131A),
        bodyColor = Color(0xFF5E4752)
    ),
    // 6. Seafoam Paper
    CardGradientPalette(
        startColor = Color(0xFFF6FBFC),
        endColor = Color(0xFFEDF6F8),
        accent = Color(0xFF0E7490),
        badgeBg = Color(0xFFDDF3F7),
        badgeFg = Color(0xFF0C5F76),
        borderColor = Color(0xFFCFE6EC),
        titleColor = Color(0xFF102127),
        bodyColor = Color(0xFF475C63)
    ),
    // 7. Slate Periwinkle
    CardGradientPalette(
        startColor = Color(0xFFF8F9FE),
        endColor = Color(0xFFF0F2FA),
        accent = Color(0xFF4338CA),
        badgeBg = Color(0xFFE5E7FF),
        badgeFg = Color(0xFF3730A3),
        borderColor = Color(0xFFD8DDF3),
        titleColor = Color(0xFF141729),
        bodyColor = Color(0xFF4C506B)
    )
)

/**
 * 8 refined, low-glare Dark & AMOLED charcoal palettes with whisper-subtle colored tinting
 * and ultra-legible high-contrast typography.
 */
private val DarkCardGradients = listOf(
    // 0. Midnight Slate
    CardGradientPalette(
        startColor = Color(0xFF141A24),
        endColor = Color(0xFF10151E),
        accent = Color(0xFF7CB8FF),
        badgeBg = Color(0xFF1C2C45),
        badgeFg = Color(0xFFD4E7FF),
        borderColor = Color(0xFF24344D),
        titleColor = Color(0xFFF3F6FA),
        bodyColor = Color(0xFFAAB6C8)
    ),
    // 1. Espresso Terracotta
    CardGradientPalette(
        startColor = Color(0xFF1E1715),
        endColor = Color(0xFF171210),
        accent = Color(0xFFFFA585),
        badgeBg = Color(0xFF3B241D),
        badgeFg = Color(0xFFFFE0D4),
        borderColor = Color(0xFF422C25),
        titleColor = Color(0xFFFAF4F2),
        bodyColor = Color(0xFFC2B2AC)
    ),
    // 2. Deep Pine
    CardGradientPalette(
        startColor = Color(0xFF121C1A),
        endColor = Color(0xFF0E1614),
        accent = Color(0xFF5EEAD4),
        badgeBg = Color(0xFF19352F),
        badgeFg = Color(0xFFD1FAF0),
        borderColor = Color(0xFF224039),
        titleColor = Color(0xFFF1FAF7),
        bodyColor = Color(0xFFA7C2BC)
    ),
    // 3. Plum Charcoal
    CardGradientPalette(
        startColor = Color(0xFF1A1624),
        endColor = Color(0xFF14111C),
        accent = Color(0xFFC7B2FF),
        badgeBg = Color(0xFF2F244A),
        badgeFg = Color(0xFFEBE2FF),
        borderColor = Color(0xFF382D54),
        titleColor = Color(0xFFF6F3FC),
        bodyColor = Color(0xFFB7AFC9)
    ),
    // 4. Warm Obsidian
    CardGradientPalette(
        startColor = Color(0xFF1D1A13),
        endColor = Color(0xFF16140F),
        accent = Color(0xFFF6CE66),
        badgeBg = Color(0xFF382E18),
        badgeFg = Color(0xFFFFF0C4),
        borderColor = Color(0xFF42371F),
        titleColor = Color(0xFFFAF7F0),
        bodyColor = Color(0xFFC4BCA8)
    ),
    // 5. Velvet Berry
    CardGradientPalette(
        startColor = Color(0xFF1F151B),
        endColor = Color(0xFF171014),
        accent = Color(0xFFF99EC8),
        badgeBg = Color(0xFF3D1F30),
        badgeFg = Color(0xFFFFDFEE),
        borderColor = Color(0xFF472739),
        titleColor = Color(0xFFFAF2F6),
        bodyColor = Color(0xFFC4AEB9)
    ),
    // 6. Deep Cyan Slate
    CardGradientPalette(
        startColor = Color(0xFF121B1F),
        endColor = Color(0xFF0E1518),
        accent = Color(0xFF6CE2F0),
        badgeBg = Color(0xFF19323B),
        badgeFg = Color(0xFFD6F7FC),
        borderColor = Color(0xFF223D47),
        titleColor = Color(0xFFF1F9FB),
        bodyColor = Color(0xFFA8BFC6)
    ),
    // 7. Indigo Charcoal
    CardGradientPalette(
        startColor = Color(0xFF161826),
        endColor = Color(0xFF11131E),
        accent = Color(0xFFA9B4FF),
        badgeBg = Color(0xFF262A4D),
        badgeFg = Color(0xFFE5E8FF),
        borderColor = Color(0xFF2F345C),
        titleColor = Color(0xFFF3F4FC),
        bodyColor = Color(0xFFB0B4CC)
    )
)

object PlayfulPalette {

    /**
     * Picks a calm, deterministic whisper-tint palette for each article card so the feed feels
     * quietly varied and editorial while remaining 100% stable during scrolling.
     */
    @Composable
    fun cardGradientFor(seed: Long, category: String = ""): CardGradientPalette {
        if (LocalIsMattePastel.current) {
            val cs = MaterialTheme.colorScheme
            return CardGradientPalette(
                startColor = cs.surfaceContainerLow,
                endColor = cs.surfaceContainer,
                accent = cs.primary,
                badgeBg = cs.primaryContainer,
                badgeFg = cs.onPrimaryContainer,
                borderColor = cs.outlineVariant.copy(alpha = 0.72f),
                titleColor = cs.onSurface,
                bodyColor = cs.onSurfaceVariant
            )
        }
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
        val list = if (isDark) DarkCardGradients else LightCardGradients
        val catOffset = when (category.lowercase()) {
            "india" -> 4
            "local" -> 1
            "world" -> 0
            "tech" -> 3
            "science" -> 6
            "business", "markets" -> 2
            "sports" -> 5
            "design" -> 7
            else -> 0
        }
        val index = abs((seed * 31L + catOffset * 3L).toInt()) % list.size
        return list[index]
    }

    @Composable
    fun categoryGradient(category: String): CardGradientPalette {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
        val list = if (isDark) DarkCardGradients else LightCardGradients
        val index = when (category.lowercase()) {
            "india" -> 4
            "local" -> 1
            "world" -> 0
            "tech" -> 3
            "science" -> 6
            "business", "markets" -> 2
            "sports" -> 5
            "design" -> 7
            else -> abs(category.hashCode()) % list.size
        }
        return list[index]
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
