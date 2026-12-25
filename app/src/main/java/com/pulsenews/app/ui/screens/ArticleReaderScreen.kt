package com.pulsenews.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.ui.components.HeaderPillIconButton
import com.pulsenews.app.ui.components.rememberScrollChromeController
import com.pulsenews.app.ui.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun ArticleReaderScreen(
    article: ArticleEntity?,
    isExtractingFullArticle: Boolean,
    noImageMode: Boolean,
    fontScale: Float,
    useSerif: Boolean,
    onRequestExtractFull: (articleId: Long, force: Boolean) -> Unit,
    onBack: () -> Unit,
    onToggleBookmark: (Long) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onUseSerifChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val chromeController = rememberScrollChromeController()
    var showTypographySheet by remember { mutableStateOf(false) }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Auto-extract full article if worker hasn't cached it yet
    LaunchedEffect(article?.id, article?.fullContentFetched) {
        if (article != null && !article.fullContentFetched) {
            onRequestExtractFull(article.id, false)
        }
    }

    // Track exact vertical scroll direction:
    // - Thumb dragging UP (scrollState.value increasing -> reading further down) hides both top & bottom bars
    // - Thumb dragging DOWN (scrollState.value decreasing -> scrolling slightly up) brings both bars back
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
            val bodyFamily = if (useSerif) FontFamily.Serif else FontFamily.SansSerif
            val bodyFontSize = (17f * fontScale).sp
            val bodyLineHeight = (28.5f * fontScale).sp
            val cardPalette = com.pulsenews.app.ui.theme.PlayfulPalette.cardGradientFor(article.id, article.sourceCategory)
            val categoryIcon = com.pulsenews.app.ui.theme.PlayfulPalette.categoryIcon(article.sourceCategory)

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
                        bottom = navBarBottom + 108.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Category + Read Time Pills matched to this story's playful card palette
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
                }

                // Editorial Headline
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = bodyFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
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

                if (!noImageMode && !article.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = article.imageUrl,
                        contentDescription = article.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(MaterialTheme.shapes.extraLarge)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // Structured Full-Article Blocks
                val blocks = remember(article.readableBody, article.summary) {
                    article.readableBody
                        .ifBlank { article.summary }
                        .split("\n\n")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                }

                blocks.forEach { block ->
                    when {
                        block.startsWith("[IMG]") -> {
                            if (!noImageMode) {
                                val imgUrl = block.removePrefix("[IMG]").trim()
                                if (imgUrl.startsWith("http", ignoreCase = true)) {
                                    AsyncImage(
                                        model = imgUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 10f)
                                            .clip(MaterialTheme.shapes.large)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    )
                                }
                            }
                        }
                        block.startsWith("## ") -> {
                            Text(
                                text = block.removePrefix("## ").trim(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = bodyFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        block.startsWith("> ") -> {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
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
                                    Text(
                                        text = block.removePrefix("> ").trim(),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = bodyFamily,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = bodyFontSize,
                                            lineHeight = bodyLineHeight
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                        else -> {
                            Text(
                                text = block,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = bodyFamily,
                                    fontSize = bodyFontSize,
                                    lineHeight = bodyLineHeight
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Persistent subtle 3dp multi-color gradient reading progress line right below status bar!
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
                    .background(com.pulsenews.app.ui.theme.PlayfulPalette.cheerfulAccentBrush())
            )
        }

        // Auto-Hiding Material 3 Expressive Floating Reader Top Bar (explicit onSurface contentColor!)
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
                        if (!noImageMode && !article?.sourceIconUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = article?.sourceIconUrl,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Text(
                            text = article?.sourceTitle ?: "Reader",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (article != null && article.fullContentFetched && !article.fullContentText.isNullOrBlank()) {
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
                                Text("Full Reader", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Auto-Hiding Vibrant M3 Expressive Floating Reader Pill + Quick Scroll-to-Top Circle
        if (article != null) {
            AnimatedVisibility(
                visible = chromeController.isVisible,
                enter = slideInVertically(animationSpec = spatialSpring) { it + 80 } + fadeIn(effectsSpring),
                exit = slideOutVertically(animationSpec = spatialSpring) { it + 80 } + fadeOut(effectsSpring),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Vibrant Expressive Floating Toolbar Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        tonalElevation = 6.dp,
                        shadowElevation = 10.dp,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(onClick = { showTypographySheet = true }) {
                                Icon(Icons.Rounded.FormatSize, contentDescription = "Typography")
                            }

                            if (article.isBookmarked) {
                                Surface(
                                    onClick = { onToggleBookmark(article.id) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Bookmark, contentDescription = "Saved", modifier = Modifier.size(20.dp))
                                    }
                                }
                            } else {
                                IconButton(onClick = { onToggleBookmark(article.id) }) {
                                    Icon(Icons.Outlined.BookmarkBorder, contentDescription = "Bookmark")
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

                            IconButton(onClick = { Formatters.shareArticle(context, article.title, article.link) }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share")
                            }

                            if (article.link.isNotBlank()) {
                                IconButton(onClick = { Formatters.openInCustomTab(context, article.link) }) {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = "Open source website")
                                }
                            }
                        }
                    }

                    // Animated Detached Quick Scroll-to-Top Circle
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
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shadowElevation = 10.dp,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Scroll to top",
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTypographySheet) {
        ModalBottomSheet(
            onDismissRequest = { showTypographySheet = false },
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Reader Typography",
                    style = MaterialTheme.typography.titleLarge
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Text Size", style = MaterialTheme.typography.labelLarge)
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Typeface", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TonalToggleButton(
                            checked = !useSerif,
                            onCheckedChange = { onUseSerifChange(false) },
                            shapes = ToggleButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Sans Serif", fontFamily = FontFamily.SansSerif)
                        }
                        TonalToggleButton(
                            checked = useSerif,
                            onCheckedChange = { onUseSerifChange(true) },
                            shapes = ToggleButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Editorial Serif", fontFamily = FontFamily.Serif)
                        }
                    }
                }
            }
        }
    }
}
