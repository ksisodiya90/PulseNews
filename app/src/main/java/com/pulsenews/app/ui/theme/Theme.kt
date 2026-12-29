package com.pulsenews.app.ui.theme

import android.app.Activity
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.annotation.FontRes
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.pulsenews.app.R
import com.pulsenews.app.domain.model.AppColorPalette
import com.pulsenews.app.domain.model.AppFontFamily
import com.pulsenews.app.domain.model.ThemeMode

data class PalettePreviewColors(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
)

fun palettePreview(palette: AppColorPalette): PalettePreviewColors = when (palette) {
    AppColorPalette.DYNAMIC -> PalettePreviewColors(Color(0xFF4285F4), Color(0xFF34A853), Color(0xFFFBBC05))
    AppColorPalette.PASTEL_PINK -> PalettePreviewColors(Color(0xFFE6C8CE), Color(0xFFB38690), Color(0xFFF3E4E7))
    AppColorPalette.PASTEL_YELLOW -> PalettePreviewColors(Color(0xFFE9E2B9), Color(0xFFA69866), Color(0xFFF5F1DF))
    AppColorPalette.PASTEL_GREEN -> PalettePreviewColors(Color(0xFFC8D8CA), Color(0xFF7B9480), Color(0xFFE8EFE9))
    AppColorPalette.PASTEL_BLUE -> PalettePreviewColors(Color(0xFFC7D4E3), Color(0xFF778EA8), Color(0xFFE8EEF5))
    AppColorPalette.PASTEL_BLACK -> PalettePreviewColors(Color(0xFFC8CACF), Color(0xFF6A6D75), Color(0xFFE9EAEB))
    AppColorPalette.COBALT -> PalettePreviewColors(Color(0xFF1A56DB), Color(0xFF475C7A), Color(0xFFC2410C))
    AppColorPalette.CRIMSON -> PalettePreviewColors(Color(0xFFB91C1C), Color(0xFF7C4A52), Color(0xFFD97706))
    AppColorPalette.EMERALD -> PalettePreviewColors(Color(0xFF047857), Color(0xFF3E6359), Color(0xFF0284C7))
    AppColorPalette.APRICOT -> PalettePreviewColors(Color(0xFFC2410C), Color(0xFF7A5643), Color(0xFF0D9488))
    AppColorPalette.IRIS -> PalettePreviewColors(Color(0xFF6D28D9), Color(0xFF5D5378), Color(0xFFDB2777))
}

private fun cobaltLight() = expressiveLightColorScheme().copy(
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
    background = Color(0xFFF8FAFE),
    onBackground = Color(0xFF181C23),
    surface = Color(0xFFF8FAFE),
    onSurface = Color(0xFF181C23),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F5FC),
    surfaceContainer = Color(0xFFEBEEF8),
    surfaceContainerHigh = Color(0xFFE4E9F5),
    surfaceContainerHighest = Color(0xFFDCE3F2)
)

private fun cobaltDark() = darkColorScheme(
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
    background = Color(0xFF10131A),
    onBackground = Color(0xFFE6EAF2),
    surface = Color(0xFF10131A),
    onSurface = Color(0xFFE6EAF2),
    surfaceVariant = Color(0xFF3D4454),
    onSurfaceVariant = Color(0xFFC2C9D8),
    outline = Color(0xFF8B93A4),
    outlineVariant = Color(0xFF3D4454),
    surfaceContainerLowest = Color(0xFF0B0E14),
    surfaceContainerLow = Color(0xFF181C24),
    surfaceContainer = Color(0xFF1D222C),
    surfaceContainerHigh = Color(0xFF272C37),
    surfaceContainerHighest = Color(0xFF323845)
)

