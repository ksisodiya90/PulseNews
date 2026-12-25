package com.pulsenews.app.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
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
import kotlin.math.abs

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
 * 8 joyful, refreshing Light-mode pastel-to-vibrant card gradients with WCAG AAA dark ink.
 */
private val LightCardGradients = listOf(
    // 0. Electric Sky
    CardGradientPalette(
        startColor = Color(0xFFE6F3FF),
        endColor = Color(0xFFD6E6FF),
        accent = Color(0xFF1565D8),
        badgeBg = Color(0xFF1565D8),
        badgeFg = Color(0xFFFFFFFF),
        borderColor = Color(0xFF9AC5FF),
        titleColor = Color(0xFF0D2240),
        bodyColor = Color(0xFF2B466B)
    ),
    // 1. Coral Peach
    CardGradientPalette(
        startColor = Color(0xFFFFEFE6),
        endColor = Color(0xFFFFDFD3),
        accent = Color(0xFFD84315),
        badgeBg = Color(0xFFD84315),
        badgeFg = Color(0xFFFFFFFF),
        borderColor = Color(0xFFFFB496),
        titleColor = Color(0xFF3E1508),
        bodyColor = Color(0xFF6B3624)
    ),
    // 2. Emerald Mint
    CardGradientPalette(
        startColor = Color(0xFFE4FAF0),
        endColor = Color(0xFFCFF4E4),
        accent = Color(0xFF047857),
        badgeBg = Color(0xFF047857),
        badgeFg = Color(0xFFFFFFFF),
        borderColor = Color(0xFF8BE2BC),
        titleColor = Color(0xFF063325),
        bodyColor = Color(0xFF215745)
    ),
    // 3. Violet Bloom
    CardGradientPalette(
        startColor = Color(0xFFF3ECFF),
        endColor = Color(0xFFE7DAFF),
        accent = Color(0xFF6D28D9),
        badgeBg = Color(0xFF6D28D9),
        badgeFg = Color(0xFFFFFFFF),
        borderColor = Color(0xFFC7A8FF),
        titleColor = Color(0xFF26104D),
        bodyColor = Color(0xFF4D327A)
    ),
    // 4. Warm Marigold
    CardGradientPalette(
        startColor = Color(0xFFFFF7DC),
        endColor = Color(0xFFFFECC0),
        accent = Color(0xFFB45309),
        badgeBg = Color(0xFFB45309),
        badgeFg = Color(0xFFFFFFFF),
        borderColor = Color(0xFFFCD074),
        titleColor = Color(0xFF3B2104),
        bodyColor = Color(0xFF694418)
    ),
    // 5. Rose Berry
    CardGradientPalette(
        startColor = Color(0xFFFFEAF2),
        endColor = Color(0xFFFFD6E7),
        accent = Color(0xFFBE185D),
        badgeBg = Color(0xFFBE185D),
        badgeFg = Color(0xFFFFFFFF),
        borderColor = Color(0xFFFF9FC7),
        titleColor = Color(0xFF420A23),
        bodyColor = Color(0xFF6E2948)
    ),
    // 6. Aqua Lagoon
    CardGradientPalette(
        startColor = Color(0xFFE3FBF8),
        endColor = Color(0xFFCBF5F0),
        accent = Color(0xFF0E7490),
        badgeBg = Color(0xFF0E7490),
        badgeFg = Color(0xFFFFFFFF),
        borderColor = Color(0xFF7FDCE8),
        titleColor = Color(0xFF07313D),
        bodyColor = Color(0xFF205361)
    ),
    // 7. Indigo Twilight
    CardGradientPalette(
        startColor = Color(0xFFEBEEFF),
        endColor = Color(0xFFDCE1FF),
        accent = Color(0xFF4338CA),
        badgeBg = Color(0xFF4338CA),
        badgeFg = Color(0xFFFFFFFF),
        borderColor = Color(0xFFA7B2FF),
        titleColor = Color(0xFF171645),
        bodyColor = Color(0xFF383873)
    )
)

/**
 * 8 rich, luminous jewel-tone gradients designed for Dark & AMOLED Pure Black screens
 * with crisp high-contrast light ink and glowing borders.
 */
