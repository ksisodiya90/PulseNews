package com.pulsenews.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.pulsenews.app.domain.model.ThemeMode
import com.pulsenews.app.ui.viewmodel.NewsScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Silky 120Hz GPU-accelerated dynamic ambient mesh background.
 * Smoothly cross-fades organic aurora orbs based on the active screen, news scope, and theme mode,
 * while preserving ultra-crisp text readability and deep OLED blacks in AMOLED mode.
 */
@Composable
fun DynamicAmbientBackground(
    enabled: Boolean,
    currentRoute: String?,
    selectedScope: NewsScope,
    themeMode: ThemeMode,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    val isAmoled = themeMode == ThemeMode.AMOLED

    if (!enabled) {
        Box(modifier = modifier.fillMaxSize().background(cs.background))
        return
    }

    // Choose calm, mood-matched aurora tint pairs per tab & news scope
    val (targetOrb1, targetOrb2, targetOrb3) = when {
        currentRoute == "flip" -> Triple(
            Color(0xFF4F46E5), // Editorial Indigo
            Color(0xFF0EA5E9), // Luminous Sky
            Color(0xFFF97316)  // Warm Coral Glow
        )
        currentRoute == "saved" -> Triple(
            Color(0xFFEC4899), // Rose
            Color(0xFFF97316), // Warm Amber
            cs.primary
        )
        currentRoute == "settings" -> Triple(
            Color(0xFF0F766E), // Sage Emerald
            Color(0xFF4338CA), // Indigo
            cs.tertiary
        )
        currentRoute == "sources" -> Triple(
            Color(0xFF0E7490), // Cyan Teal
            Color(0xFF2563EB), // Cobalt
            cs.secondary
        )
        selectedScope == NewsScope.INDIA -> Triple(
            Color(0xFFD97706), // Saffron Gold
            Color(0xFFEA580C), // Warm Terracotta
            Color(0xFF0F766E)  // Emerald accent
        )
        selectedScope == NewsScope.INTERNATIONAL -> Triple(
            Color(0xFF0284C7), // Ocean Sky
            Color(0xFF4338CA), // Deep Cobalt
            Color(0xFF0D9488)  // Lagoon Teal
        )
        selectedScope == NewsScope.LOCAL -> Triple(
            Color(0xFFD9532F), // Local Coral
            Color(0xFFF59E0B), // Marigold
            Color(0xFFDB2777)  // Berry
        )
        else -> Triple(
            cs.primary,
            cs.tertiary,
            cs.secondary
        )
    }

    val orb1 by animateColorAsState(targetOrb1, animationSpec = tween(950), label = "orb1Color")
    val orb2 by animateColorAsState(targetOrb2, animationSpec = tween(950), label = "orb2Color")
    val orb3 by animateColorAsState(targetOrb3, animationSpec = tween(950), label = "orb3Color")

    val infiniteTransition = rememberInfiniteTransition(label = "ambientAurora")
    val phase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase1"
    )
    val phase2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "phase2"
    )

    // Calibrated subtle intensities so foreground cards & text always stay effortless to read
    val alphaPrimary = when {
        isAmoled -> 0.085f
        isDark -> 0.16f
        else -> 0.11f
    }
    val alphaSecondary = when {
        isAmoled -> 0.065f
        isDark -> 0.13f
        else -> 0.09f
    }
    val alphaTertiary = when {
        isAmoled -> 0.055f
        isDark -> 0.10f
        else -> 0.075f
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val c1 = Offset(
            x = w * (0.22f + 0.16f * cos(phase1)),
            y = h * (0.14f + 0.09f * sin(phase1))
        )
        val r1 = w * 0.85f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb1.copy(alpha = alphaPrimary), Color.Transparent),
                center = c1,
                radius = r1
            ),
            radius = r1,
            center = c1
        )

        val c2 = Offset(
            x = w * (0.82f + 0.14f * sin(phase2)),
            y = h * (0.48f + 0.12f * cos(phase2))
        )
        val r2 = w * 0.80f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb2.copy(alpha = alphaSecondary), Color.Transparent),
                center = c2,
                radius = r2
            ),
            radius = r2,
            center = c2
        )

        val c3 = Offset(
            x = w * (0.35f + 0.20f * sin(phase1 * 0.7f)),
            y = h * (0.86f + 0.08f * cos(phase2 * 0.8f))
        )
        val r3 = w * 0.78f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb3.copy(alpha = alphaTertiary), Color.Transparent),
                center = c3,
                radius = r3
            ),
            radius = r3,
            center = c3
        )
    }
}
