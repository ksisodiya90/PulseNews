package com.pulsenews.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

private enum class ActiveSettingsSheet {
    NONE,
    PALETTE,
    FONT_STUDIO,
    LAYOUT_AND_FLIP,
    BACKUP_AND_SYNC,
    LICENSES_AND_LEGAL
}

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
    val unreadCount = remember(uiState.articles) { uiState.articles.count { !it.isRead } }
    val cs = MaterialTheme.colorScheme

    var activeSheet by remember { mutableStateOf(ActiveSettingsSheet.NONE) }
    var expandVisualEffects by remember { mutableStateOf(false) }
    var expandFeedIntelligence by remember { mutableStateOf(false) }
    var expandDataSaver by remember { mutableStateOf(false) }

    val visualEffectsSummary = remember(
        uiState.colorfulCards,
        uiState.dynamicBackground,
        uiState.matteGrainEnabled,
        uiState.highRefreshRate,
        uiState.detectedMaxRefreshHz
    ) {
        buildList {
            if (uiState.dynamicBackground) add("Ambient")
            if (uiState.matteGrainEnabled) add("Grain")
            if (uiState.colorfulCards) add("Card Tints")
            if (uiState.highRefreshRate && uiState.detectedMaxRefreshHz > 60) add("${uiState.detectedMaxRefreshHz} Hz")
        }.ifEmpty { listOf("Minimal static mode") }.joinToString(" · ")
    }

    val feedIntelligenceSummary = remember(uiState.personalizedRanking, uiState.groupStoryClusters) {
        buildList {
            add(if (uiState.personalizedRanking) "For You Ranking" else "Chronological")
            if (uiState.groupStoryClusters) add("Story Clusters")
        }.joinToString(" · ")
    }

    val dataSaverSummary = remember(uiState.dataSaverMode, uiState.noImageMode, uiState.wifiOnlyOfflineSync) {
        buildList {
            if (uiState.noImageMode) add("No Images")
            else if (uiState.dataSaverMode) add("Data-Saver")
            if (uiState.wifiOnlyOfflineSync) add("Wi-Fi Offline")
        }.ifEmpty { listOf("Standard quality · all networks") }.joinToString(" · ")
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. RSS Sources & Feed Health Hub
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
                                    .size(46.dp)
                                    .clip(MaterialShapes.Sunny.toShape())
                                    .background(cs.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RssFeed,
                                    contentDescription = null,
                                    tint = cs.onPrimary,
                                    modifier = Modifier.size(23.dp)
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

            // 2. Look & Typography (Clean, Scannable Pickers)
            item(key = "look_typography") {
                SettingsSectionCard(title = "LOOK & TYPOGRAPHY") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsThemeTile(
                            label = "System",
                            icon = Icons.Rounded.BrightnessAuto,
                            selected = uiState.themeMode == ThemeMode.SYSTEM,
                            onClick = { onThemeModeSelected(ThemeMode.SYSTEM) },
                            modifier = Modifier.weight(1f)
                        )
                        SettingsThemeTile(
                            label = "Light",
                            icon = Icons.Rounded.LightMode,
                            selected = uiState.themeMode == ThemeMode.LIGHT,
                            onClick = { onThemeModeSelected(ThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f)
                        )
                        SettingsThemeTile(
                            label = "Dark",
                            icon = Icons.Rounded.DarkMode,
                            selected = uiState.themeMode == ThemeMode.DARK,
                            onClick = { onThemeModeSelected(ThemeMode.DARK) },
                            modifier = Modifier.weight(1f)
                        )
                        SettingsThemeTile(
                            label = "AMOLED",
                            icon = Icons.Rounded.Contrast,
                            selected = uiState.themeMode == ThemeMode.AMOLED,
                            onClick = { onThemeModeSelected(ThemeMode.AMOLED) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    SettingsDivider()

                    // Color Palette Picker Row (Opens clean 11-palette sheet)
                    val activePreview = palettePreview(uiState.colorPalette)
                    SettingsCustomLeadingRow(
                        title = "Color Palette",
                        subtitle = "${uiState.colorPalette.label} · ${if (uiState.colorPalette.isMattePastel) "Soft Matte Pastel" else "Classic Editorial"}",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(MaterialShapes.Cookie9Sided.toShape()),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    drawArc(activePreview.primary, 180f, 180f, true, Offset.Zero, Size(size.width, size.height))
                                    drawArc(activePreview.secondary, 0f, 90f, true, Offset.Zero, Size(size.width, size.height))
                                    drawArc(activePreview.tertiary, 90f, 90f, true, Offset.Zero, Size(size.width, size.height))
                                }
                            }
                        },
                        onClick = { activeSheet = ActiveSettingsSheet.PALETTE }
                    )

                    SettingsDivider()

                    // App Font Picker Row (Opens Live Preview + 12-font Studio sheet)
                    val activeFontFamily = resolveAppFontFamily(uiState.appFontFamily)
                    SettingsCustomLeadingRow(
                        title = "App Font",
                        subtitle = "${uiState.appFontFamily.label} · ${uiState.appFontFamily.styleGroup} (${AppFontFamily.entries.size} fonts)",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cs.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Aa",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = activeFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = cs.onPrimaryContainer
                                )
                            }
                        },
                        onClick = { activeSheet = ActiveSettingsSheet.FONT_STUDIO }
                    )

                    SettingsDivider()

                    // Compact Reader Text Size Slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reader Text Size",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = cs.secondaryContainer,
                                contentColor = cs.onSecondaryContainer
                            ) {
                                Text(
                                    text = "${(uiState.readerFontScale * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Slider(
                            value = uiState.readerFontScale,
                            onValueChange = onFontScaleChange,
                            valueRange = 0.85f..1.45f,
                            steps = 5
                        )
                    }

                    SettingsDivider()

                    // Collapsible Visual Polish & Display Options
                    SettingsExpandableHeaderRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Visual Effects & Display",
                        summary = visualEffectsSummary,
                        expanded = expandVisualEffects,
                        onToggle = { expandVisualEffects = !expandVisualEffects }
                    )

                    AnimatedVisibility(
                        visible = expandVisualEffects,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            SettingsSwitchRow(
                                icon = Icons.Rounded.BlurOn,
                                title = "Dynamic Ambient Background",
                                subtitle = "Subtle GPU wash matching your theme palette",
                                checked = uiState.dynamicBackground,
                                onCheckedChange = onDynamicBackgroundChange
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Grain,
                                title = "Matte Paper Grain",
                                subtitle = "Fine frosted micro-grain finish across screens",
                                checked = uiState.matteGrainEnabled,
                                onCheckedChange = onMatteGrainChange
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "Subtle Card Tints",
                                subtitle = "Soft color tint on story cards (off for monochrome)",
                                checked = uiState.colorfulCards,
                                onCheckedChange = onColorfulCardsChange
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Speed,
                                title = "High Refresh Rate",
                                subtitle = if (uiState.detectedMaxRefreshHz > 60) {
                                    if (uiState.highRefreshRate) "Fluid ${uiState.detectedMaxRefreshHz} Hz display active"
                                    else "Display supports up to ${uiState.detectedMaxRefreshHz} Hz"
                                } else {
                                    "Standard 60 Hz display detected"
                                },
                                checked = uiState.highRefreshRate,
                                onCheckedChange = onHighRefreshRateChange
                            )
                        }
                    }
                }
            }

            // 3. Reading, Feed & Editions
            item(key = "reading_feed") {
                SettingsSectionCard(title = "READING & FEED") {
                    SettingsActionRow(
                        icon = Icons.AutoMirrored.Rounded.ViewQuilt,
                        title = "Layout & Flip Animation",
                        subtitle = "${uiState.feedLayoutMode.label} feed · ${uiState.flipAnimationStyle.label} flip",
                        onClick = { activeSheet = ActiveSettingsSheet.LAYOUT_AND_FLIP }
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.Tune,
                        title = "Topics, Follows & Mutes",
                        subtitle = "${uiState.followedTopics.size} followed · ${uiState.mutedKeywords.size} muted",
                        onClick = onOpenTopicControls
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.LocationCity,
                        title = "Local Edition",
                        subtitle = uiState.selectedCity,
                        onClick = onOpenCityPicker
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Rounded.ShowChart,
                        title = "Market & Bullion Ticker",
                        subtitle = "Gold, Silver, indices & stocks bar on Today",
                        checked = uiState.showMarketTicker,
                        onCheckedChange = onShowMarketTickerChange
                    )
                    AnimatedVisibility(
                        visible = uiState.showMarketTicker,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.Diamond,
                                title = "Customize Market Watchlist",
                                subtitle = "${uiState.marketWatchlist.size} pinned (${uiState.marketWatchlist.take(3).joinToString(", ") { it.shortLabel }})",
                                onClick = onOpenWatchlistSheet
                            )
                        }
                    }
                    SettingsDivider()
                    SettingsExpandableHeaderRow(
                        icon = Icons.AutoMirrored.Rounded.CompareArrows,
                        title = "Feed Ranking & Clustering",
                        summary = feedIntelligenceSummary,
                        expanded = expandFeedIntelligence,
                        onToggle = { expandFeedIntelligence = !expandFeedIntelligence }
                    )
                    AnimatedVisibility(
                        visible = expandFeedIntelligence,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Tune,
                                title = "For You Interest Ranking",
                                subtitle = "Mix followed topics with source diversity",
                                checked = uiState.personalizedRanking,
                                onCheckedChange = onPersonalizedRankingChange
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.AutoMirrored.Rounded.CompareArrows,
                                title = "Multi-Source Story Clusters",
                                subtitle = "Group coverage of the same event across outlets",
                                checked = uiState.groupStoryClusters,
                                onCheckedChange = onGroupClustersChange
                            )
                        }
                    }
                }
            }

            // 4. Audio & Offline Commute
            item(key = "audio_offline") {
                SettingsSectionCard(title = "AUDIO & OFFLINE COMMUTE") {
                    SettingsActionRow(
                        icon = Icons.Rounded.RecordVoiceOver,
                        title = "Audio Hub & Voice Studio",
                        subtitle = "$activeVoiceLabel · Player, Queue & Sleep Timer",
                        onClick = onOpenVoiceStudio
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.AutoStories,
                        title = "Auto-Extract Full Articles",
                        subtitle = "${uiState.offlineReadyCount} full stories ready offline right now",
                        checked = uiState.autoExtractEnabled,
                        onCheckedChange = onAutoExtractChange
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
                            Text("Download Commute Pack (${uiState.offlineReadyCount} Ready)")
                        }
                    }
                    SettingsDivider()
                    SettingsExpandableHeaderRow(
                        icon = Icons.Rounded.DataSaverOn,
                        title = "Data-Saver & Bandwidth",
                        summary = dataSaverSummary,
                        expanded = expandDataSaver,
                        onToggle = { expandDataSaver = !expandDataSaver }
                    )
                    AnimatedVisibility(
                        visible = expandDataSaver,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            SettingsSwitchRow(
                                icon = Icons.Rounded.DataSaverOn,
                                title = "Data-Saver Mode",
                                subtitle = "Downsample images on slow or metered connections",
                                checked = uiState.dataSaverMode,
                                onCheckedChange = onDataSaverModeChange
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.HideImage,
                                title = "No Image Mode",
                                subtitle = "Pure text cards for ultra-low bandwidth",
                                checked = uiState.noImageMode,
                                onCheckedChange = onNoImageModeChange
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Wifi,
                                title = "Wi-Fi-Only Pre-Download",
                                subtitle = "Wait for unmetered Wi-Fi before caching articles",
                                checked = uiState.wifiOnlyOfflineSync,
                                onCheckedChange = onWifiOnlyOfflineChange
                            )
                        }
                    }
                }
            }

            // 5. Backup, Storage & Legal
            item(key = "backup_storage_legal") {
                SettingsSectionCard(title = "BACKUP, STORAGE & LEGAL") {
                    SettingsActionRow(
                        icon = Icons.Rounded.Sync,
                        title = "Sync & OPML Backup",
                        subtitle = "Export or import snapshots (.json) and feed lists (.opml)",
                        onClick = { activeSheet = ActiveSettingsSheet.BACKUP_AND_SYNC }
                    )
                    SettingsDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onMarkAllRead,
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surfaceContainerHigh,
                            contentColor = cs.onSurface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                Column {
                                    Text("Mark All Read", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text("$unreadCount unread", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                        Surface(
                            onClick = onClearCache,
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surfaceContainerHigh,
                            contentColor = cs.onSurface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                Column {
                                    Text("Clear Cache", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text("Keeps saved items", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.Gavel,
                        title = "Open-Source Licenses & Legal",
                        subtitle = "SIL OFL 1.1 fonts · Apache 2.0 / MIT · Copyright notice",
                        onClick = { activeSheet = ActiveSettingsSheet.LICENSES_AND_LEGAL }
                    )
                }
            }

            // 6. Verified Privacy & Security Shield Card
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
                                modifier = Modifier.size(44.dp)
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
                                    text = "Folio · Privacy & Security Shield",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = healthColors.onHealthyContainer
                                )
                                Text(
                                    text = "Folio v${BuildConfig.VERSION_NAME} · 100% on-device · zero trackers",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = healthColors.onHealthyContainer.copy(alpha = 0.85f)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("HTTPS-Only", "DNS SSRF Guard", "No Cloud Backup", "2 MB Cap", "Paywall Respect").forEach { tag ->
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
            subtitle = "Theme, fonts, feed & privacy",
            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
            leadingShape = CircleShape,
            leadingContainerColor = cs.surfaceContainerHighest,
            leadingContentColor = cs.onSurface,
            onLeadingClick = onBack,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    // Focused Modal Bottom Sheets keep main Settings crisp and fast to scan
    when (activeSheet) {
        ActiveSettingsSheet.NONE -> Unit

        ActiveSettingsSheet.PALETTE -> {
            ColorPalettePickerSheet(
                selectedPalette = uiState.colorPalette,
                onPaletteSelected = onPaletteSelected,
                onDismiss = { activeSheet = ActiveSettingsSheet.NONE }
            )
        }

        ActiveSettingsSheet.FONT_STUDIO -> {
            FontStudioPickerSheet(
                selectedFont = uiState.appFontFamily,
                onFontSelected = onFontFamilySelected,
                onDismiss = { activeSheet = ActiveSettingsSheet.NONE }
            )
        }

        ActiveSettingsSheet.LAYOUT_AND_FLIP -> {
            LayoutAndFlipPickerSheet(
                selectedLayout = uiState.feedLayoutMode,
                selectedFlipStyle = uiState.flipAnimationStyle,
                onLayoutSelected = onLayoutSelected,
                onFlipStyleSelected = onFlipStyleSelected,
                onDismiss = { activeSheet = ActiveSettingsSheet.NONE }
            )
        }

        ActiveSettingsSheet.BACKUP_AND_SYNC -> {
            BackupAndSyncSheet(
                onExportSyncSnapshot = {
                    activeSheet = ActiveSettingsSheet.NONE
                    onExportSyncSnapshot()
                },
                onImportSyncSnapshot = {
                    activeSheet = ActiveSettingsSheet.NONE
                    onImportSyncSnapshot()
                },
                onExportOpml = {
                    activeSheet = ActiveSettingsSheet.NONE
                    onExportOpml()
                },
                onImportOpml = {
                    activeSheet = ActiveSettingsSheet.NONE
                    onImportOpml()
                },
                onDismiss = { activeSheet = ActiveSettingsSheet.NONE }
            )
        }

        ActiveSettingsSheet.LICENSES_AND_LEGAL -> {
            LicensesAndLegalSheet(
                onDismiss = { activeSheet = ActiveSettingsSheet.NONE }
            )
        }
    }
}

@Composable
private fun ColorPalettePickerSheet(
    selectedPalette: AppColorPalette,
    onPaletteSelected: (AppColorPalette) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Color Palette",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurface
                )
                Text(
                    text = "Consistent palette applied across every screen and card",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            Text(
                text = "SOFT MATTE PASTELS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = cs.primary
            )
            val mattePastels = remember { AppColorPalette.entries.filter { it.isMattePastel } }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mattePastels.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { palette ->
                            SettingsPaletteSwatch(
                                palette = palette,
                                selected = selectedPalette == palette,
                                onClick = { onPaletteSelected(palette) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            Text(
                text = "CLASSIC EDITORIAL",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = cs.primary
            )
            val classicPalettes = remember { AppColorPalette.entries.filter { !it.isMattePastel } }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                classicPalettes.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { palette ->
                            SettingsPaletteSwatch(
                                palette = palette,
                                selected = selectedPalette == palette,
                                onClick = { onPaletteSelected(palette) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FontStudioPickerSheet(
    selectedFont: AppFontFamily,
    onFontSelected: (AppFontFamily) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    val groupedFonts = remember { AppFontFamily.entries.groupBy { it.styleGroup } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "App Font Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Applies everywhere across Folio",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer
                ) {
                    Text(
                        text = "${AppFontFamily.entries.size} fonts",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Live Reading Preview Card in the currently selected font
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "LIVE PREVIEW · ${selectedFont.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Clear headlines & calm long-form reading.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Every headline, card, button, and article across Folio switches instantly to match your reading comfort.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            groupedFonts.forEach { (groupTitle, fonts) ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = groupTitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurfaceVariant
                    )
                    fonts.chunked(2).forEach { rowFonts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowFonts.forEach { fontOption ->
                                SettingsFontOptionCard(
                                    fontOption = fontOption,
                                    selected = selectedFont == fontOption,
                                    onClick = { onFontSelected(fontOption) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(2 - rowFonts.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayoutAndFlipPickerSheet(
    selectedLayout: FeedLayoutMode,
    selectedFlipStyle: FlipAnimationStyle,
    onLayoutSelected: (FeedLayoutMode) -> Unit,
    onFlipStyleSelected: (FlipAnimationStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Layout & Flip Animation",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface
            )

            Text(
                text = "DEFAULT FEED LAYOUT",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = cs.primary
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FeedLayoutMode.entries.chunked(2).forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowModes.forEach { mode ->
                            TonalToggleButton(
                                checked = selectedLayout == mode,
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

            Spacer(Modifier.height(4.dp))
            Text(
                text = "FLIP CARD ANIMATION",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = cs.primary
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlipAnimationStyle.entries.forEach { style ->
                    val isSelected = selectedFlipStyle == style
                    Surface(
                        onClick = { onFlipStyleSelected(style) },
                        shape = MaterialTheme.shapes.large,
                        color = if (isSelected) cs.primaryContainer else cs.surfaceContainerHigh,
                        contentColor = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                        border = BorderStroke(1.5.dp, if (isSelected) cs.primary else Color.Transparent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = style.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = cs.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupAndSyncSheet(
    onExportSyncSnapshot: () -> Unit,
    onImportSyncSnapshot: () -> Unit,
    onExportOpml: () -> Unit,
    onImportOpml: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Sync & OPML Backup",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface
            )
            Text(
                text = "Keep full ownership of your subscriptions, bookmarks, and preferences with portable files.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            SettingsActionRow(
                icon = Icons.Rounded.Sync,
                title = "Export Sync Snapshot (.json)",
                subtitle = "Save sources, reading lists, topics, mutes & watchlist",
                onClick = onExportSyncSnapshot
            )
            SettingsDivider()
            SettingsActionRow(
                icon = Icons.Rounded.FileDownload,
                title = "Import Sync Snapshot (.json)",
                subtitle = "Restore & merge your reading lists, topics, and sources",
                onClick = onImportSyncSnapshot
            )
            SettingsDivider()
            SettingsActionRow(
                icon = Icons.Rounded.FileUpload,
                title = "Export Feeds as OPML (.opml)",
                subtitle = "Standard OPML file compatible with any RSS reader",
                onClick = onExportOpml
            )
            SettingsDivider()
            SettingsActionRow(
                icon = Icons.Rounded.RssFeed,
                title = "Import OPML Subscriptions",
                subtitle = "Bring your existing RSS list from any other reader",
                onClick = onImportOpml
            )
        }
    }
}

@Composable
private fun LicensesAndLegalSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Open-Source Licenses & Legal",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurface
                )
                Text(
                    text = "Folio v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            LegalNoticeBlock(
                heading = "Independent RSS Reader & Copyright",
                body = "Folio is an independent RSS, Atom, and JSON Feed client. News headlines, summaries, and articles remain the intellectual property of their respective publishers. Folio links directly to original publisher pages, preserves author/photo attribution, respects publisher paywall metadata (isAccessibleForFree=false), and never claims affiliation with any news organization or market data provider. All third-party trademarks belong to their respective owners."
            )

            LegalNoticeBlock(
                heading = "Bundled Typefaces (SIL Open Font License 1.1)",
                body = "The 11 bundled typefaces are distributed under the SIL Open Font License (OFL) Version 1.1: Inter, Atkinson Hyperlegible Next, Lexend, DM Sans, Plus Jakarta Sans, Space Grotesk, Literata, Source Serif 4, Newsreader, Lora, and JetBrains Mono. Full license terms permit commercial redistribution, subsetting, and bundling without royalties."
            )

            LegalNoticeBlock(
                heading = "Open-Source Libraries (Apache 2.0 & MIT)",
                body = "Built with AndroidX Jetpack Compose, Material 3, Room, WorkManager, Navigation, Browser Custom Tabs, Kotlin Coroutines, OkHttp, and Coil (Apache License 2.0), plus Jsoup HTML Parser (MIT License)."
            )

            LegalNoticeBlock(
                heading = "Dictionary & Reference Data",
                body = "On-demand word definitions and encyclopedia summaries are fetched directly by the user from Wiktionary / Wikipedia (licensed under CC BY-SA 4.0) and Free Dictionary API. Folio does not collect, track, or sell your reading history."
            )
        }
    }
}

@Composable
private fun LegalNoticeBlock(
    heading: String,
    body: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = cs.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 10.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )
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
private fun SettingsCustomLeadingRow(
    title: String,
    subtitle: String,
    leading: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .bouncyClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        leading()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
private fun SettingsExpandableHeaderRow(
    icon: ImageVector,
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onToggle)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (expanded) cs.primaryContainer else cs.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (expanded) cs.onPrimaryContainer else cs.onSurfaceVariant,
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
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Collapse" else "Expand",
            tint = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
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
            .padding(vertical = 3.dp),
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