private fun crimsonLight() = expressiveLightColorScheme().copy(
    primary = Color(0xFFB91C1C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF690005),
    secondary = Color(0xFF775654),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDAD6),
    onSecondaryContainer = Color(0xFF4C2F2E),
    tertiary = Color(0xFF9A5B13),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDDB7),
    onTertiaryContainer = Color(0xFF532D00),
    background = Color(0xFFFFF8F7),
    onBackground = Color(0xFF221919),
    surface = Color(0xFFFFF8F7),
    onSurface = Color(0xFF221919),
    onSurfaceVariant = Color(0xFF534342),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF1F0),
    surfaceContainer = Color(0xFFF7EAE8),
    surfaceContainerHigh = Color(0xFFF1E3E1),
    surfaceContainerHighest = Color(0xFFEBDCD9)
)

private fun crimsonDark() = darkColorScheme(
    primary = Color(0xFFFFB4AB),
    onPrimary = Color(0xFF690005),
    primaryContainer = Color(0xFF93000A),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFE7BDB8),
    onSecondary = Color(0xFF442927),
    secondaryContainer = Color(0xFF5D3F3D),
    onSecondaryContainer = Color(0xFFFFDAD6),
    tertiary = Color(0xFFFFB96E),
    onTertiary = Color(0xFF4B2800),
    tertiaryContainer = Color(0xFF6E3D00),
    onTertiaryContainer = Color(0xFFFFDDB7),
    background = Color(0xFF181212),
    onBackground = Color(0xFFF2E2E1),
    surface = Color(0xFF181212),
    onSurface = Color(0xFFF2E2E1),
    surfaceVariant = Color(0xFF524342),
    onSurfaceVariant = Color(0xFFD6C2C0),
    outline = Color(0xFF9E8C8A),
    outlineVariant = Color(0xFF524342),
    surfaceContainerLowest = Color(0xFF120D0D),
    surfaceContainerLow = Color(0xFF211A19),
    surfaceContainer = Color(0xFF261E1D),
    surfaceContainerHigh = Color(0xFF302827),
    surfaceContainerHighest = Color(0xFF3C3231)
)

private fun emeraldLight() = expressiveLightColorScheme().copy(
    primary = Color(0xFF047857),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA7F3D0),
    onPrimaryContainer = Color(0xFF003826),
    secondary = Color(0xFF476359),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE9DD),
    onSecondaryContainer = Color(0xFF1F3B31),
    tertiary = Color(0xFF0369A1),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCAE6FF),
    onTertiaryContainer = Color(0xFF003452),
    background = Color(0xFFF6FBF8),
    onBackground = Color(0xFF171D1A),
    surface = Color(0xFFF6FBF8),
    onSurface = Color(0xFF171D1A),
    onSurfaceVariant = Color(0xFF3F4944),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF6F2),
    surfaceContainer = Color(0xFFE7F0EC),
    surfaceContainerHigh = Color(0xFFE0EAE5),
    surfaceContainerHighest = Color(0xFFD8E4DF)
)

private fun emeraldDark() = darkColorScheme(
    primary = Color(0xFF6EE7B7),
    onPrimary = Color(0xFF003826),
    primaryContainer = Color(0xFF005139),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFFB1CCC1),
    onSecondary = Color(0xFF1D352C),
    secondaryContainer = Color(0xFF334C42),
    onSecondaryContainer = Color(0xFFCDE9DD),
    tertiary = Color(0xFF8ECDFF),
    onTertiary = Color(0xFF003452),
    tertiaryContainer = Color(0xFF004B74),
    onTertiaryContainer = Color(0xFFCAE6FF),
    background = Color(0xFF0F1512),
    onBackground = Color(0xFFE2E9E5),
    surface = Color(0xFF0F1512),
    onSurface = Color(0xFFE2E9E5),
    surfaceVariant = Color(0xFF3F4A44),
    onSurfaceVariant = Color(0xFFBFCBC4),
    outline = Color(0xFF89948E),
    outlineVariant = Color(0xFF3F4A44),
    surfaceContainerLowest = Color(0xFF0A100D),
    surfaceContainerLow = Color(0xFF171D1A),
    surfaceContainer = Color(0xFF1C231F),
    surfaceContainerHigh = Color(0xFF262E29),
    surfaceContainerHighest = Color(0xFF313934)
)

