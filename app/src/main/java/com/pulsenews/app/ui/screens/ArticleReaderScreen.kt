package com.pulsenews.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import com.pulsenews.app.ui.theme.softTintedShadow
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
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
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.data.remote.DictionaryEntry
import com.pulsenews.app.data.remote.DictionaryLookupResult
import com.pulsenews.app.data.remote.DictionaryService
import com.pulsenews.app.data.remote.UrlSecurity
import com.pulsenews.app.data.remote.WebLookupEntry
import com.pulsenews.app.data.remote.WebLookupResult
import com.pulsenews.app.data.remote.WordLookupHelper
import com.pulsenews.app.data.remote.WordSpan
import com.pulsenews.app.domain.engine.NewsIntelligenceEngine
import com.pulsenews.app.domain.model.AppFontFamily
import com.pulsenews.app.ui.components.HeaderPillIconButton
import com.pulsenews.app.ui.components.rememberScrollChromeController
import com.pulsenews.app.ui.theme.PlayfulPalette
import com.pulsenews.app.ui.theme.bouncyClickable
import com.pulsenews.app.ui.theme.resolveAppFontFamily
import com.pulsenews.app.ui.util.ArticleAudioController
import com.pulsenews.app.ui.util.AudioQueueItem
import com.pulsenews.app.ui.util.Formatters
import com.pulsenews.app.ui.util.rememberAdaptiveImageModel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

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
    onLookupWebTerm: suspend (term: String, articleContext: String) -> WebLookupResult,
    onFontScaleChange: (Float) -> Unit,
    onAppFontFamilyChange: (AppFontFamily) -> Unit,
    onNotifyUser: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val chromeController = rememberScrollChromeController()
    var showTypographySheet by remember { mutableStateOf(false) }
    var showReadingListSheet by remember { mutableStateOf(false) }
    var lightboxImageUrl by remember { mutableStateOf<String?>(null) }
    var loadGalleryUnderDataSaver by remember(article?.id) { mutableStateOf(false) }

    // Root coordinates so floating word popover anchors directly at the pressed word
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }

    // Press-and-Hold Floating Popover state (Dictionary + Exact/Context Web Lookup + Editable Phrase)
    var lookupWord by remember { mutableStateOf<String?>(null) }
    var lookupContext by remember { mutableStateOf("") }
    var lookupPrevWord by remember { mutableStateOf<String?>(null) }
    var lookupNextWord by remember { mutableStateOf<String?>(null) }
    var lookupTab by remember { mutableStateOf(WordLookupTab.DICTIONARY) }
    var userPickedTab by remember { mutableStateOf(false) }
    var activeWordHighlight by remember { mutableStateOf<ActiveWordHighlight?>(null) }
    var activeWordAnchor by remember { mutableStateOf<WordAnchorRect?>(null) }
    var lookupNonce by remember { mutableIntStateOf(0) }
    var isLookingUpDict by remember { mutableStateOf(false) }
    var isLookingUpWeb by remember { mutableStateOf(false) }
    var dictionaryResult by remember { mutableStateOf<DictionaryLookupResult?>(null) }
    var webLookupResult by remember { mutableStateOf<WebLookupResult?>(null) }

    fun dismissWordPopover() {
        lookupWord = null
        activeWordHighlight = null
        // Keep activeWordAnchor, dictionaryResult, and webLookupResult intact so the
        // exit animation scales smoothly back into the word with no empty-box flash.
    }

    fun triggerWordLookup(
        word: String,
        contextSnippet: String = "",
        preferWeb: Boolean = false,
        prevWord: String? = null,
        nextWord: String? = null,
        highlight: ActiveWordHighlight? = null,
        anchor: WordAnchorRect? = activeWordAnchor,
        keepCurrentTab: Boolean = false
    ) {
        val cleanQuery = word.trim().replace(Regex("\\s+"), " ")
        if (cleanQuery.length < 2) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        activeWordHighlight = highlight
        activeWordAnchor = anchor
        lookupContext = contextSnippet
        lookupPrevWord = prevWord
        lookupNextWord = nextWord
        if (!keepCurrentTab) {
            userPickedTab = false
            lookupTab = if (preferWeb || cleanQuery.contains(' ')) WordLookupTab.WEB else WordLookupTab.DICTIONARY
        }
        lookupWord = cleanQuery
        lookupNonce++
    }

    BackHandler(enabled = lookupWord != null) {
        dismissWordPopover()
    }

    // Run Dictionary & Web Lookup independently so whichever resolves first paints immediately!
    LaunchedEffect(lookupWord, lookupNonce) {
        val target = lookupWord
        if (target.isNullOrBlank()) {
            // Preserve last results while exit transition completes
            isLookingUpDict = false
            isLookingUpWeb = false
        } else {
            isLookingUpDict = true
            isLookingUpWeb = true
            dictionaryResult = null
            webLookupResult = null
            val ctx = lookupContext
            val dictJob = launch {
                dictionaryResult = onLookupWord(target)
                isLookingUpDict = false
            }
            val webJob = launch {
                webLookupResult = onLookupWebTerm(target, ctx)
                isLookingUpWeb = false
            }
            dictJob.join()
            webJob.join()

            // Smart seamless fallback if user hasn't manually switched tabs
            if (!userPickedTab &&
                lookupTab == WordLookupTab.DICTIONARY &&
                dictionaryResult !is DictionaryLookupResult.Found &&
                webLookupResult is WebLookupResult.Found
            ) {
                lookupTab = WordLookupTab.WEB
            }
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()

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
            .onGloballyPositioned { coords ->
                rootCoords = coords
                rootSize = coords.size
            }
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
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .fillMaxHeight()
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

                // Editorial Headline (press & hold any word for anchored Dictionary / Web Lookup)
                WordLookupText(
                    text = article.title,
                    blockKey = "headline",
                    rootCoords = rootCoords,
                    activeHighlight = activeWordHighlight,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    onWordLongPress = { span, anchor ->
                        triggerWordLookup(
                            word = span.word,
                            contextSnippet = "${article.title} ${article.summary}",
                            preferWeb = span.preferWebLookup,
                            prevWord = span.prevWord,
                            nextWord = span.nextWord,
                            highlight = ActiveWordHighlight("headline", span.start, span.end),
                            anchor = anchor
                        )
                    },
                    onTap = { chromeController.toggle() }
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
                        if (videoUrl.contains("youtube", true) || videoUrl.contains("youtu.be", true) || videoUrl.contains("vimeo", true)) {
                            "External Video"
                        } else {
                            "Embedded Video"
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
                                            WordLookupText(
                                                text = bullet,
                                                blockKey = "tldr_$bullet",
                                                rootCoords = rootCoords,
                                                activeHighlight = activeWordHighlight,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    lineHeight = 19.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                onWordLongPress = { span, anchor ->
                                                    triggerWordLookup(
                                                        word = span.word,
                                                        contextSnippet = "${article.title} $bullet",
                                                        preferWeb = span.preferWebLookup,
                                                        prevWord = span.prevWord,
                                                        nextWord = span.nextWord,
                                                        highlight = ActiveWordHighlight("tldr_$bullet", span.start, span.end),
                                                        anchor = anchor
                                                    )
                                                },
                                                onTap = { chromeController.toggle() }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // Subtle hint for press-and-hold anchored Dictionary & Web Lookup
                Text(
                    text = "Tip: Press and hold any word for instant Dictionary & Web Lookup",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )

                // Structured Full-Article Text Blocks with anchored press-and-hold Dictionary & Web Lookup
                textBlocks.forEachIndexed { idx, block ->
                    val blockKey = "block_$idx"
                    val isBeingSpoken = audioController.isActive &&
                        audioController.currentTitle == article.title &&
                        audioController.currentSegmentIndex == idx + 1

                    val spokenBg = if (isBeingSpoken) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                    } else Color.Transparent

                    when {
                        block.startsWith("## ") -> {
                            val headingText = block.removePrefix("## ").trim()
                            WordLookupText(
                                text = headingText,
                                blockKey = blockKey,
                                rootCoords = rootCoords,
                                activeHighlight = activeWordHighlight,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                onWordLongPress = { span, anchor ->
                                    triggerWordLookup(
                                        word = span.word,
                                        contextSnippet = "${article.title} $headingText",
                                        preferWeb = span.preferWebLookup,
                                        prevWord = span.prevWord,
                                        nextWord = span.nextWord,
                                        highlight = ActiveWordHighlight(blockKey, span.start, span.end),
                                        anchor = anchor
                                    )
                                },
                                onTap = { chromeController.toggle() },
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
                                    WordLookupText(
                                        text = cleanQuote,
                                        blockKey = blockKey,
                                        rootCoords = rootCoords,
                                        activeHighlight = activeWordHighlight,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontStyle = FontStyle.Italic,
                                            fontSize = bodyFontSize,
                                            lineHeight = bodyLineHeight
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        onWordLongPress = { span, anchor ->
                                            triggerWordLookup(
                                                word = span.word,
                                                contextSnippet = "${article.title} $cleanQuote",
                                                preferWeb = span.preferWebLookup,
                                                prevWord = span.prevWord,
                                                nextWord = span.nextWord,
                                                highlight = ActiveWordHighlight(blockKey, span.start, span.end),
                                                anchor = anchor
                                            )
                                        },
                                        onTap = { chromeController.toggle() },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        else -> {
                            WordLookupText(
                                text = block,
                                blockKey = blockKey,
                                rootCoords = rootCoords,
                                activeHighlight = activeWordHighlight,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = bodyFontSize,
                                    lineHeight = bodyLineHeight
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                onWordLongPress = { span, anchor ->
                                    triggerWordLookup(
                                        word = span.word,
                                        contextSnippet = "${article.title} $block",
                                        preferWeb = span.preferWebLookup,
                                        prevWord = span.prevWord,
                                        nextWord = span.nextWord,
                                        highlight = ActiveWordHighlight(blockKey, span.start, span.end),
                                        anchor = anchor
                                    )
                                },
                                onTap = { chromeController.toggle() },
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
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Peak-End Rule Closure Card: celebrates story completion with thumb-zone next actions
                com.pulsenews.app.ui.components.ArticleFinishedClosureCard(
                    sourceTitle = article.sourceTitle,
                    readTimeMinutes = article.readTimeMinutes,
                    isBookmarked = article.isBookmarked,
                    onToggleBookmark = { onToggleBookmark(article.id) },
                    onShare = {
                        val cleanUrl = NewsIntelligenceEngine.cleanShareUrl(article.link)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, article.title)
                            putExtra(Intent.EXTRA_TEXT, "${article.title}\n\n$cleanUrl")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share article"))
                    },
                    onBackToFeed = onBack
                )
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
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                val topBarShape = RoundedCornerShape(28.dp)
                val barCs = MaterialTheme.colorScheme
                Surface(
                    shape = topBarShape,
                    color = barCs.surfaceContainerHigh.copy(alpha = 0.96f),
                    contentColor = barCs.onSurface,
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, barCs.primary.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .softTintedShadow(
                            elevation = 10.dp,
                            shape = topBarShape,
                            tint = barCs.primary
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                color = barCs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (article.fullContentFetched && !article.fullContentText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = barCs.tertiaryContainer,
                                contentColor = barCs.onTertiaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text("Offline", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom area: Auto-Hiding Material 3 Expressive Reader Pill
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = chromeController.isVisible,
                    enter = slideInVertically(animationSpec = spatialSpring) { it + 80 } + fadeIn(effectsSpring),
                    exit = slideOutVertically(animationSpec = spatialSpring) { it + 80 } + fadeOut(effectsSpring)
                ) {
                    val pillBarShape = RoundedCornerShape(50)
                    val barCs = MaterialTheme.colorScheme
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = pillBarShape,
                            tonalElevation = 3.dp,
                            color = barCs.primaryContainer,
                            contentColor = barCs.onPrimaryContainer,
                            border = BorderStroke(1.dp, barCs.primary.copy(alpha = 0.16f)),
                            modifier = Modifier.softTintedShadow(
                                elevation = 12.dp,
                                shape = pillBarShape,
                                tint = barCs.primary
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                // Native Offline Audio Narration trigger
                                val isPlayingThisArticle = audioController.isActive &&
                                    (audioController.currentArticleId == article.id || audioController.currentTitle == article.title)
                                IconButton(
                                    onClick = {
                                        if (isPlayingThisArticle) {
                                            audioController.togglePlayPause()
                                        } else {
                                            audioController.startNarration(
                                                title = article.title,
                                                paragraphs = narrationParagraphs,
                                                articleId = article.id,
                                                subtitle = article.sourceTitle
                                            )
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (isPlayingThisArticle) "Play or pause narration" else "Listen to article (offline audio)"
                                    )
                                }

                                // 1-tap Add to Listen Queue when another story is currently playing
                                if (audioController.isActive && !isPlayingThisArticle) {
                                    val alreadyQueued = audioController.isArticleQueued(article.id)
                                    IconButton(
                                        onClick = {
                                            val added = audioController.enqueue(
                                                AudioQueueItem(
                                                    id = "art_${article.id}",
                                                    articleId = article.id,
                                                    title = article.title,
                                                    subtitle = article.sourceTitle,
                                                    paragraphs = narrationParagraphs
                                                )
                                            )
                                            onNotifyUser(if (added) "Added to Listen Queue" else "Already in Listen Queue")
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                            contentDescription = if (alreadyQueued) "Queued" else "Add to Listen Queue"
                                        )
                                    }
                                }

                                IconButton(onClick = { showTypographySheet = true }) {
                                    Icon(Icons.Rounded.FormatSize, contentDescription = "Typography")
                                }

                                // Share Whole Article (with clean tracking-stripped URL)
                                IconButton(
                                    onClick = {
                                        val cleanUrl = NewsIntelligenceEngine.cleanShareUrl(article.link)
                                        val shareBody = if (cleanUrl.isNotBlank()) {
                                            "${article.title}\n\n$cleanUrl"
                                        } else {
                                            article.title
                                        }
                                        shareCleanText(context, article.title, shareBody)
                                    }
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share article")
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

        // Floating Anchored Word Lookup Popover (pops right out of the pressed word, no bottom sheet)
        AnchoredWordLookupPopover(
            word = lookupWord,
            prevWord = lookupPrevWord,
            nextWord = lookupNextWord,
            anchor = activeWordAnchor,
            rootSize = rootSize,
            statusBarTop = statusBarTop,
            navBarBottom = maxOf(navBarBottom, imeBottom),
            activeTab = lookupTab,
            isLoadingDict = isLookingUpDict,
            isLoadingWeb = isLookingUpWeb,
            dictResult = dictionaryResult,
            webResult = webLookupResult,
            onSelectTab = {
                userPickedTab = true
                lookupTab = it
            },
            onSubmitCustomQuery = { customQuery, preferWeb ->
                triggerWordLookup(
                    word = customQuery,
                    contextSnippet = "", // Exact manual/expanded query: never let article context override it
                    preferWeb = preferWeb,
                    prevWord = lookupPrevWord,
                    nextWord = lookupNextWord,
                    highlight = activeWordHighlight,
                    anchor = activeWordAnchor,
                    keepCurrentTab = !preferWeb && !customQuery.contains(' ')
                )
            },
            onPronounce = { audioController.pronounceWord(it) },
            onLookupSynonym = { syn ->
                triggerWordLookup(
                    word = syn,
                    contextSnippet = "",
                    preferWeb = false,
                    highlight = activeWordHighlight,
                    anchor = activeWordAnchor
                )
            },
            onSearchWeb = { query ->
                openInCustomTab(context, DictionaryService.buildWebSearchUrl(query))
            },
            onOpenSourceUrl = { url -> openInCustomTab(context, url) },
            onRetry = { lookupNonce++ },
            onDismiss = ::dismissWordPopover
        )
    }

    // Typography Bottom Sheet
    if (showTypographySheet) {
        ModalBottomSheet(
            onDismissRequest = { showTypographySheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            val groupedFonts = remember { AppFontFamily.entries.groupBy { it.styleGroup } }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    groupedFonts.forEach { (groupTitle, fonts) ->
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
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
                                    repeat(2 - rowFonts.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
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

}

private enum class WordLookupTab { DICTIONARY, WEB }

private data class WordAnchorRect(
    val centerX: Float,
    val topY: Float,
    val bottomY: Float
)

private data class ActiveWordHighlight(
    val blockKey: String,
    val start: Int,
    val end: Int
)

/**
 * Cohesive article text component:
 * - Single tap: never interrupts reading with a dictionary popup (only toggles reader chrome).
 * - Press & hold on any word: highlights that exact word in place and computes its screen-relative
 *   anchor bounds so the floating lookup popover pops right out of the word.
 */
@Composable
private fun WordLookupText(
    text: String,
    blockKey: String,
    activeHighlight: ActiveWordHighlight?,
    rootCoords: LayoutCoordinates?,
    style: TextStyle,
    color: Color,
    onWordLongPress: (WordSpan, WordAnchorRect?) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var layoutResult by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    var textCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestRootCoords = androidx.compose.runtime.rememberUpdatedState(rootCoords)
    val latestOnLongPress = androidx.compose.runtime.rememberUpdatedState(onWordLongPress)
    val latestOnTap = androidx.compose.runtime.rememberUpdatedState(onTap)

    val highlightForBlock = activeHighlight?.takeIf {
        it.blockKey == blockKey && it.start >= 0 && it.end <= text.length && it.start < it.end
    }

    val annotated = remember(text, highlightForBlock, cs.primaryContainer, cs.onPrimaryContainer) {
        buildAnnotatedString {
            append(text)
            if (highlightForBlock != null) {
                addStyle(
                    style = SpanStyle(
                        background = cs.primaryContainer,
                        color = cs.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    ),
                    start = highlightForBlock.start,
                    end = highlightForBlock.end
                )
            }
        }
    }

    Text(
        text = annotated,
        style = style,
        color = color,
        onTextLayout = { layoutResult = it },
        modifier = modifier
            .onGloballyPositioned { textCoords = it }
            .pointerInput(text) {
                detectTapGestures(
                    onTap = { latestOnTap.value() },
                    onLongPress = { pressOffset ->
                        val layout = layoutResult ?: return@detectTapGestures
                        if (text.isEmpty()) return@detectTapGestures
                        val charOffset = layout.getOffsetForPosition(pressOffset)
                            .coerceIn(0, text.lastIndex)
                        val charBox = layout.getBoundingBox(charOffset)
                        val withinWordBounds = pressOffset.x >= charBox.left - 24f &&
                            pressOffset.x <= charBox.right + 24f &&
                            pressOffset.y >= charBox.top - 16f &&
                            pressOffset.y <= charBox.bottom + 16f
                        val span = if (withinWordBounds) {
                            WordLookupHelper.extractWordSpanAtOffset(text, charOffset)
                        } else null
                        if (span != null) {
                            val startBox = layout.getBoundingBox(span.start.coerceIn(0, text.lastIndex))
                            val endBox = layout.getBoundingBox((span.end - 1).coerceIn(0, text.lastIndex))
                            val sameLine = kotlin.math.abs(startBox.top - endBox.top) < 6f
                            val wordLeft = if (sameLine) minOf(startBox.left, endBox.left) else charBox.left
                            val wordRight = if (sameLine) maxOf(startBox.right, endBox.right) else charBox.right
                            val wordTop = if (sameLine) minOf(startBox.top, endBox.top) else charBox.top
                            val wordBottom = if (sameLine) maxOf(startBox.bottom, endBox.bottom) else charBox.bottom

                            val rCoords = latestRootCoords.value
                            val tCoords = textCoords
                            val anchor = if (rCoords != null && tCoords != null && rCoords.isAttached && tCoords.isAttached) {
                                val topLeft = rCoords.localPositionOf(tCoords, Offset(wordLeft, wordTop))
                                val bottomRight = rCoords.localPositionOf(tCoords, Offset(wordRight, wordBottom))
                                WordAnchorRect(
                                    centerX = (topLeft.x + bottomRight.x) * 0.5f,
                                    topY = topLeft.y,
                                    bottomY = bottomRight.y
                                )
                            } else null
                            latestOnLongPress.value(span, anchor)
                        }
                    }
                )
            }
    )
}

/**
 * Single-pass custom layout that anchors the popover right above or below the pressed word
 * synchronously in the same measure/layout frame — eliminating any 1-frame jump or teleportation
 * when content height animates.
 */
@Composable
private fun AnchoredPopoverPositionLayout(
    anchor: WordAnchorRect?,
    placeBelow: Boolean,
    horizontalMarginPx: Int,
    gapPx: Int,
    topSafePx: Int,
    bottomSafePx: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val maxChildWidth = (constraints.maxWidth - horizontalMarginPx * 2).coerceAtLeast(1)
        val maxChildHeight = (bottomSafePx - topSafePx).coerceAtLeast(1)
        val childConstraints = Constraints(
            minWidth = 0,
            maxWidth = maxChildWidth,
            minHeight = 0,
            maxHeight = maxChildHeight
        )
        val placeable = measurables.firstOrNull()?.measure(childConstraints)
        layout(constraints.maxWidth, constraints.maxHeight) {
            if (placeable != null) {
                val targetCenterX = anchor?.centerX ?: (constraints.maxWidth * 0.5f)
                val maxLeft = (constraints.maxWidth - placeable.width - horizontalMarginPx)
                    .coerceAtLeast(horizontalMarginPx)
                val x = (targetCenterX - placeable.width * 0.5f)
                    .roundToInt()
                    .coerceIn(horizontalMarginPx, maxLeft)

                val maxTop = (bottomSafePx - placeable.height).coerceAtLeast(topSafePx)
                val rawY = when {
                    anchor == null -> ((constraints.maxHeight - placeable.height) * 0.42f).roundToInt()
                    placeBelow -> (anchor.bottomY + gapPx).roundToInt()
                    else -> (anchor.topY - gapPx - placeable.height).roundToInt()
                }
                val y = rawY.coerceIn(topSafePx, maxTop)
                placeable.placeRelative(x, y)
            }
        }
    }
}

/**
 * Silky 2-segment sliding pill switcher for Dictionary | Web Lookup.
 */
@Composable
private fun PopoverModeSwitcher(
    activeTab: WordLookupTab,
    onSelectTab: (WordLookupTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val thumbFraction by animateFloatAsState(
        targetValue = if (activeTab == WordLookupTab.DICTIONARY) 0f else 1f,
        animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = 520f
        ),
        label = "popoverTabThumb"
    )
    val dictTint by animateColorAsState(
        targetValue = if (activeTab == WordLookupTab.DICTIONARY) cs.onPrimaryContainer else cs.onSurfaceVariant,
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "dictTabTint"
    )
    val webTint by animateColorAsState(
        targetValue = if (activeTab == WordLookupTab.WEB) cs.onPrimaryContainer else cs.onSurfaceVariant,
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "webTabTint"
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = cs.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth()
    ) {
        Layout(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            content = {
                // 0: Sliding active pill thumb
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(cs.primaryContainer)
                )
                // 1: Dictionary slot
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(WordLookupTab.DICTIONARY) }
                        )
                        .padding(vertical = 7.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = dictTint,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Dictionary",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (activeTab == WordLookupTab.DICTIONARY) FontWeight.Bold else FontWeight.Medium,
                        color = dictTint,
                        maxLines = 1
                    )
                }
                // 2: Web Lookup slot
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(WordLookupTab.WEB) }
                        )
                        .padding(vertical = 7.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = webTint,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Web Lookup",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (activeTab == WordLookupTab.WEB) FontWeight.Bold else FontWeight.Medium,
                        color = webTint,
                        maxLines = 1
                    )
                }
            }
        ) { measurables, constraints ->
            val halfWidth = (constraints.maxWidth / 2).coerceAtLeast(1)
            val tabConstraints = Constraints.fixedWidth(halfWidth)
            val dictPlaceable = measurables[1].measure(tabConstraints)
            val webPlaceable = measurables[2].measure(tabConstraints)
            val height = maxOf(dictPlaceable.height, webPlaceable.height)
            val thumbPlaceable = measurables[0].measure(Constraints.fixed(halfWidth, height))
            val thumbX = (thumbFraction * (constraints.maxWidth - halfWidth)).roundToInt()

            layout(constraints.maxWidth, height) {
                thumbPlaceable.placeRelative(thumbX, 0)
                dictPlaceable.placeRelative(0, (height - dictPlaceable.height) / 2)
                webPlaceable.placeRelative(constraints.maxWidth - halfWidth, (height - webPlaceable.height) / 2)
            }
        }
    }
}

/**
 * Calm, natural-height loading skeleton so transitioning to real results barely shifts card height.
 */
@Composable
private fun PopoverLoadingSkeleton(caption: String) {
    val cs = MaterialTheme.colorScheme
    val pulseTransition = rememberInfiniteTransition(label = "popoverSkeleton")
    val barAlpha by pulseTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonPulse"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.32f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(cs.surfaceContainerHighest.copy(alpha = barAlpha))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(50))
                    .background(cs.surfaceContainerHighest.copy(alpha = barAlpha))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.74f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(50))
                    .background(cs.surfaceContainerHighest.copy(alpha = barAlpha))
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

/**
 * Compact Material 3 Expressive floating popover anchored directly at the pressed word
 * (inspired by Android launcher icon popups — no full-screen bottom sheet).
 * Uses a single-pass custom Layout + GPU graphicsLayer transition for zero-jank 120Hz motion.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnchoredWordLookupPopover(
    word: String?,
    prevWord: String?,
    nextWord: String?,
    anchor: WordAnchorRect?,
    rootSize: IntSize,
    statusBarTop: Dp,
    navBarBottom: Dp,
    activeTab: WordLookupTab,
    isLoadingDict: Boolean,
    isLoadingWeb: Boolean,
    dictResult: DictionaryLookupResult?,
    webResult: WebLookupResult?,
    onSelectTab: (WordLookupTab) -> Unit,
    onSubmitCustomQuery: (String, Boolean) -> Unit,
    onPronounce: (String) -> Unit,
    onLookupSynonym: (String) -> Unit,
    onSearchWeb: (String) -> Unit,
    onOpenSourceUrl: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var lastWord by remember { mutableStateOf("") }
    var lastAnchor by remember { mutableStateOf<WordAnchorRect?>(null) }
    if (!word.isNullOrBlank()) lastWord = word
    if (anchor != null) lastAnchor = anchor

    val isVisible = !word.isNullOrBlank() && rootSize.width > 0 && rootSize.height > 0
    val transition = updateTransition(targetState = isVisible, label = "wordPopoverTransition")

    // Fully unmounted when hidden and exit animation has completed
    if (!transition.currentState && !transition.targetState) return

    val displayKeyWord = word ?: lastWord
    val effectiveAnchor = anchor ?: lastAnchor

    // Purely local draft text state so typing/adding words is 100% glitch-free with zero cursor jumps
    var draftQuery by remember(displayKeyWord) { mutableStateOf(displayKeyWord) }

    fun submitQuery(raw: String, forceWeb: Boolean = false) {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        if (cleaned.length < 2) return
        keyboardController?.hide()
        onSubmitCustomQuery(cleaned, forceWeb || cleaned.contains(' '))
    }

    val horizontalMarginPx = with(density) { 14.dp.toPx() }.roundToInt()
    val gapPx = with(density) { 10.dp.toPx() }.roundToInt()
    val topSafePx = with(density) { (statusBarTop + 12.dp).toPx() }.roundToInt()
    val bottomSafePx = (rootSize.height - with(density) { (navBarBottom + 16.dp).toPx() }.roundToInt())
        .coerceAtLeast(topSafePx + 140)

    val maxWidthDp = with(density) {
        ((rootSize.width - horizontalMarginPx * 2).coerceAtLeast(240)).toDp()
    }.coerceAtMost(336.dp)
    val cardWidthPx = with(density) { maxWidthDp.toPx() }
    val preferredHeightPx = with(density) { 330.dp.toPx() }

    // Lock above/below placement ONCE per anchor so the card NEVER flips sides while loading or switching tabs
    val placeBelow = remember(effectiveAnchor, rootSize.height, topSafePx, bottomSafePx) {
        if (effectiveAnchor == null) {
            true
        } else {
            val spaceBelow = bottomSafePx - (effectiveAnchor.bottomY + gapPx)
            val spaceAbove = (effectiveAnchor.topY - gapPx) - topSafePx
            spaceBelow >= preferredHeightPx || spaceBelow >= spaceAbove
        }
    }

    val targetCenterX = effectiveAnchor?.centerX ?: (rootSize.width * 0.5f)
    val maxLeftX = (rootSize.width - cardWidthPx - horizontalMarginPx).coerceAtLeast(horizontalMarginPx.toFloat())
    val approxPopupX = (targetCenterX - cardWidthPx * 0.5f).coerceIn(horizontalMarginPx.toFloat(), maxLeftX)
    val pivotX = ((targetCenterX - approxPopupX) / cardWidthPx.coerceAtLeast(1f)).coerceIn(0.14f, 0.86f)
    val pivotY = if (effectiveAnchor == null) 0.5f else if (placeBelow) 0f else 1f
    val transformOrigin = TransformOrigin(pivotX, pivotY)

    // Cohesive GPU-accelerated enter/exit motion (silky, zero overshoot jitter)
    val scrimAlpha by transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 190, easing = FastOutSlowInEasing)
            else tween(durationMillis = 135, easing = FastOutLinearInEasing)
        },
        label = "popoverScrimAlpha"
    ) { visible -> if (visible) 0.13f else 0f }

    val cardAlpha by transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 165, easing = LinearOutSlowInEasing)
            else tween(durationMillis = 125, easing = FastOutLinearInEasing)
        },
        label = "popoverCardAlpha"
    ) { visible -> if (visible) 1f else 0f }

    val cardScale by transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                spring(dampingRatio = 0.86f, stiffness = 460f)
            } else {
                tween(durationMillis = 140, easing = FastOutLinearInEasing)
            }
        },
        label = "popoverCardScale"
    ) { visible -> if (visible) 1f else 0.90f }

    val glideDistancePx = with(density) { 10.dp.toPx() }
    val cardTranslationY by transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                spring(dampingRatio = 0.86f, stiffness = 460f)
            } else {
                tween(durationMillis = 140, easing = FastOutLinearInEasing)
            }
        },
        label = "popoverCardTranslationY"
    ) { visible ->
        when {
            visible -> 0f
            effectiveAnchor == null -> 0f
            placeBelow -> -glideDistancePx
            else -> glideDistancePx
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Soft tap-outside scrim that keeps the highlighted word clearly visible in context
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = isVisible,
                    onClick = {
                        keyboardController?.hide()
                        onDismiss()
                    }
                )
        )

        // Single-pass anchored placement — bottom stays pinned above word or top stays pinned below word
        AnchoredPopoverPositionLayout(
            anchor = effectiveAnchor,
            placeBelow = placeBelow,
            horizontalMarginPx = horizontalMarginPx,
            gapPx = gapPx,
            topSafePx = topSafePx,
            bottomSafePx = bottomSafePx,
            modifier = Modifier.fillMaxSize()
        ) {
            val dictEntry: DictionaryEntry? = (dictResult as? DictionaryLookupResult.Found)?.entry
            val webEntry: WebLookupEntry? = (webResult as? WebLookupResult.Found)?.entry

            val headerTitle = when {
                activeTab == WordLookupTab.WEB && webEntry != null -> webEntry.title
                activeTab == WordLookupTab.DICTIONARY && dictEntry != null ->
                    dictEntry.word.replaceFirstChar { it.titlecase(Locale.ENGLISH) }
                else -> displayKeyWord
            }
            val headerSubtitle = when (activeTab) {
                WordLookupTab.DICTIONARY -> when {
                    !dictEntry?.phonetic.isNullOrBlank() -> dictEntry?.phonetic.orEmpty()
                    isLoadingDict -> "Checking dictionary…"
                    dictEntry != null -> dictEntry.sourceLabel
                    else -> "English Dictionary"
                }
                WordLookupTab.WEB -> when {
                    !webEntry?.subtitle.isNullOrBlank() -> webEntry?.subtitle.orEmpty()
                    isLoadingWeb -> "Searching web…"
                    webEntry != null -> webEntry.sourceLabel
                    else -> "Web Lookup"
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainerHigh,
                contentColor = cs.onSurface,
                tonalElevation = 6.dp,
                shadowElevation = 14.dp,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier
                    .width(maxWidthDp)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = cardAlpha
                        translationY = cardTranslationY
                        this.transformOrigin = transformOrigin
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {} // Consume taps inside popover
                    )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    // Header: Smoothly crossfading Term Title + Subtitle + Pronounce + Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedContent(
                            targetState = headerTitle to headerSubtitle,
                            transitionSpec = {
                                fadeIn(tween(170, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(95, easing = FastOutLinearInEasing)) using
                                    SizeTransform(clip = false) { _, _ ->
                                        spring(dampingRatio = 0.88f, stiffness = 440f)
                                    }
                            },
                            label = "popoverHeaderText",
                            modifier = Modifier.weight(1f)
                        ) { (titleText, subText) ->
                            Column {
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cs.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            onClick = { onPronounce(dictEntry?.word ?: displayKeyWord) },
                            shape = CircleShape,
                            color = cs.secondaryContainer,
                            contentColor = cs.onSecondaryContainer,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Pronounce word",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                keyboardController?.hide()
                                onDismiss()
                            },
                            shape = CircleShape,
                            color = cs.surfaceContainerHighest,
                            contentColor = cs.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close lookup",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Inline Editable Query Bar: add or refine words & look up immediately
                    val isQueryEdited = draftQuery.trim().isNotBlank() &&
                        !draftQuery.trim().equals(displayKeyWord.trim(), ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (isQueryEdited) cs.primary.copy(alpha = 0.65f)
                            else cs.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 11.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            BasicTextField(
                                value = draftQuery,
                                onValueChange = { draftQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = cs.onSurface,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(cs.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { submitQuery(draftQuery) }
                                ),
                                decorationBox = { innerTextField ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (draftQuery.isEmpty()) {
                                            Text(
                                                text = "Add words to look up…",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant.copy(alpha = 0.65f)
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { submitQuery(draftQuery) },
                                shape = CircleShape,
                                color = if (isQueryEdited) cs.primary else cs.surfaceContainerHighest,
                                contentColor = if (isQueryEdited) cs.onPrimary else cs.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Look up query",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 1-Tap Adjacent Context Word Chips: expand single word into a phrase (e.g. + rate / + Exchange)
                    val queryLower = draftQuery.lowercase(Locale.ENGLISH)
                    val addablePrev = prevWord?.takeIf {
                        it.isNotBlank() && !queryLower.contains(it.lowercase(Locale.ENGLISH))
                    }
                    val addableNext = nextWord?.takeIf {
                        it.isNotBlank() && !queryLower.contains(it.lowercase(Locale.ENGLISH))
                    }
                    if (addablePrev != null || addableNext != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (addablePrev != null) {
                                Surface(
                                    onClick = {
                                        val expanded = "$addablePrev ${draftQuery.trim()}".trim()
                                        draftQuery = expanded
                                        submitQuery(expanded, forceWeb = true)
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = cs.surfaceContainerHighest,
                                    contentColor = cs.onSurface
                                ) {
                                    Text(
                                        text = "+ $addablePrev",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (addableNext != null) {
                                Surface(
                                    onClick = {
                                        val expanded = "${draftQuery.trim()} $addableNext".trim()
                                        draftQuery = expanded
                                        submitQuery(expanded, forceWeb = true)
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = cs.surfaceContainerHighest,
                                    contentColor = cs.onSurface
                                ) {
                                    Text(
                                        text = "+ $addableNext",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Cohesive Sliding 2-Pill Mode Switcher: Dictionary | Web Lookup
                    PopoverModeSwitcher(
                        activeTab = activeTab,
                        onSelectTab = onSelectTab
                    )

                    // Smoothly crossfading & spring-resizing scrollable body
                    val bodyStateKey = when (activeTab) {
                        WordLookupTab.DICTIONARY -> when {
                            isLoadingDict -> "dict:loading"
                            dictResult is DictionaryLookupResult.Found -> "dict:found:${dictResult.entry.word}"
                            dictResult is DictionaryLookupResult.NotFound -> "dict:notfound:$displayKeyWord"
                            dictResult is DictionaryLookupResult.Error -> "dict:error"
                            else -> "dict:idle"
                        }
                        WordLookupTab.WEB -> when {
                            isLoadingWeb -> "web:loading"
                            webResult is WebLookupResult.Found -> "web:found:${webResult.entry.title}"
                            webResult is WebLookupResult.NotFound -> "web:notfound:$displayKeyWord"
                            webResult is WebLookupResult.Error -> "web:error"
                            else -> "web:idle"
                        }
                    }

                    AnimatedContent(
                        targetState = bodyStateKey,
                        transitionSpec = {
                            fadeIn(tween(185, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(105, easing = FastOutLinearInEasing)) using
                                SizeTransform(clip = true) { _, _ ->
                                    spring(dampingRatio = 0.88f, stiffness = 420f)
                                }
                        },
                        label = "popoverBodyContent"
                    ) { _ ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (activeTab) {
                                WordLookupTab.DICTIONARY -> {
                                    if (isLoadingDict) {
                                        PopoverLoadingSkeleton("Finding meaning of “$displayKeyWord”…")
                                    } else {
                                        when (dictResult) {
                                            is DictionaryLookupResult.Found -> {
                                                val found = dictResult.entry
                                                found.meanings.forEach { meaning ->
                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = cs.surfaceContainerLow,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(10.dp),
                                                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                                )
                                                            }

                                                            meaning.definitions.forEachIndexed { idx, def ->
                                                                Row(
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                                                                text = "e.g. “${def.example}”",
                                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                                    fontStyle = FontStyle.Italic
                                                                                ),
                                                                                color = cs.onSurfaceVariant.copy(alpha = 0.82f)
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }

                                                if (found.synonyms.isNotEmpty()) {
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        found.synonyms.take(6).forEach { synonym ->
                                                            Surface(
                                                                shape = RoundedCornerShape(50),
                                                                color = cs.surfaceContainerHighest,
                                                                contentColor = cs.onSurface,
                                                                modifier = Modifier.bouncyClickable(pressedScale = 0.94f) {
                                                                    onLookupSynonym(synonym)
                                                                }
                                                            ) {
                                                                Text(
                                                                    text = synonym,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            is DictionaryLookupResult.NotFound -> {
                                                Text(
                                                    text = "No standard dictionary entry for “$displayKeyWord”. Switch to Web Lookup for acronyms, exchanges, and proper names.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cs.onSurfaceVariant
                                                )
                                                Surface(
                                                    onClick = { onSelectTab(WordLookupTab.WEB) },
                                                    shape = RoundedCornerShape(50),
                                                    color = cs.primaryContainer,
                                                    contentColor = cs.onPrimaryContainer
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Text(
                                                            text = "View Web Lookup",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            is DictionaryLookupResult.Error -> {
                                                Text(
                                                    text = dictResult.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cs.onSurfaceVariant
                                                )
                                                Surface(
                                                    onClick = onRetry,
                                                    shape = RoundedCornerShape(50),
                                                    color = cs.secondaryContainer,
                                                    contentColor = cs.onSecondaryContainer
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Text("Retry", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                            }

                                            null -> Unit
                                        }
                                    }
                                }

                                WordLookupTab.WEB -> {
                                    if (isLoadingWeb) {
                                        PopoverLoadingSkeleton("Searching web for “$displayKeyWord”…")
                                    } else {
                                        when (webResult) {
                                            is WebLookupResult.Found -> {
                                                val entry = webResult.entry
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = cs.surfaceContainerLow,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = entry.summary,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = cs.onSurface
                                                        )
                                                        Text(
                                                            text = "Source: ${entry.sourceLabel}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = cs.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }

                                            is WebLookupResult.NotFound -> {
                                                Text(
                                                    text = "No quick encyclopedia summary found for “$displayKeyWord”. Use Search Web below for live results.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cs.onSurfaceVariant
                                                )
                                            }

                                            is WebLookupResult.Error -> {
                                                Text(
                                                    text = webResult.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cs.onSurfaceVariant
                                                )
                                                Surface(
                                                    onClick = onRetry,
                                                    shape = RoundedCornerShape(50),
                                                    color = cs.secondaryContainer,
                                                    contentColor = cs.onSecondaryContainer
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Text("Retry", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                            }

                                            null -> Unit
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Cohesive Footer Actions: Search Web + Optional Read More
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { onSearchWeb(draftQuery.trim().ifBlank { displayKeyWord }) },
                            shape = RoundedCornerShape(50),
                            color = cs.secondaryContainer,
                            contentColor = cs.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Search Web",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        val sourceUrl = if (activeTab == WordLookupTab.WEB) webEntry?.sourceUrl else null
                        AnimatedVisibility(
                            visible = !sourceUrl.isNullOrBlank(),
                            enter = fadeIn(tween(170)) + scaleIn(initialScale = 0.92f, animationSpec = tween(170)),
                            exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.92f, animationSpec = tween(100))
                        ) {
                            Surface(
                                onClick = { sourceUrl?.let(onOpenSourceUrl) },
                                shape = RoundedCornerShape(50),
                                color = cs.surfaceContainerHighest,
                                contentColor = cs.onSurface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Read More",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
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