private val DarkCardGradients = listOf(
    // 0. Electric Sky Night
    CardGradientPalette(
        startColor = Color(0xFF10223D),
        endColor = Color(0xFF0B172B),
        accent = Color(0xFF6BB5FF),
        badgeBg = Color(0xFF1A4E8A),
        badgeFg = Color(0xFFE2F1FF),
        borderColor = Color(0xFF2B6CB0),
        titleColor = Color(0xFFF0F6FF),
        bodyColor = Color(0xFFB5CCE8)
    ),
    // 1. Coral Sunset Night
    CardGradientPalette(
        startColor = Color(0xFF361912),
        endColor = Color(0xFF21100C),
        accent = Color(0xFFFF9B73),
        badgeBg = Color(0xFF8C3114),
        badgeFg = Color(0xFFFFE7DC),
        borderColor = Color(0xFFB54826),
        titleColor = Color(0xFFFFF2EC),
        bodyColor = Color(0xFFE5BEB0)
    ),
    // 2. Emerald Forest Night
    CardGradientPalette(
        startColor = Color(0xFF0D2E23),
        endColor = Color(0xFF081D16),
        accent = Color(0xFF5EEAD4),
        badgeBg = Color(0xFF0F634A),
        badgeFg = Color(0xFFD6FFF2),
        borderColor = Color(0xFF1A8767),
        titleColor = Color(0xFFECFFF7),
        bodyColor = Color(0xFFB0DEC9)
    ),
    // 3. Violet Bloom Night
    CardGradientPalette(
        startColor = Color(0xFF251540),
        endColor = Color(0xFF170D29),
        accent = Color(0xFFC4A7FF),
        badgeBg = Color(0xFF562B9C),
        badgeFg = Color(0xFFF0E6FF),
        borderColor = Color(0xFF7B48CC),
        titleColor = Color(0xFFF6F0FF),
        bodyColor = Color(0xFFCEBFE8)
    ),
    // 4. Warm Amber Night
    CardGradientPalette(
        startColor = Color(0xFF33240C),
        endColor = Color(0xFF1F1608),
        accent = Color(0xFFFCD34D),
        badgeBg = Color(0xFF855309),
        badgeFg = Color(0xFFFFF4D1),
        borderColor = Color(0xFFB87816),
        titleColor = Color(0xFFFFF9E6),
        bodyColor = Color(0xFFE5D1A1)
    ),
    // 5. Rose Berry Night
    CardGradientPalette(
        startColor = Color(0xFF381326),
        endColor = Color(0xFF210B17),
        accent = Color(0xFFFF8BC2),
        badgeBg = Color(0xFF8F1C52),
        badgeFg = Color(0xFFFFE3F0),
        borderColor = Color(0xFFC23276),
        titleColor = Color(0xFFFFF0F7),
        bodyColor = Color(0xFFE5B8CE)
    ),
    // 6. Aqua Lagoon Night
    CardGradientPalette(
        startColor = Color(0xFF0C2D36),
        endColor = Color(0xFF071C22),
        accent = Color(0xFF67E8F9),
        badgeBg = Color(0xFF0E6075),
        badgeFg = Color(0xFFD9FAFF),
        borderColor = Color(0xFF1B86A1),
        titleColor = Color(0xFFECFDFF),
        bodyColor = Color(0xFFB0DCE3)
    ),
    // 7. Indigo Twilight Night
    CardGradientPalette(
        startColor = Color(0xFF1A1E45),
        endColor = Color(0xFF10132E),
        accent = Color(0xFFA5B4FC),
        badgeBg = Color(0xFF373594),
        badgeFg = Color(0xFFE8EAFF),
        borderColor = Color(0xFF5555C7),
        titleColor = Color(0xFFF0F2FF),
        bodyColor = Color(0xFFC0C6EB)
    )
)

object PlayfulPalette {

    /**
     * Picks a distinct, deterministic colorful gradient for each article card so every card
     * feels vibrant and refreshing while remaining 100% stable during scrolling.
     */
    @Composable
    fun cardGradientFor(seed: Long, category: String = ""): CardGradientPalette {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
        val list = if (isDark) DarkCardGradients else LightCardGradients
        val catOffset = when (category.lowercase()) {
            "india" -> 4        // Marigold / Saffron warmth
            "local" -> 1        // Coral Peach
            "world" -> 0        // Electric Sky
            "tech" -> 3         // Violet Bloom
            "science" -> 6      // Aqua Lagoon
            "business" -> 2     // Emerald Mint
            "sports" -> 5       // Rose Berry
            "design" -> 7       // Indigo Twilight
            else -> 0
        }
        // Blend category tone + article ID so cards still vary vibrantly across the feed!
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
            "business" -> 2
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
        "business" -> Icons.Rounded.BusinessCenter
        "sports" -> Icons.Rounded.SportsCricket
        "design" -> Icons.Rounded.Brush
        "all" -> Icons.Rounded.AutoAwesome
        else -> Icons.Rounded.Newspaper
    }

    @Composable
    fun cheerfulAccentBrush(): Brush {
        val cs = MaterialTheme.colorScheme
        return Brush.horizontalGradient(
            listOf(
                Color(0xFF3B82F6),
                Color(0xFF8B5CF6),
                Color(0xFFEC4899),
                Color(0xFFF97316),
                cs.primary
            )
        )
    }
}

/**
 * Playful Material 3 Expressive gradient icon medallion clipped in a decorative shape.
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
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(startColor, endColor))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Juicy 120Hz Material 3 Expressive spring-bounce click modifier with subtle haptic feedback.
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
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
 * Playful popping bookmark button with expressive spring scale burst and haptic tick.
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

    LaunchedEffect(isBookmarked) {
        if (isBookmarked) {
            popScale.snapTo(0.75f)
            popScale.animateTo(
                targetValue = 1.28f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
    }

    IconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(iconSize + 10.dp)
                .clip(CircleShape)
                .background(if (isBookmarked) activeTint.copy(alpha = 0.18f) else Color.Transparent),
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