private fun apricotLight() = expressiveLightColorScheme().copy(
    primary = Color(0xFFC2410C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCC),
    onPrimaryContainer = Color(0xFF661E00),
    secondary = Color(0xFF765749),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBCC),
    onSecondaryContainer = Color(0xFF4A2F23),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF003833),
    background = Color(0xFFFFF8F5),
    onBackground = Color(0xFF221A16),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF221A16),
    onSurfaceVariant = Color(0xFF52443D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF1EC),
    surfaceContainer = Color(0xFFF6EAE4),
    surfaceContainerHigh = Color(0xFFF0E3DC),
    surfaceContainerHighest = Color(0xFFEADBD4)
)

private fun apricotDark() = darkColorScheme(
    primary = Color(0xFFFFB595),
    onPrimary = Color(0xFF5D1900),
    primaryContainer = Color(0xFF862A00),
    onPrimaryContainer = Color(0xFFFFDBCC),
    secondary = Color(0xFFE6BEAC),
    onSecondary = Color(0xFF432A1F),
    secondaryContainer = Color(0xFF5C4033),
    onSecondaryContainer = Color(0xFFFFDBCC),
    tertiary = Color(0xFF7CE2D6),
    onTertiary = Color(0xFF003732),
    tertiaryContainer = Color(0xFF005049),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF19120F),
    onBackground = Color(0xFFF2E2DB),
    surface = Color(0xFF19120F),
    onSurface = Color(0xFFF2E2DB),
    surfaceVariant = Color(0xFF52443D),
    onSurfaceVariant = Color(0xFFD7C2B9),
    outline = Color(0xFF9F8D85),
    outlineVariant = Color(0xFF52443D),
    surfaceContainerLowest = Color(0xFF120D0A),
    surfaceContainerLow = Color(0xFF221A16),
    surfaceContainer = Color(0xFF271E1A),
    surfaceContainerHigh = Color(0xFF322824),
    surfaceContainerHighest = Color(0xFF3E332E)
)

private fun irisLight() = expressiveLightColorScheme().copy(
    primary = Color(0xFF6D28D9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = Color(0xFF615975),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7DFFC),
    onSecondaryContainer = Color(0xFF302745),
    tertiary = Color(0xFFBE185D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFCE7F3),
    onTertiaryContainer = Color(0xFF5E0B2D),
    background = Color(0xFFFAF8FF),
    onBackground = Color(0xFF1C1B22),
    surface = Color(0xFFFAF8FF),
    onSurface = Color(0xFF1C1B22),
    onSurfaceVariant = Color(0xFF484552),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F1FC),
    surfaceContainer = Color(0xFFEEEAF7),
    surfaceContainerHigh = Color(0xFFE7E2F2),
    surfaceContainerHighest = Color(0xFFE0DAEC)
)

private fun irisDark() = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFFCBC2DF),
    onSecondary = Color(0xFF322C45),
    secondaryContainer = Color(0xFF49425D),
    onSecondaryContainer = Color(0xFFE7DFFC),
    tertiary = Color(0xFFFFB0CE),
    onTertiary = Color(0xFF5D1132),
    tertiaryContainer = Color(0xFF83224A),
    onTertiaryContainer = Color(0xFFFCE7F3),
    background = Color(0xFF13111A),
    onBackground = Color(0xFFEAE5F2),
    surface = Color(0xFF13111A),
    onSurface = Color(0xFFEAE5F2),
    surfaceVariant = Color(0xFF484454),
    onSurfaceVariant = Color(0xFFCBC4D6),
    outline = Color(0xFF948E9F),
    outlineVariant = Color(0xFF484454),
    surfaceContainerLowest = Color(0xFF0E0C14),
    surfaceContainerLow = Color(0xFF1C1A23),
    surfaceContainer = Color(0xFF211F29),
    surfaceContainerHigh = Color(0xFF2C2934),
    surfaceContainerHighest = Color(0xFF373440)
)

// --- iPhone 15 Lineup Matte Grainy Pastel Themes (very dull, chalky, color-infused matte glass) ---

