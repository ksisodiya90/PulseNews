package com.pulsenews.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Curated Google Editorial Expressive Fallback Palette (Cobalt Primary + Terracotta Tertiary)
private val ExpressiveLightColors: ColorScheme = expressiveLightColorScheme().copy(
    primary = Color(0xFF1A56DB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBE7FF),
    onPrimaryContainer = Color(0xFF002B75),
    secondary = Color(0xFF475C7A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE7FA),
    onSecondaryContainer = Color(0xFF1E324F),
    tertiary = Color(0xFFC2410C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDFD1),
    onTertiaryContainer = Color(0xFF6B2000),
    background = Color(0xFFF9FAFD),
    onBackground = Color(0xFF191C22),
    surface = Color(0xFFF9FAFD),
    onSurface = Color(0xFF191C22),
    surfaceVariant = Color(0xFFE1E6F2),
    onSurfaceVariant = Color(0xFF444B5A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F6FC),
    surfaceContainer = Color(0xFFEDF1FA),
    surfaceContainerHigh = Color(0xFFE7ECF7),
    surfaceContainerHighest = Color(0xFFE0E6F3),
    outline = Color(0xFF747C8D),
    outlineVariant = Color(0xFFC5CCD9)
)

private val ExpressiveDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFAEC6FF),
    onPrimary = Color(0xFF002D6F),
    primaryContainer = Color(0xFF0E42A8),
    onPrimaryContainer = Color(0xFFDBE7FF),
    secondary = Color(0xFFB5C7E8),
    onSecondary = Color(0xFF1E304C),
    secondaryContainer = Color(0xFF354764),
    onSecondaryContainer = Color(0xFFDCE7FA),
    tertiary = Color(0xFFFFB596),
    onTertiary = Color(0xFF5D1900),
    tertiaryContainer = Color(0xFF8C2D05),
    onTertiaryContainer = Color(0xFFFFDFD1),
    background = Color(0xFF101319),
    onBackground = Color(0xFFE3E7F0),
    surface = Color(0xFF101319),
    onSurface = Color(0xFFE3E7F0),
    surfaceVariant = Color(0xFF434A59),
    onSurfaceVariant = Color(0xFFC4CBD9),
    surfaceContainerLowest = Color(0xFF0B0E14),
    surfaceContainerLow = Color(0xFF181C24),
    surfaceContainer = Color(0xFF1D222B),
    surfaceContainerHigh = Color(0xFF272C36),
    surfaceContainerHighest = Color(0xFF323844),
    outline = Color(0xFF8D95A6),
    outlineVariant = Color(0xFF434A59)
)

@Immutable
data class SemanticHealthColors(
    val healthy: Color,
    val healthyContainer: Color,
    val onHealthyContainer: Color,
    val degraded: Color,
    val degradedContainer: Color,
    val onDegradedContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val unknown: Color,
    val unknownContainer: Color,
    val onUnknownContainer: Color
)

private val LightHealthColors = SemanticHealthColors(
    healthy = Color(0xFF0D7A43),
    healthyContainer = Color(0xFFD1FAE5),
    onHealthyContainer = Color(0xFF064E2B),
    degraded = Color(0xFFB45309),
    degradedContainer = Color(0xFFFEF3C7),
    onDegradedContainer = Color(0xFF78350F),
    error = Color(0xFFC81E1E),
    errorContainer = Color(0xFFFDE8E8),
    onErrorContainer = Color(0xFF771D1D),
    unknown = Color(0xFF525D70),
    unknownContainer = Color(0xFFE5EAF4),
    onUnknownContainer = Color(0xFF2C3545)
)

private val DarkHealthColors = SemanticHealthColors(
    healthy = Color(0xFF6EE7B7),
    healthyContainer = Color(0xFF064E3B),
    onHealthyContainer = Color(0xFFD1FAE5),
    degraded = Color(0xFFFCD34D),
    degradedContainer = Color(0xFF78350F),
    onDegradedContainer = Color(0xFFFEF3C7),
    error = Color(0xFFFCA5A5),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    unknown = Color(0xFF9CA3AF),
    unknownContainer = Color(0xFF2C3340),
    onUnknownContainer = Color(0xFFE5E7EB)
)

val LocalHealthColors = staticCompositionLocalOf { LightHealthColors }

private val PulseTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.15).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

private val PulseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PulseNewsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ExpressiveDarkColors
        else -> ExpressiveLightColors
    }

    val healthColors = if (darkTheme) DarkHealthColors else LightHealthColors

    CompositionLocalProvider(LocalHealthColors provides healthColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = PulseShapes,
            typography = PulseTypography,
            content = content
        )
    }
}
