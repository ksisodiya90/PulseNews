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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import com.pulsenews.app.domain.model.ThemeMode
import com.pulsenews.app.ui.theme.LocalIsMattePastel
import com.pulsenews.app.ui.viewmodel.NewsScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Silky 120Hz GPU-accelerated dynamic ambient mesh background with optional iPhone 15-style
 * matte color-infused paper/glass film grain.
 * Automatically shifts into ultra-calm, desaturated chalky washes for Matte Pastel themes
 * while preserving deep OLED blacks in AMOLED mode.
 */
@Composable
fun DynamicAmbientBackground(
    enabled: Boolean,
    matteGrainEnabled: Boolean,
    currentRoute: String?,
    selectedScope: NewsScope,
    themeMode: ThemeMode,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    val isAmoled = themeMode == ThemeMode.AMOLED
    val isMattePastel = LocalIsMattePastel.current
    val grainBrush = rememberMatteGrainBrush()

    if (!enabled) {
        Box(modifier = modifier.fillMaxSize().background(cs.background)) {
            if (matteGrainEnabled) {
                MatteGrainCanvas(
                    brush = grainBrush,
                    alpha = grainAlpha(isDark = isDark, isAmoled = isAmoled, isMattePastel = isMattePastel)
                )
            }
        }
        return
    }

    // Choose calm, mood-matched aurora tint pairs (ultra-dull chalky matte wash for iPhone 15 pastels!)
    val (targetOrb1, targetOrb2, targetOrb3) = if (isMattePastel) {
        Triple(
            cs.primary,
            cs.secondary,
            cs.tertiary
        )
    } else {
        when {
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
    }

    val orb1 by animateColorAsState(targetOrb1, animationSpec = tween(950), label = "orb1Color")
    val orb2 by animateColorAsState(targetOrb2, animationSpec = tween(950), label = "orb2Color")
    val orb3 by animateColorAsState(targetOrb3, animationSpec = tween(950), label = "orb3Color")

    val infiniteTransition = rememberInfiniteTransition(label = "ambientAurora")
    val phase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isMattePastel) 22000 else 16000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase1"
    )
    val phase2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isMattePastel) 28000 else 22000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "phase2"
    )

    // Calibrated subtle intensities (even softer & chalkier under iPhone 15 Matte Pastel themes)
    val alphaPrimary = when {
        isAmoled -> if (isMattePastel) 0.065f else 0.085f
        isDark -> if (isMattePastel) 0.11f else 0.16f
        else -> if (isMattePastel) 0.10f else 0.11f
    }
    val alphaSecondary = when {
        isAmoled -> if (isMattePastel) 0.05f else 0.065f
        isDark -> if (isMattePastel) 0.085f else 0.13f
        else -> if (isMattePastel) 0.08f else 0.095f
    }
    val alphaTertiary = when {
        isAmoled -> if (isMattePastel) 0.04f else 0.055f
        isDark -> if (isMattePastel) 0.07f else 0.11f
        else -> if (isMattePastel) 0.065f else 0.08f
    }
    val noiseAlpha = grainAlpha(isDark = isDark, isAmoled = isAmoled, isMattePastel = isMattePastel)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Orb 1: Soft top-left drifting aurora
        val c1 = Offset(
            x = w * (0.20f + 0.14f * cos(phase1)),
            y = h * (0.14f + 0.08f * sin(phase1))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb1.copy(alpha = alphaPrimary), Color.Transparent),
                center = c1,
                radius = w * 0.92f
            ),
            radius = w * 0.92f,
            center = c1
        )

        // Orb 2: Mid-right counter-drifting glow
        val c2 = Offset(
            x = w * (0.84f + 0.12f * sin(phase2)),
            y = h * (0.42f + 0.10f * cos(phase1))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb2.copy(alpha = alphaSecondary), Color.Transparent),
                center = c2,
                radius = w * 0.84f
            ),
            radius = w * 0.84f,
            center = c2
        )

        // Orb 3: Lower-center subtle ambient anchor behind bottom floating dock
        val c3 = Offset(
            x = w * (0.36f + 0.18f * cos(phase2)),
            y = h * (0.86f + 0.06f * sin(phase2))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb3.copy(alpha = alphaTertiary), Color.Transparent),
                center = c3,
                radius = w * 0.88f
            ),
            radius = w * 0.88f,
            center = c3
        )

        // Ultra-lightweight GPU-tiled Matte Film Grain overlay (tactile frosted glass/paper feel)
        if (matteGrainEnabled) {
            drawRect(brush = grainBrush, alpha = noiseAlpha)
        }
    }
}

@Composable
private fun MatteGrainCanvas(brush: ShaderBrush, alpha: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(brush = brush, alpha = alpha)
    }
}

private fun grainAlpha(isDark: Boolean, isAmoled: Boolean, isMattePastel: Boolean): Float = when {
    isAmoled -> if (isMattePastel) 0.032f else 0.022f
    isDark -> if (isMattePastel) 0.055f else 0.038f
    else -> if (isMattePastel) 0.065f else 0.042f
}

/**
 * Generates a tiny deterministic 128x128 monochrome fine-grain texture ONCE in memory
 * and tiles it across the viewport via GPU ImageShader (~0 KB APK size, ~0.01ms/frame).
 */
@Composable
private fun rememberMatteGrainBrush(): ShaderBrush = remember {
    val tileSize = 128
    val pixels = IntArray(tileSize * tileSize)
    var state = 0x5EED1515
    for (i in pixels.indices) {
        // Fast xorshift32 PRNG for organic fine matte film grain
        state = state xor (state shl 13)
        state = state xor (state ushr 17)
        state = state xor (state shl 5)
        val v = state and 0xFF
        // Balanced stipple: fine chalky highlights & soft dark pores
        val lum = when {
            v < 85 -> 24
            v > 170 -> 238
            else -> 128
        }
        val a = if (lum == 128) 0 else 255
        pixels[i] = (a shl 24) or (lum shl 16) or (lum shl 8) or lum
    }
    val bmp = android.graphics.Bitmap.createBitmap(pixels, tileSize, tileSize, android.graphics.Bitmap.Config.ARGB_8888)
    val imageBitmap: ImageBitmap = bmp.asImageBitmap()
    ShaderBrush(ImageShader(imageBitmap, TileMode.Repeated, TileMode.Repeated))
}