private fun pastelPinkLight() = expressiveLightColorScheme().copy(
    primary = Color(0xFF916670),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDD9DE),
    onPrimaryContainer = Color(0xFF3A242A),
    secondary = Color(0xFF7B676C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEBE0E2),
    onSecondaryContainer = Color(0xFF33272A),
    tertiary = Color(0xFF8C7268),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEFE1DB),
    onTertiaryContainer = Color(0xFF382A24),
    background = Color(0xFFF6ECEF),
    onBackground = Color(0xFF261E20),
    surface = Color(0xFFF6ECEF),
    onSurface = Color(0xFF261E20),
    onSurfaceVariant = Color(0xFF5D5053),
    outline = Color(0xFF9C8D90),
    outlineVariant = Color(0xFFE0D1D5),
    surfaceContainerLowest = Color(0xFFFDF8F9),
    surfaceContainerLow = Color(0xFFF2E5E8),
    surfaceContainer = Color(0xFFECDEE2),
    surfaceContainerHigh = Color(0xFFE6D6DA),
    surfaceContainerHighest = Color(0xFFDFCDD2)
)

private fun pastelPinkDark() = darkColorScheme(
    primary = Color(0xFFDAB6BE),
    onPrimary = Color(0xFF3C252B),
    primaryContainer = Color(0xFF563C43),
    onPrimaryContainer = Color(0xFFF2DFE3),
    secondary = Color(0xFFCBBBC0),
    onSecondary = Color(0xFF33272A),
    secondaryContainer = Color(0xFF473A3E),
    onSecondaryContainer = Color(0xFFECE0E3),
    tertiary = Color(0xFFD6BFB6),
    onTertiary = Color(0xFF392B25),
    tertiaryContainer = Color(0xFF504039),
    onTertiaryContainer = Color(0xFFF0E2DC),
    background = Color(0xFF171314),
    onBackground = Color(0xFFECE2E4),
    surface = Color(0xFF171314),
    onSurface = Color(0xFFECE2E4),
    surfaceVariant = Color(0xFF463B3E),
    onSurfaceVariant = Color(0xFFC7B9BC),
    outline = Color(0xFF8E8083),
    outlineVariant = Color(0xFF3A3033),
    surfaceContainerLowest = Color(0xFF110E0F),
    surfaceContainerLow = Color(0xFF1E191B),
    surfaceContainer = Color(0xFF241E20),
    surfaceContainerHigh = Color(0xFF2C2527),
    surfaceContainerHighest = Color(0xFF352D30)
)

private fun pastelYellowLight() = expressiveLightColorScheme().copy(
    primary = Color(0xFF82764B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEBE5C9),
    onPrimaryContainer = Color(0xFF322D18),
    secondary = Color(0xFF716C5B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9E5D6),
    onSecondaryContainer = Color(0xFF2C2A21),
    tertiary = Color(0xFF677867),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDEE7DD),
    onTertiaryContainer = Color(0xFF222E23),
    background = Color(0xFFF7F4E8),
    onBackground = Color(0xFF232119),
    surface = Color(0xFFF7F4E8),
    onSurface = Color(0xFF232119),
    onSurfaceVariant = Color(0xFF595547),
    outline = Color(0xFF969180),
    outlineVariant = Color(0xFFE0DAC6),
    surfaceContainerLowest = Color(0xFFFDFBF4),
    surfaceContainerLow = Color(0xFFF1EDE0),
    surfaceContainer = Color(0xFFEBE6D7),
    surfaceContainerHigh = Color(0xFFE4DFCE),
    surfaceContainerHighest = Color(0xFFDDD7C3)
)

