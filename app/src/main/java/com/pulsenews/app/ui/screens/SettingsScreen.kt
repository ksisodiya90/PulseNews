package com.pulsenews.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import com.pulsenews.app.BuildConfig
import com.pulsenews.app.R
import com.pulsenews.app.domain.model.AppColorPalette
import com.pulsenews.app.domain.model.AppFontFamily
import com.pulsenews.app.domain.model.FeedLayoutMode
import com.pulsenews.app.domain.model.FlipAnimationStyle
import com.pulsenews.app.domain.model.ThemeMode
import com.pulsenews.app.ui.components.ExpressiveFloatingHeader
import com.pulsenews.app.ui.components.ScrollChromeController
import com.pulsenews.app.ui.theme.LocalHealthColors
import com.pulsenews.app.ui.theme.bouncyClickable
import com.pulsenews.app.ui.theme.palettePreview
import com.pulsenews.app.ui.theme.resolveAppFontFamily
import com.pulsenews.app.ui.viewmodel.PulseUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: PulseUiState,
    activeVoiceLabel: String,
    chromeController: ScrollChromeController,
    onBack: () -> Unit,
    onOpenSources: () -> Unit,
    onCheckAllHealth: () -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onPaletteSelected: (AppColorPalette) -> Unit,
    onFontFamilySelected: (AppFontFamily) -> Unit,
    onLayoutSelected: (FeedLayoutMode) -> Unit,
    onFlipStyleSelected: (FlipAnimationStyle) -> Unit,
    onColorfulCardsChange: (Boolean) -> Unit,
    onDynamicBackgroundChange: (Boolean) -> Unit,
    onMatteGrainChange: (Boolean) -> Unit,
    onOpenVoiceStudio: () -> Unit,
    onShowMarketTickerChange: (Boolean) -> Unit,
    onOpenWatchlistSheet: () -> Unit,
    onOpenTopicControls: () -> Unit,
    onPersonalizedRankingChange: (Boolean) -> Unit,
    onGroupClustersChange: (Boolean) -> Unit,
    onNoImageModeChange: (Boolean) -> Unit,
    onDataSaverModeChange: (Boolean) -> Unit,
    onWifiOnlyOfflineChange: (Boolean) -> Unit,
    onDownloadCommutePack: () -> Unit,
    onHighRefreshRateChange: (Boolean) -> Unit,
    onAutoExtractChange: (Boolean) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onOpenCityPicker: () -> Unit,
    onExportSyncSnapshot: () -> Unit,
    onImportSyncSnapshot: () -> Unit,
    onExportOpml: () -> Unit,
    onImportOpml: () -> Unit,
    onMarkAllRead: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val healthColors = LocalHealthColors.current
    val issueCount = uiState.errorCount + uiState.degradedCount
    val cs = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .nestedScroll(chromeController.nestedScrollConnection)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusBarTop + 86.dp,
                bottom = navBarBottom + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Calm, Expressive RSS Sources & Feed Health Hub Card
            item(key = "sources_hub") {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = cs.primaryContainer,
                        contentColor = cs.onPrimaryContainer
                    ),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bouncyClickable(onClick = onOpenSources)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(MaterialShapes.Sunny.toShape())
                                    .background(cs.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RssFeed,
                                    contentDescription = null,
                                    tint = cs.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "RSS Sources & Packs",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cs.onPrimaryContainer
                                )
                                Text(
                                    text = "${uiState.sources.size} feeds · ${uiState.healthyCount} healthy" +
                                        if (issueCount > 0) " · $issueCount issues" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.82f)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open RSS Sources",
                                tint = cs.onPrimaryContainer
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = cs.surface.copy(alpha = 0.55f),
                                contentColor = cs.onSurface
                            ) {
                                Text(
                                    text = if (issueCount == 0) "All Feeds Operational" else "$issueCount Feed Issues",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Surface(
                                onClick = onCheckAllHealth,
                                shape = RoundedCornerShape(50),
                                color = cs.primary,
                                contentColor = cs.onPrimary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.MonitorHeart, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Check Health", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Appearance & Theme Section
            item(key = "appearance") {
                SettingsSectionCard(title = "APPEARANCE & TONE") {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.AutoAwesome,
                        badgeStart = Color(0xFF6D28D9),
                        badgeEnd = Color(0xFF2563EB),
                        title = "Subtle Card Tints",
                        subtitle = "Soft editorial color wash per story card (off for crisp monochrome)",
                        checked = uiState.colorfulCards,
                        onCheckedChange = onColorfulCardsChange
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    SettingsSwitchRow(
                        icon = Icons.Rounded.BlurOn,
                        badgeStart = Color(0xFF0E7490),
                        badgeEnd = Color(0xFF7C3AED),
                        title = "Dynamic Ambient Background",
                        subtitle = "Live GPU ambient wash adapting to your active tab, edition & theme",
                        checked = uiState.dynamicBackground,
                        onCheckedChange = onDynamicBackgroundChange
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    SettingsSwitchRow(
                        icon = Icons.Rounded.Grain,
                        badgeStart = Color(0xFF7B676C),
                        badgeEnd = Color(0xFF5D7491),
                        title = "Matte Paper Grain",
                        subtitle = "Subtle frosted-glass micro-grain finish (pairs beautifully with Matte Pastels)",
                        checked = uiState.matteGrainEnabled,
                        onCheckedChange = onMatteGrainChange
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsThemeTile(
                            label = "System",
                            icon = Icons.Rounded.BrightnessAuto,
                            iconTint = Color(0xFF3B82F6),
                            selected = uiState.themeMode == ThemeMode.SYSTEM,
                            onClick = { onThemeModeSelected(ThemeMode.SYSTEM) },
                            modifier = Modifier.weight(1f)
                        )
                        SettingsThemeTile(
                            label = "Light",
                            icon = Icons.Rounded.LightMode,
                            iconTint = Color(0xFFF59E0B),
                            selected = uiState.themeMode == ThemeMode.LIGHT,
                            onClick = { onThemeModeSelected(ThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f)
                        )
                        SettingsThemeTile(
                            label = "Dark",
                            icon = Icons.Rounded.DarkMode,
                            iconTint = Color(0xFF8B5CF6),
                            selected = uiState.themeMode == ThemeMode.DARK,
                            onClick = { onThemeModeSelected(ThemeMode.DARK) },
                            modifier = Modifier.weight(1f)
                        )
                        SettingsThemeTile(
                            label = "AMOLED",
                            icon = Icons.Rounded.Contrast,
                            iconTint = Color(0xFF10B981),
                            selected = uiState.themeMode == ThemeMode.AMOLED,
                            onClick = { onThemeModeSelected(ThemeMode.AMOLED) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Matte Pastels (iPhone 15 Inspired)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))

                    val mattePastels = AppColorPalette.entries.filter { it.isMattePastel }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        mattePastels.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { palette ->
                                    SettingsPaletteSwatch(
                                        palette = palette,
                                        selected = uiState.colorPalette == palette,
                                        onClick = { onPaletteSelected(palette) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Classic Editorial Palettes",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))

                    val classicPalettes = AppColorPalette.entries.filter { !it.isMattePastel }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        classicPalettes.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { palette ->
                                    SettingsPaletteSwatch(
                                        palette = palette,
                                        selected = uiState.colorPalette == palette,
                                        onClick = { onPaletteSelected(palette) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "App Font (Applies Everywhere)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${AppFontFamily.entries.size} fonts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))

                    // Live Reading Preview Card in the currently selected font
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "LIVE PREVIEW · ${uiState.appFontFamily.label.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Clear headlines & calm long-form reading.",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Every headline, card, button, and article across Folio switches instantly to match your reading comfort.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    val groupedFonts = remember { AppFontFamily.entries.groupBy { it.styleGroup } }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        groupedFonts.forEach { (groupTitle, fonts) ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = groupTitle.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                fonts.chunked(2).forEach { rowFonts ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowFonts.forEach { fontOption ->
                                            SettingsFontOptionCard(
                                                fontOption = fontOption,
                                                selected = uiState.appFontFamily == fontOption,
                                                onClick = { onFontFamilySelected(fontOption) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(2 - rowFonts.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Default Feed Layout",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FeedLayoutMode.entries.chunked(2).forEach { rowModes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowModes.forEach { mode ->
                                    TonalToggleButton(
                                        checked = uiState.feedLayoutMode == mode,
                                        onCheckedChange = { onLayoutSelected(mode) },
                                        shapes = ToggleButtonDefaults.shapes(),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(mode.label, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Flip Card Animation",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlipAnimationStyle.entries.chunked(2).forEach { rowStyles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowStyles.forEach { style ->
                                    TonalToggleButton(
                                        checked = uiState.flipAnimationStyle == style,
                                        onCheckedChange = { onFlipStyleSelected(style) },
                                        shapes = ToggleButtonDefaults.shapes(),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(style.shortLabel, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Offline Commute, Data Saver & Performance Section
            item(key = "reading_performance") {
                SettingsSectionCard(title = "OFFLINE COMMUTE & DATA SAVER") {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.DataSaverOn,
                        badgeStart = Color(0xFF0E7490),
                        badgeEnd = Color(0xFF0EA5E9),
                        title = "Data-Saver Mode",
                        subtitle = "Downsample images & pause gallery auto-load on patchy networks",
                        checked = uiState.dataSaverMode,
                        onCheckedChange = onDataSaverModeChange
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    SettingsSwitchRow(
                        icon = Icons.Rounded.HideImage,
                        badgeStart = Color(0xFF10B981),
                        badgeEnd = Color(0xFF06B6D4),
                        title = "No Image Mode",
                        subtitle = "Pure text reading cards · ultra-low bandwidth",
                        checked = uiState.noImageMode,
                        onCheckedChange = onNoImageModeChange
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    SettingsSwitchRow(
                        icon = Icons.Rounded.AutoStories,
                        badgeStart = Color(0xFF0EA5E9),
                        badgeEnd = Color(0xFF2563EB),
                        title = "Auto-Extract Full Articles",
                        subtitle = "${uiState.offlineReadyCount} full stories ready offline right now",
                        checked = uiState.autoExtractEnabled,
                        onCheckedChange = onAutoExtractChange
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    SettingsSwitchRow(
                        icon = Icons.Rounded.Wifi,
                        badgeStart = Color(0xFF2563EB),
                        badgeEnd = Color(0xFF4338CA),
                        title = "Wi-Fi-Only Pre-Download",
                        subtitle = "Background full-article caching waits for unmetered Wi-Fi",
                        checked = uiState.wifiOnlyOfflineSync,
                        onCheckedChange = onWifiOnlyOfflineChange
                    )

                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = onDownloadCommutePack,
                        enabled = !uiState.isDownloadingOfflinePack,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (uiState.isDownloadingOfflinePack) {
                            LoadingIndicator(modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Downloading Commute Pack…")
                        } else {
                            Icon(Icons.Rounded.DownloadForOffline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Download Commute Pack Now (${uiState.offlineReadyCount} Ready)")
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    SettingsActionRow(
                        icon = Icons.Rounded.RecordVoiceOver,
                        badgeStart = Color(0xFF4F46E5),
                        badgeEnd = Color(0xFF0EA5E9),
                        title = "Audio Hub & Voice Studio",
                        subtitle = "$activeVoiceLabel · Player, Queue, Sleep Timer & HD Voices",
                        onClick = onOpenVoiceStudio
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    SettingsSwitchRow(
                        icon = Icons.Rounded.Speed,
                        badgeStart = Color(0xFF8B5CF6),
                        badgeEnd = Color(0xFFD946EF),
                        title = "High Refresh Rate",
                        subtitle = if (uiState.detectedMaxRefreshHz > 60) {
                            if (uiState.highRefreshRate) "Fluid ${uiState.detectedMaxRefreshHz} Hz display mode active"
                            else "Display supports up to ${uiState.detectedMaxRefreshHz} Hz"
                        } else {
                            "Standard 60 Hz display detected"
                        },
                        checked = uiState.highRefreshRate,
                        onCheckedChange = onHighRefreshRateChange
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Reader Font Size",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(uiState.readerFontScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = uiState.readerFontScale,
                            onValueChange = onFontScaleChange,
                            valueRange = 0.85f..1.45f,
                            steps = 5
                        )
                    }
                }
            }

            // 4. Personalization, Markets & Editions Section
            item(key = "news_storage") {
                SettingsSectionCard(title = "PERSONALIZATION, MARKETS & EDITIONS") {
                    SettingsActionRow(
                        icon = Icons.Rounded.AutoAwesome,
                        badgeStart = Color(0xFF6D28D9),
                        badgeEnd = Color(0xFF2563EB),
                        title = "Topics, Follows & Mutes",
                        subtitle = "${uiState.followedTopics.size} followed · ${uiState.mutedKeywords.size} muted",
                        onClick = onOpenTopicControls
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Tune,
                        badgeStart = Color(0xFF4338CA),
                        badgeEnd = Color(0xFF6D28D9),
                        title = "For You Interest Ranking",
                        subtitle = "Mix followed topics with source diversity (off = chronological)",
                        checked = uiState.personalizedRanking,
                        onCheckedChange = onPersonalizedRankingChange
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Rounded.CompareArrows,
                        badgeStart = Color(0xFF0F766E),
                        badgeEnd = Color(0xFF0E7490),
                        title = "Multi-Source Story Clusters",
                        subtitle = "Group coverage from different outlets to compare framing",
                        checked = uiState.groupStoryClusters,
                        onCheckedChange = onGroupClustersChange
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Rounded.ShowChart,
                        badgeStart = Color(0xFF0E8A5F),
                        badgeEnd = Color(0xFF0EA5E9),
                        title = "Market & Bullion Ticker",
                        subtitle = "Show Gold, Silver, indices & stocks bar at top of Today",
                        checked = uiState.showMarketTicker,
                        onCheckedChange = onShowMarketTickerChange
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Diamond,
                        badgeStart = Color(0xFFB5780B),
                        badgeEnd = Color(0xFFD97706),
                        title = "Customize Market Watchlist",
                        subtitle = "${uiState.marketWatchlist.size} pinned (${uiState.marketWatchlist.take(3).joinToString(", ") { it.shortLabel }})",
                        onClick = onOpenWatchlistSheet
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.LocationCity,
                        badgeStart = Color(0xFFF59E0B),
                        badgeEnd = Color(0xFFEF4444),
                        title = "Local Edition (City, State or Region)",
                        subtitle = uiState.selectedCity,
                        onClick = onOpenCityPicker
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.DoneAll,
                        badgeStart = Color(0xFF3B82F6),
                        badgeEnd = Color(0xFF6366F1),
                        title = "Mark All Stories Read",
                        subtitle = "${uiState.articles.count { !it.isRead }} unread stories",
                        onClick = onMarkAllRead
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.CleaningServices,
                        badgeStart = Color(0xFFEC4899),
                        badgeEnd = Color(0xFFF43F5E),
                        title = "Clear Cached Articles",
                        subtitle = "Frees storage while preserving reading lists & sources",
                        onClick = onClearCache
                    )
                }
            }

            // 5. Cross-Device Sync & OPML Backup Section
            item(key = "sync_backup") {
                SettingsSectionCard(title = "CROSS-DEVICE SYNC & BACKUP") {
                    SettingsActionRow(
                        icon = Icons.Rounded.Sync,
                        badgeStart = Color(0xFF2563EB),
                        badgeEnd = Color(0xFF0EA5E9),
                        title = "Export Sync Snapshot (.json)",
                        subtitle = "Save sources, reading lists, topics, mutes & watchlist for another device",
                        onClick = onExportSyncSnapshot
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.FileDownload,
                        badgeStart = Color(0xFF0F766E),
                        badgeEnd = Color(0xFF10B981),
                        title = "Import Sync Snapshot (.json)",
                        subtitle = "Restore & merge your reading lists, topics, and sources",
                        onClick = onImportSyncSnapshot
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.FileUpload,
                        badgeStart = Color(0xFF6D28D9),
                        badgeEnd = Color(0xFF4338CA),
                        title = "Export Feeds as OPML",
                        subtitle = "Standard .opml compatible with Feedly, Inoreader & NetNewsWire",
                        onClick = onExportOpml
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.RssFeed,
                        badgeStart = Color(0xFFD9532F),
                        badgeEnd = Color(0xFFF59E0B),
                        title = "Import OPML Subscriptions",
                        subtitle = "Bring your existing RSS list from any other reader",
                        onClick = onImportOpml
                    )
                }
            }

            // 5. Verified Security & Privacy Shield Card
            item(key = "about_security") {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = healthColors.healthyContainer.copy(alpha = 0.55f),
                        contentColor = healthColors.onHealthyContainer
                    ),
                    border = BorderStroke(1.dp, healthColors.healthy.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                border = BorderStroke(1.dp, healthColors.healthy.copy(alpha = 0.25f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                    contentDescription = "Folio logo",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .scale(1.45f)
                                )
                            }
                            Column {
                                Text(
                                    text = "Folio · Privacy Shield",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = healthColors.onHealthyContainer
                                )
                                Text(
                                    text = "Folio v${BuildConfig.VERSION_NAME} · 100% on-device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = healthColors.onHealthyContainer.copy(alpha = 0.85f)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("HTTPS-Only", "SSRF Shield", "Safe URI Filter", "2 MB Guard", "No Backup").forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = healthColors.healthyContainer,
                                    contentColor = healthColors.onHealthyContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(13.dp))
                                        Text(tag, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ExpressiveFloatingHeader(
            visible = chromeController.isVisible,
            title = "Settings",
            subtitle = "Theme, fonts, sources & preferences",
            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
            leadingShape = CircleShape,
            leadingContainerColor = cs.surfaceContainerHighest,
            leadingContentColor = cs.onSurface,
            onLeadingClick = onBack,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    badgeStart: Color,
    badgeEnd: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (checked) cs.primaryContainer else cs.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) cs.onPrimaryContainer else cs.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    badgeStart: Color,
    badgeEnd: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .bouncyClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(cs.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.onSecondaryContainer,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsFontOptionCard(
    fontOption: AppFontFamily,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val family = resolveAppFontFamily(fontOption)
    val bg = if (selected) cs.primaryContainer else cs.surfaceContainerHigh
    val fg = if (selected) cs.onPrimaryContainer else cs.onSurface
    val subFg = if (selected) cs.onPrimaryContainer.copy(alpha = 0.78f) else cs.onSurfaceVariant
    val borderColor = if (selected) cs.primary else Color.Transparent

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .border(1.5.dp, borderColor, MaterialTheme.shapes.large)
            .bouncyClickable(pressedScale = 0.96f, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = bg,
        contentColor = fg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aa",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = family,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (selected) cs.primary else cs.onSurface
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = fontOption.label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = family,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = fg
            )
            Text(
                text = fontOption.tagline,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = family
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = subFg
            )
        }
    }
}

@Composable
private fun SettingsThemeTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val bg = if (selected) cs.primaryContainer else cs.surfaceContainerHigh
    val fg = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
    val borderColor = if (selected) cs.primary else Color.Transparent

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .border(1.5.dp, borderColor, MaterialTheme.shapes.medium)
            .bouncyClickable(pressedScale = 0.95f, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = bg,
        contentColor = fg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsPaletteSwatch(
    palette: AppColorPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = palettePreview(palette)
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    else MaterialTheme.colorScheme.surfaceContainerHigh
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .border(2.dp, borderColor, MaterialTheme.shapes.large)
            .bouncyClickable(pressedScale = 0.95f, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = bg,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialShapes.Cookie9Sided.toShape()),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawArc(preview.primary, 180f, 180f, true, Offset.Zero, Size(size.width, size.height))
                    drawArc(preview.secondary, 0f, 90f, true, Offset.Zero, Size(size.width, size.height))
                    drawArc(preview.tertiary, 90f, 90f, true, Offset.Zero, Size(size.width, size.height))
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Text(
                text = palette.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
