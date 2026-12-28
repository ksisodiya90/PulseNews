package com.pulsenews.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.data.remote.DictionaryEntry
import com.pulsenews.app.data.remote.DictionaryLookupResult
import com.pulsenews.app.data.remote.UrlSecurity
import com.pulsenews.app.data.remote.WordLookupHelper
import com.pulsenews.app.domain.engine.NewsIntelligenceEngine
import com.pulsenews.app.domain.model.AppFontFamily
import com.pulsenews.app.ui.components.AudioMiniPlayerBar
import com.pulsenews.app.ui.components.HeaderPillIconButton
import com.pulsenews.app.ui.components.rememberScrollChromeController
import com.pulsenews.app.ui.theme.PlayfulPalette
import com.pulsenews.app.ui.theme.bouncyClickable
import com.pulsenews.app.ui.theme.resolveAppFontFamily
import com.pulsenews.app.ui.util.ArticleAudioController
import com.pulsenews.app.ui.util.Formatters
import com.pulsenews.app.ui.util.rememberAdaptiveImageModel
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ArticleReaderScreen(
    article: ArticleEntity?,
    isExtractingFullArticle: Boolean,
    noImageMode: Boolean,
    dataSaverMode: Boolean,
    fontScale: Float,
    appFontFamily: AppFontFamily,
    availableReadingLists: List<String>,
    audioController: ArticleAudioController,
    onRequestExtractFull: (articleId: Long, force: Boolean) -> Unit,
    onBack: () -> Unit,
    onToggleBookmark: (Long) -> Unit,
    onSaveToReadingList: (articleId: Long, listName: String) -> Unit,
    onSaveHighlight: (article: ArticleEntity, quoteText: String) -> Unit,
    onLookupWord: suspend (String) -> DictionaryLookupResult,
    onFontScaleChange: (Float) -> Unit,
    onAppFontFamilyChange: (AppFontFamily) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val chromeController = rememberScrollChromeController()
    var showTypographySheet by remember { mutableStateOf(false) }
    var showReadingListSheet by remember { mutableStateOf(false) }
    var quoteToShare by remember { mutableStateOf<String?>(null) }
    var lightboxImageUrl by remember { mutableStateOf<String?>(null) }
    var loadGalleryUnderDataSaver by remember(article?.id) { mutableStateOf(false) }

    // Instant Single-Word Dictionary Lookup state
    var dictionaryWord by remember { mutableStateOf<String?>(null) }
    var dictionaryLookupNonce by remember { mutableIntStateOf(0) }
    var isLookingUpWord by remember { mutableStateOf(false) }
    var dictionaryResult by remember { mutableStateOf<DictionaryLookupResult?>(null) }

    fun triggerWordLookup(word: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        dictionaryWord = word
        dictionaryLookupNonce++
    }

    LaunchedEffect(dictionaryWord, dictionaryLookupNonce) {
        val target = dictionaryWord
        if (target.isNullOrBlank()) {
            dictionaryResult = null
            isLookingUpWord = false
        } else {
            isLookingUpWord = true
            dictionaryResult = null
            dictionaryResult = onLookupWord(target)
            isLookingUpWord = false
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(article?.id, article?.fullContentFetched) {
        if (article != null && !article.fullContentFetched) {
            onRequestExtractFull(article.id, false)
        }
    }

    LaunchedEffect(scrollState) {
        var previousScroll = scrollState.value
        snapshotFlow { scrollState.value }.collect { currentScroll ->
            val deltaY = (previousScroll - currentScroll).toFloat()
            previousScroll = currentScroll
            if (currentScroll <= 12) {
                chromeController.show()
            } else {
                chromeController.onScrollDelta(deltaY)
            }
        }
    }

    val scrollProgress by remember {
        derivedStateOf {
            if (scrollState.maxValue <= 0) 0f
            else (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
        }
    }

    val showScrollToTop by remember {
        derivedStateOf { scrollState.value > 450 }
    }

    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effectsSpring = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (article == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ContainedLoadingIndicator()
            }
        } else {
            val bodyFontSize = (17f * fontScale).sp
            val bodyLineHeight = (28.5f * fontScale).sp
            val cardPalette = PlayfulPalette.cardGradientFor(article.id, article.sourceCategory)
            val categoryIcon = PlayfulPalette.categoryIcon(article.sourceCategory)
            val heroModel = rememberAdaptiveImageModel(article.imageUrl, dataSaverMode, isHero = true)

            val allBlocks = remember(article.readableBody, article.summary) {
                article.readableBody
                    .ifBlank { article.summary }
                    .split("\n\n")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
            }

            // Separate inline photos into a clean, restrained gallery when there are 2+ photos
            val inlineImages = remember(allBlocks) {
                allBlocks.filter { it.startsWith("[IMG]") }
                    .map { it.removePrefix("[IMG]").trim() }
                    .filter { it.startsWith("http", ignoreCase = true) }
                    .distinct()
            }
            val textBlocks = remember(allBlocks) {
                allBlocks.filterNot { it.startsWith("[IMG]") }
            }
            val narrationParagraphs = remember(article.title, textBlocks) {
                listOf(article.title) + textBlocks.map {
                    it.removePrefix("## ").removePrefix("> ").removePrefix("• ").trim()
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { chromeController.toggle() }
                        )
                    }
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = statusBarTop + 88.dp,
                        bottom = navBarBottom + 136.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Category + Read Time + Reading List pills
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = cardPalette.badgeBg,
                        contentColor = cardPalette.badgeFg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(categoryIcon, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text(
                                text = article.cityName ?: article.sourceCategory,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = "${article.readTimeMinutes} min read",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    if (article.isBookmarked) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.bouncyClickable(pressedScale = 0.94f) {
                                showReadingListSheet = true
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.FolderSpecial, contentDescription = null, modifier = Modifier.size(13.dp))
                                Text(
                                    text = article.readingList.ifBlank { "Saved" },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Editorial Headline (inherits unified global app font; tap any word for meaning)
                WordTappableText(
                    text = article.title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    onWordTap = ::triggerWordLookup,
                    onEmptyTap = { chromeController.toggle() }
                )

                val byline = buildString {
                    if (!article.author.isNullOrBlank()) {
                        append("By ${article.author}")
                        append(" · ")
                    }
                    append(Formatters.readerTimestamp(article.publishedAt))
                }
                Text(
                    text = byline,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Restrained Hero Image (click to zoom lightbox)
                if (!noImageMode && !article.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = heroModel,
                        contentDescription = article.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(MaterialTheme.shapes.extraLarge)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { lightboxImageUrl = article.imageUrl }
                    )
                }

                // Restrained Adaptive Video Card (zero autoplay, never stalls low-bandwidth devices!)
                if (!article.mediaVideoUrl.isNullOrBlank()) {
                    val videoUrl = article.mediaVideoUrl
                    val hostLabel = remember(videoUrl) {
                        when {
                            videoUrl.contains("youtube", true) || videoUrl.contains("youtu.be", true) -> "YouTube Video"
                            videoUrl.contains("vimeo", true) -> "Vimeo Video"
                            else -> "Embedded Video"
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable {
                                openInCustomTab(context, videoUrl)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircleOutline,
                                    contentDescription = "Play video",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = hostLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Bandwidth-safe preview · Tap to watch without autoplay",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.OpenInBrowser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Live extraction wavy indicator banner
                AnimatedVisibility(
                    visible = isExtractingFullArticle,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Extracting full article for Reader Mode…",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                // Particle-style 100% On-Device 3-Point Key Takeaways (TL;DR)
                val keyTakeaways = remember(article.id, article.fullContentText, article.summary) {
                    NewsIntelligenceEngine.extractKeyTakeaways(article, maxBullets = 3)
                }
                var showTakeaways by remember(article.id) { mutableStateOf(true) }
                if (keyTakeaways.size >= 2) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClickable(pressedScale = 0.98f) { showTakeaways = !showTakeaways },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "KEY TAKEAWAYS · ${keyTakeaways.size}-POINT TL;DR",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (showTakeaways) "Hide" else "Show",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                                )
                            }
                            AnimatedVisibility(visible = showTakeaways) {
                                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    keyTakeaways.forEach { bullet ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                text = "•",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Black,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            WordTappableText(
                                                text = bullet,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    lineHeight = 19.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                onWordTap = ::triggerWordLookup,
                                                onEmptyTap = { chromeController.toggle() }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // Subtle hint for single-word Dictionary lookup & Readwise-style highlights
                Text(
                    text = "Tip: Tap any word for its meaning · Long-press a paragraph to highlight or quote",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )

                // Structured Full-Article Text Blocks with single-word dictionary tap & long-press quote share
                textBlocks.forEachIndexed { idx, block ->
                    val isBeingSpoken = audioController.isActive &&
                        audioController.currentTitle == article.title &&
                        audioController.currentSegmentIndex == idx + 1

                    val spokenBg = if (isBeingSpoken) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                    } else Color.Transparent

                    when {
                        block.startsWith("## ") -> {
                            WordTappableText(
                                text = block.removePrefix("## ").trim(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                onWordTap = ::triggerWordLookup,
                                onEmptyTap = { chromeController.toggle() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(spokenBg)
                                    .padding(top = 6.dp)
                            )
                        }
                        block.startsWith("> ") -> {
                            val cleanQuote = block.removePrefix("> ").trim()
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (isBeingSpoken) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    WordTappableText(
                                        text = cleanQuote,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontStyle = FontStyle.Italic,
                                            fontSize = bodyFontSize,
                                            lineHeight = bodyLineHeight
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        onWordTap = ::triggerWordLookup,
                                        onEmptyTap = { chromeController.toggle() },
                                        onLongPress = { quoteToShare = cleanQuote },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        else -> {
                            WordTappableText(
                                text = block,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = bodyFontSize,
                                    lineHeight = bodyLineHeight
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                onWordTap = ::triggerWordLookup,
                                onEmptyTap = { chromeController.toggle() },
                                onLongPress = { quoteToShare = block },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(spokenBg)
                                    .padding(horizontal = if (isBeingSpoken) 6.dp else 0.dp, vertical = if (isBeingSpoken) 4.dp else 0.dp)
                            )
                        }
                    }
                }

                // Restrained Editorial Photo Gallery (never hijacks vertical scrolling; Data-Saver click-to-load)
                if (!noImageMode && inlineImages.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    if (dataSaverMode && !loadGalleryUnderDataSaver) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable { loadGalleryUnderDataSaver = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Photo Gallery (${inlineImages.size} ${if (inlineImages.size == 1) "photo" else "photos"})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Data Saver active · Tap to load compressed images",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Story Gallery (${inlineImages.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(end = 8.dp)
                            ) {
                                itemsIndexed(inlineImages, key = { idx, url -> "${idx}_$url" }) { idx, imgUrl ->
                                    val galleryModel = rememberAdaptiveImageModel(imgUrl, dataSaverMode, isHero = false)
                                    Box(
                                        modifier = Modifier
                                            .width(240.dp)
                                            .aspectRatio(16f / 10f)
                                            .clip(MaterialTheme.shapes.large)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .clickable { lightboxImageUrl = imgUrl }
                                    ) {
                                        AsyncImage(
                                            model = galleryModel,
                                            contentDescription = "Story image ${idx + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp),
                                            shape = RoundedCornerShape(50),
                                            color = Color.Black.copy(alpha = 0.65f),
                                            contentColor = Color.White
                                        ) {
                                            Text(
                                                text = "${idx + 1}/${inlineImages.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Persistent subtle 3dp reading progress line right below status bar
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(scrollProgress)
                        .fillMaxHeight()
                        .background(PlayfulPalette.cheerfulAccentBrush())
                )
            }

            // Auto-Hiding Material 3 Expressive Floating Reader Top Bar
            AnimatedVisibility(
                visible = chromeController.isVisible,
                enter = slideInVertically(animationSpec = spatialSpring) { -it - 40 } + fadeIn(effectsSpring),
                exit = slideOutVertically(animationSpec = spatialSpring) { -it - 40 } + fadeOut(effectsSpring),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeaderPillIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!noImageMode && !article.sourceIconUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = article.sourceIconUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                )
                            }
                            Text(
                                text = article.sourceTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (article.fullContentFetched && !article.fullContentText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text("Offline", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom area: Floating Audio Mini-Player (if narrating) + Auto-Hiding Reader Pill
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(visible = audioController.isActive) {
                    AudioMiniPlayerBar(audioController = audioController)
                }

                AnimatedVisibility(
                    visible = chromeController.isVisible,
                    enter = slideInVertically(animationSpec = spatialSpring) { it + 80 } + fadeIn(effectsSpring),
                    exit = slideOutVertically(animationSpec = spatialSpring) { it + 80 } + fadeOut(effectsSpring)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            tonalElevation = 6.dp,
                            shadowElevation = 10.dp,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                // Native Offline Audio Narration trigger
                                IconButton(
                                    onClick = {
                                        if (audioController.isActive && audioController.currentTitle == article.title) {
                                            audioController.togglePlayPause()
                                        } else {
                                            audioController.startNarration(
                                                title = article.title,
                                                paragraphs = narrationParagraphs
                                            )
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Listen to article (offline audio)"
                                    )
                                }

                                IconButton(onClick = { showTypographySheet = true }) {
                                    Icon(Icons.Rounded.FormatSize, contentDescription = "Typography")
                                }

                                // Clean Quote / Excerpt Share
                                IconButton(
                                    onClick = {
                                        quoteToShare = NewsIntelligenceEngine.conciseTakeaway(article)
                                    }
                                ) {
                                    Icon(Icons.Rounded.FormatQuote, contentDescription = "Share quote")
                                }

                                // Bookmark + Reading List
                                if (article.isBookmarked) {
                                    Surface(
                                        onClick = { showReadingListSheet = true },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Bookmark, contentDescription = "Reading list", modifier = Modifier.size(19.dp))
                                        }
                                    }
                                } else {
                                    IconButton(onClick = { onToggleBookmark(article.id) }) {
                                        Icon(Icons.Outlined.BookmarkBorder, contentDescription = "Save story")
                                    }
                                }

                                IconButton(
                                    onClick = { onRequestExtractFull(article.id, true) },
                                    enabled = !isExtractingFullArticle
                                ) {
                                    if (isExtractingFullArticle) {
                                        LoadingIndicator(modifier = Modifier.size(20.dp))
                                    } else {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Re-extract full article")
                                    }
                                }

                                IconButton(onClick = { openInCustomTab(context, article.link) }) {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = "Open source")
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showScrollToTop,
                            enter = scaleIn() + fadeIn(),
                            exit = scaleOut() + fadeOut()
                        ) {
                            Surface(
                                onClick = {
                                    scope.launch { scrollState.animateScrollTo(0) }
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                shadowElevation = 8.dp,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Back to top",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Typography Bottom Sheet
    if (showTypographySheet) {
        ModalBottomSheet(
            onDismissRequest = { showTypographySheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Reader Typography",
                    style = MaterialTheme.typography.headlineSmall
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Text Size", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${(fontScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = fontScale,
                        onValueChange = onFontScaleChange,
                        valueRange = 0.85f..1.45f,
                        steps = 5
                    )
                }
                Text(
                    text = "App Font (Applies Everywhere)",
                    style = MaterialTheme.typography.titleSmall
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppFontFamily.entries.chunked(2).forEach { rowFonts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowFonts.forEach { fontOption ->
                                val selected = appFontFamily == fontOption
                                TonalToggleButton(
                                    checked = selected,
                                    onCheckedChange = { onAppFontFamilyChange(fontOption) },
                                    shapes = ToggleButtonDefaults.shapes(),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = fontOption.label,
                                        fontFamily = resolveAppFontFamily(fontOption),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Reading List Picker Sheet
    if (showReadingListSheet && article != null) {
        ModalBottomSheet(
            onDismissRequest = { showReadingListSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Save to Reading List",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
                availableReadingLists.forEach { listName ->
                    val selected = article.isBookmarked && article.readingList.equals(listName, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable {
                                onSaveToReadingList(article.id, listName)
                                showReadingListSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.FolderSpecial, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(listName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (article.isBookmarked) {
                    FilledTonalButton(
                        onClick = {
                            onToggleBookmark(article.id)
                            showReadingListSheet = false
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Remove from Saved")
                    }
                }
            }
        }
    }

    // Clean Quote / Excerpt Share Sheet (no messy UTM/tracking links!)
    if (quoteToShare != null && article != null) {
        var includeCleanLink by remember { mutableStateOf(true) }
        val excerpt = quoteToShare!!
        val formattedShare = remember(excerpt, includeCleanLink, article.title, article.sourceTitle, article.link) {
            NewsIntelligenceEngine.formatCleanQuoteShare(
                quoteText = excerpt,
                articleTitle = article.title,
                sourceTitle = article.sourceTitle,
                articleUrl = article.link,
                includeCleanLink = includeCleanLink
            )
        }

        ModalBottomSheet(
            onDismissRequest = { quoteToShare = null },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Share Clean Excerpt",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                    IconButton(onClick = { quoteToShare = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                // Editorial Quote Card Preview
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "“$excerpt”",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontStyle = FontStyle.Italic
                            )
                        )
                        Text(
                            text = "— ${article.title} (${article.sourceTitle})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Include Clean Source Link",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tracking parameters (utm, fbclid, ref) automatically stripped",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = includeCleanLink, onCheckedChange = { includeCleanLink = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            onSaveHighlight(article, excerpt)
                            quoteToShare = null
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Highlight", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            shareCleanText(context, article.title, formattedShare)
                            quoteToShare = null
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Quote", maxLines = 1)
                    }
                }
            }
        }
    }

    // Restrained Fullscreen Image Lightbox Dialog
    lightboxImageUrl?.let { url ->
        Dialog(
            onDismissRequest = { lightboxImageUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { lightboxImageUrl = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "Fullscreen photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
                IconButton(
                    onClick = { lightboxImageUrl = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close photo", tint = Color.White)
                }
            }
        }
    }

    // Instant Single-Word Dictionary Bottom Sheet
    dictionaryWord?.let { activeWord ->
        DictionaryLookupSheet(
            word = activeWord,
            isLoading = isLookingUpWord,
            result = dictionaryResult,
            onPronounce = { audioController.pronounceWord(it) },
            onLookupSynonym = { syn -> triggerWordLookup(syn) },
            onRetry = { dictionaryLookupNonce++ },
            onDismiss = { dictionaryWord = null }
        )
    }
}

/**
 * Drop-in Compose [Text] that detects taps on any individual word for instant Dictionary lookup,
 * while preserving empty-margin tap to toggle reader chrome and long-press to highlight/quote.
 */
@Composable
private fun WordTappableText(
    text: String,
    style: TextStyle,
    color: Color,
    onWordTap: (String) -> Unit,
    onEmptyTap: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var layoutResult by remember(text) { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        text = text,
        style = style,
        color = color,
        onTextLayout = { layoutResult = it },
        modifier = modifier.pointerInput(text, onLongPress != null) {
            detectTapGestures(
                onTap = { tapOffset ->
                    val layout = layoutResult
                    if (layout == null || text.isEmpty()) {
                        onEmptyTap()
                        return@detectTapGestures
                    }
                    val charOffset = layout.getOffsetForPosition(tapOffset)
                        .coerceIn(0, text.lastIndex)
                    val charBox = layout.getBoundingBox(charOffset)
                    val withinWordBounds = tapOffset.x >= charBox.left - 18f &&
                        tapOffset.x <= charBox.right + 18f &&
                        tapOffset.y >= charBox.top - 12f &&
                        tapOffset.y <= charBox.bottom + 12f
                    val tappedWord = if (withinWordBounds) {
                        WordLookupHelper.extractWordAtOffset(text, charOffset)
                    } else null

                    if (tappedWord != null) {
                        onWordTap(tappedWord)
                    } else {
                        onEmptyTap()
                    }
                },
                onLongPress = if (onLongPress != null) {
                    { onLongPress() }
                } else null
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DictionaryLookupSheet(
    word: String,
    isLoading: Boolean,
    result: DictionaryLookupResult?,
    onPronounce: (String) -> Unit,
    onLookupSynonym: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    var copiedFeedback by remember(word, result) { mutableStateOf(false) }

    val entry: DictionaryEntry? = (result as? DictionaryLookupResult.Found)?.entry
    val displayWord = (entry?.word ?: word).replaceFirstChar { it.titlecase(Locale.ENGLISH) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Row: Word Title + Phonetic + Pronounce + Copy + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayWord,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitleText = when {
                        !entry?.phonetic.isNullOrBlank() -> entry?.phonetic.orEmpty()
                        isLoading -> "Looking up meaning…"
                        entry != null -> entry.sourceLabel
                        else -> "Dictionary"
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Pronounce aloud with Folio's HD Neural Voice
                Surface(
                    onClick = { onPronounce(entry?.word ?: word) },
                    shape = CircleShape,
                    color = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Pronounce word",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                if (entry != null) {
                    Surface(
                        onClick = {
                            val summary = buildString {
                                append(displayWord)
                                if (!entry.phonetic.isNullOrBlank()) append(" (${entry.phonetic})")
                                entry.meanings.firstOrNull()?.let { m ->
                                    append(" — ${m.partOfSpeech}: ")
                                    append(m.definitions.firstOrNull()?.definition.orEmpty())
                                }
                            }
                            clipboard.setText(AnnotatedString(summary))
                            copiedFeedback = true
                        },
                        shape = CircleShape,
                        color = if (copiedFeedback) cs.primaryContainer else cs.surfaceContainerHighest,
                        contentColor = if (copiedFeedback) cs.onPrimaryContainer else cs.onSurface,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy definition",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (isLoading) {
                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Fetching brief definition for “$word”…",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            } else {
                when (result) {
                    is DictionaryLookupResult.Found -> {
                        val found = result.entry
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            found.meanings.forEach { meaning ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = cs.surfaceContainerLow,
                                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = cs.secondaryContainer,
                                            contentColor = cs.onSecondaryContainer
                                        ) {
                                            Text(
                                                text = meaning.partOfSpeech,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }

                                        meaning.definitions.forEachIndexed { idx, def ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(
                                                    text = "${idx + 1}.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.primary
                                                )
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Text(
                                                        text = def.definition,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = cs.onSurface
                                                    )
                                                    if (!def.example.isNullOrBlank()) {
                                                        Text(
                                                            text = "“${def.example}”",
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontStyle = FontStyle.Italic
                                                            ),
                                                            color = cs.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (found.synonyms.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "RELATED WORDS",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = cs.primary
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        found.synonyms.forEach { synonym ->
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = cs.surfaceContainerHigh,
                                                contentColor = cs.onSurface,
                                                modifier = Modifier.bouncyClickable(pressedScale = 0.94f) {
                                                    onLookupSynonym(synonym)
                                                }
                                            ) {
                                                Text(
                                                    text = synonym,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = buildString {
                                    append("Source: ${found.sourceLabel}")
                                    if (copiedFeedback) append(" · Copied to clipboard")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    is DictionaryLookupResult.NotFound -> {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cs.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No dictionary entry found",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "“$word” looks like a proper name, acronym, or specialized term not listed in the dictionary.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is DictionaryLookupResult.Error -> {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cs.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = result.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                                FilledTonalButton(
                                    onClick = onRetry,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Try Again")
                                }
                            }
                        }
                    }

                    null -> Unit
                }
            }
        }
    }
}

private fun openInCustomTab(context: android.content.Context, url: String) {
    if (!UrlSecurity.isSafeExternalWebUrl(url)) return
    runCatching {
        val customTabsIntent = CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
        customTabsIntent.launchUrl(context, Uri.parse(url))
    }.onFailure {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }
}

private fun shareCleanText(context: android.content.Context, subject: String, text: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share clean excerpt"))
    }
}