private fun pastelYellowDark() = darkColorScheme(
    primary = Color(0xFFD5CCA2),
    onPrimary = Color(0xFF352F19),
    primaryContainer = Color(0xFF4D462B),
    onPrimaryContainer = Color(0xFFF0EAD0),
    secondary = Color(0xFFC6C1AF),
    onSecondary = Color(0xFF2F2D23),
    secondaryContainer = Color(0xFF444136),
    onSecondaryContainer = Color(0xFFE9E5D7),
    tertiary = Color(0xFFB7C7B6),
    onTertiary = Color(0xFF243025),
    tertiaryContainer = Color(0xFF39473A),
    onTertiaryContainer = Color(0xFFDFE8DE),
    background = Color(0xFF161511),
    onBackground = Color(0xFFECE9DF),
    surface = Color(0xFF161511),
    onSurface = Color(0xFFECE9DF),
    surfaceVariant = Color(0xFF434035),
    onSurfaceVariant = Color(0xFFC4BFAF),
    outline = Color(0xFF8C8878),
    outlineVariant = Color(0xFF38352C),
    surfaceContainerLowest = Color(0xFF100F0C),
    surfaceContainerLow = Color(0xFF1D1C17),
    surfaceContainer = Color(0xFF23211B),
    surfaceContainerHigh = Color(0xFF2B2922),
    surfaceContainerHighest = Color(0xFF343129)
)

private fun pastelGreenLight() = expressiveLightColorScheme().copy(
    primary = Color(0xFF5E7A65),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8E6DB),
    onPrimaryContainer = Color(0xFF1D2E21),
    secondary = Color(0xFF637066),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E8E2),
    onSecondaryContainer = Color(0xFF222B24),
    tertiary = Color(0xFF7D7462),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE9E4D8),
    onTertiaryContainer = Color(0xFF2E2A20),
    background = Color(0xFFEEF4EF),
    onBackground = Color(0xFF1C231E),
    surface = Color(0xFFEEF4EF),
    onSurface = Color(0xFF1C231E),
    onSurfaceVariant = Color(0xFF4D5850),
    outline = Color(0xFF8A958D),
    outlineVariant = Color(0xFFD2DDD4),
    surfaceContainerLowest = Color(0xFFF8FBF8),
    surfaceContainerLow = Color(0xFFE7EFE8),
    surfaceContainer = Color(0xFFE0E9E2),
    surfaceContainerHigh = Color(0xFFD9E3DB),
    surfaceContainerHighest = Color(0xFFD1DDD4)
)

private fun pastelGreenDark() = darkColorScheme(
    primary = Color(0xFFB3CBB9),
    onPrimary = Color(0xFF1F3124),
    primaryContainer = Color(0xFF374C3D),
    onPrimaryContainer = Color(0xFFDCEAE0),
    secondary = Color(0xFFB8C4BB),
    onSecondary = Color(0xFF252E27),
    secondaryContainer = Color(0xFF3A443C),
    onSecondaryContainer = Color(0xFFE1EAE3),
    tertiary = Color(0xFFCCC4B3),
    onTertiary = Color(0xFF312C22),
    tertiaryContainer = Color(0xFF474236),
    onTertiaryContainer = Color(0xFFECE6DA),
    background = Color(0xFF121613),
    onBackground = Color(0xFFE3EAE5),
    surface = Color(0xFF121613),
    onSurface = Color(0xFFE3EAE5),
    surfaceVariant = Color(0xFF3A433C),
    onSurfaceVariant = Color(0xFFB7C2BA),
    outline = Color(0xFF818C84),
    outlineVariant = Color(0xFF2F3731),
    surfaceContainerLowest = Color(0xFF0D100E),
    surfaceContainerLow = Color(0xFF191E1A),
    surfaceContainer = Color(0xFF1E2420),
    surfaceContainerHigh = Color(0xFF262D28),
    surfaceContainerHighest = Color(0xFF2E3630)
)

private fun pastelBlueLight() = expressiveLightColorScheme().copy(
    primary = Color(0xFF5D7491),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8E3F0),
    onPrimaryContainer = Color(0xFF1D2B3D),
    secondary = Color(0xFF646F7D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E6EE),
    onSecondaryContainer = Color(0xFF232B34),
    tertiary = Color(0xFF796D82),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8E2ED),
    onTertiaryContainer = Color(0xFF2E2635),
    background = Color(0xFFEEF2F7),
    onBackground = Color(0xFF1C2127),
    surface = Color(0xFFEEF2F7),
    onSurface = Color(0xFF1C2127),
    onSurfaceVariant = Color(0xFF4E5763),
    outline = Color(0xFF8B95A1),
    outlineVariant = Color(0xFFD2DBE6),
    surfaceContainerLowest = Color(0xFFF8FAFC),
    surfaceContainerLow = Color(0xFFE7EDF4),
    surfaceContainer = Color(0xFFE0E7F0),
    surfaceContainerHigh = Color(0xFFD8E1EC),
    surfaceContainerHighest = Color(0xFFD0DAE7)
)

private fun pastelBlueDark() = darkColorScheme(
    primary = Color(0xFFB5C7DC),
    onPrimary = Color(0xFF202F42),
    primaryContainer = Color(0xFF384A60),
    onPrimaryContainer = Color(0xFFDEE7F2),
    secondary = Color(0xFFBAC3CE),
    onSecondary = Color(0xFF262E37),
    secondaryContainer = Color(0xFF3B434E),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFC9BFD2),
    onTertiary = Color(0xFF302737),
    tertiaryContainer = Color(0xFF463D4E),
    onTertiaryContainer = Color(0xFFECE5F2),
    background = Color(0xFF121519),
    onBackground = Color(0xFFE3E8EE),
    surface = Color(0xFF121519),
    onSurface = Color(0xFFE3E8EE),
    surfaceVariant = Color(0xFF3A414B),
    onSurfaceVariant = Color(0xFFB7C0CB),
    outline = Color(0xFF818A96),
    outlineVariant = Color(0xFF2F353E),
    surfaceContainerLowest = Color(0xFF0D0F12),
    surfaceContainerLow = Color(0xFF181C22),
    surfaceContainer = Color(0xFF1E232A),
    surfaceContainerHigh = Color(0xFF252B33),
    surfaceContainerHighest = Color(0xFF2D343E)
)

private fun pastelBlackLight() = expressiveLightColorScheme().copy(
    primary = Color(0xFF565960),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDEDFE2),
    onPrimaryContainer = Color(0xFF1F2024),
    secondary = Color(0xFF6B6D73),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5E6E8),
    onSecondaryContainer = Color(0xFF26272B),
    tertiary = Color(0xFF7B736C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEBE7E3),
    onTertiaryContainer = Color(0xFF2F2A26),
    background = Color(0xFFF2F2F3),
    onBackground = Color(0xFF1E1F21),
    surface = Color(0xFFF2F2F3),
    onSurface = Color(0xFF1E1F21),
    onSurfaceVariant = Color(0xFF54565B),
    outline = Color(0xFF8F9196),
    outlineVariant = Color(0xFFD8D9DC),
    surfaceContainerLowest = Color(0xFFFAFAFB),
    surfaceContainerLow = Color(0xFFECECEE),
    surfaceContainer = Color(0xFFE6E6E9),
    surfaceContainerHigh = Color(0xFFDFDFE3),
    surfaceContainerHighest = Color(0xFFD7D8DC)
)

private fun pastelBlackDark() = darkColorScheme(
    primary = Color(0xFFC2C5CC),
    onPrimary = Color(0xFF24262A),
    primaryContainer = Color(0xFF3D4046),
    onPrimaryContainer = Color(0xFFE5E7EB),
    secondary = Color(0xFFBCBEC4),
    onSecondary = Color(0xFF27282C),
    secondaryContainer = Color(0xFF3D3E43),
    onSecondaryContainer = Color(0xFFE4E5E8),
    tertiary = Color(0xFFCBC3BC),
    onTertiary = Color(0xFF302B27),
    tertiaryContainer = Color(0xFF47413C),
    onTertiaryContainer = Color(0xFFEEE9E4),
    background = Color(0xFF131416),
    onBackground = Color(0xFFE5E6E8),
    surface = Color(0xFF131416),
    onSurface = Color(0xFFE5E6E8),
    surfaceVariant = Color(0xFF3D3F43),
    onSurfaceVariant = Color(0xFFB9BBC0),
    outline = Color(0xFF84868C),
    outlineVariant = Color(0xFF313337),
    surfaceContainerLowest = Color(0xFF0E0F10),
    surfaceContainerLow = Color(0xFF1A1B1E),
    surfaceContainer = Color(0xFF202124),
    surfaceContainerHigh = Color(0xFF27292D),
    surfaceContainerHighest = Color(0xFF303237)
)

private fun ColorScheme.toAmoledBlack(): ColorScheme = copy(
    background = Color(0xFF000000),
    onBackground = Color(0xFFF1F3F8),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF1F3F8),
    onSurfaceVariant = Color(0xFFC2C7D4),
    surfaceDim = Color(0xFF000000),
    surfaceBright = Color(0xFF1E222B),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0B0E),
    surfaceContainer = Color(0xFF111318),
    surfaceContainerHigh = Color(0xFF171A21),
    surfaceContainerHighest = Color(0xFF20242E),
    outline = Color(0xFF7D8596),
    outlineVariant = Color(0xFF272B35)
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
    unknownContainer = Color(0xFF262C37),
    onUnknownContainer = Color(0xFFE5E7EB)
)

val LocalHealthColors = staticCompositionLocalOf { LightHealthColors }

@OptIn(ExperimentalTextApi::class)
private fun variableFontFamily(@FontRes resId: Int, maxWeight: Int = 800): FontFamily = FontFamily(
    Font(resId = resId, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(resId = resId, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(resId = resId, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(resId = resId, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(resId = resId, weight = FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(maxWeight))),
    Font(resId = resId, weight = FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(maxWeight)))
)

private val InterFamily by lazy { variableFontFamily(R.font.font_inter, maxWeight = 800) }
private val AtkinsonFamily by lazy { variableFontFamily(R.font.font_atkinson, maxWeight = 800) }
private val LexendFamily by lazy { variableFontFamily(R.font.font_lexend, maxWeight = 800) }
private val DmSansFamily by lazy { variableFontFamily(R.font.font_dm_sans, maxWeight = 800) }
private val PlusJakartaFamily by lazy { variableFontFamily(R.font.font_plus_jakarta, maxWeight = 800) }
private val SpaceGroteskFamily by lazy { variableFontFamily(R.font.font_space_grotesk, maxWeight = 700) }
private val LiterataFamily by lazy { variableFontFamily(R.font.font_literata, maxWeight = 800) }
private val SourceSerifFamily by lazy { variableFontFamily(R.font.font_source_serif, maxWeight = 800) }
private val NewsreaderFamily by lazy { variableFontFamily(R.font.font_newsreader, maxWeight = 800) }
private val LoraFamily by lazy { variableFontFamily(R.font.font_lora, maxWeight = 700) }
private val JetBrainsMonoFamily by lazy { variableFontFamily(R.font.font_jetbrains_mono, maxWeight = 800) }

fun resolveAppFontFamily(appFontFamily: AppFontFamily): FontFamily = when (appFontFamily) {
    AppFontFamily.SYSTEM -> FontFamily.Default
    AppFontFamily.INTER -> InterFamily
    AppFontFamily.ATKINSON -> AtkinsonFamily
    AppFontFamily.LEXEND -> LexendFamily
    AppFontFamily.DM_SANS -> DmSansFamily
    AppFontFamily.PLUS_JAKARTA -> PlusJakartaFamily
    AppFontFamily.SPACE_GROTESK -> SpaceGroteskFamily
    AppFontFamily.LITERATA -> LiterataFamily
    AppFontFamily.SOURCE_SERIF -> SourceSerifFamily
    AppFontFamily.NEWSREADER -> NewsreaderFamily
    AppFontFamily.LORA -> LoraFamily
    AppFontFamily.JETBRAINS_MONO -> JetBrainsMonoFamily
}

private fun buildPulseTypography(fontFamily: FontFamily, isMono: Boolean = false): Typography {
    val scale = if (isMono) 0.93f else 1.0f
    return Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Black,
            fontSize = (44f * scale).sp,
            lineHeight = (50f * scale).sp,
            letterSpacing = (-0.6).sp
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Black,
            fontSize = (38f * scale).sp,
            lineHeight = (44f * scale).sp,
            letterSpacing = (-0.5).sp
        ),
        displaySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Black,
            fontSize = (34f * scale).sp,
            lineHeight = (40f * scale).sp,
            letterSpacing = (-0.5).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (30f * scale).sp,
            lineHeight = (36f * scale).sp,
            letterSpacing = (-0.4).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (24f * scale).sp,
            lineHeight = (30f * scale).sp,
            letterSpacing = (-0.25).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (20f * scale).sp,
            lineHeight = (26f * scale).sp,
            letterSpacing = (-0.15).sp
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (19f * scale).sp,
            lineHeight = (25f * scale).sp,
            letterSpacing = (-0.1).sp
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * scale).sp,
            lineHeight = (22f * scale).sp,
            letterSpacing = 0.sp
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * scale).sp,
            lineHeight = (19f * scale).sp,
            letterSpacing = 0.05.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * scale).sp,
            lineHeight = (25f * scale).sp,
            letterSpacing = 0.1.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * scale).sp,
            lineHeight = (20f * scale).sp,
            letterSpacing = 0.15.sp
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * scale).sp,
            lineHeight = (16f * scale).sp,
            letterSpacing = 0.2.sp
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * scale).sp,
            lineHeight = (20f * scale).sp,
            letterSpacing = 0.05.sp
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (12f * scale).sp,
            lineHeight = (16f * scale).sp,
            letterSpacing = 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (11f * scale).sp,
            lineHeight = (14f * scale).sp,
            letterSpacing = 0.3.sp
        )
    )
}

private val PulseShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

val LocalIsMattePastel = staticCompositionLocalOf { false }

@Composable
fun PulseNewsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorPalette: AppColorPalette = AppColorPalette.DYNAMIC,
    appFontFamily: AppFontFamily = AppFontFamily.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val useAmoled = themeMode == ThemeMode.AMOLED

    val context = LocalContext.current
    val baseScheme = when (colorPalette) {
        AppColorPalette.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (useDark) cobaltDark() else cobaltLight()
            }
        }
        AppColorPalette.PASTEL_PINK -> if (useDark) pastelPinkDark() else pastelPinkLight()
        AppColorPalette.PASTEL_YELLOW -> if (useDark) pastelYellowDark() else pastelYellowLight()
        AppColorPalette.PASTEL_GREEN -> if (useDark) pastelGreenDark() else pastelGreenLight()
        AppColorPalette.PASTEL_BLUE -> if (useDark) pastelBlueDark() else pastelBlueLight()
        AppColorPalette.PASTEL_BLACK -> if (useDark) pastelBlackDark() else pastelBlackLight()
        AppColorPalette.COBALT -> if (useDark) cobaltDark() else cobaltLight()
        AppColorPalette.CRIMSON -> if (useDark) crimsonDark() else crimsonLight()
        AppColorPalette.EMERALD -> if (useDark) emeraldDark() else emeraldLight()
        AppColorPalette.APRICOT -> if (useDark) apricotDark() else apricotLight()
        AppColorPalette.IRIS -> if (useDark) irisDark() else irisLight()
    }

    val colorScheme = if (useAmoled) baseScheme.toAmoledBlack() else baseScheme
    val healthColors = if (useDark) DarkHealthColors else LightHealthColors
    val typography = androidx.compose.runtime.remember(appFontFamily) {
        buildPulseTypography(
            fontFamily = resolveAppFontFamily(appFontFamily),
            isMono = appFontFamily == AppFontFamily.JETBRAINS_MONO
        )
    }

    // Keep system status/nav bar icon contrast aligned with chosen Light/Dark/AMOLED mode
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(
        LocalHealthColors provides healthColors,
        LocalIsMattePastel provides colorPalette.isMattePastel
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = PulseShapes,
            typography = typography,
            content = content
        )
    }
}
