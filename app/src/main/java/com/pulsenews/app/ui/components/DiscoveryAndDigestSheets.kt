package com.pulsenews.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.domain.engine.DailyBriefingArchive
import com.pulsenews.app.domain.engine.DigestItem
import com.pulsenews.app.domain.engine.NewsIntelligenceEngine
import com.pulsenews.app.domain.engine.StoryCluster
import com.pulsenews.app.ui.theme.bouncyClickable
import com.pulsenews.app.ui.util.ArticleAudioController
import com.pulsenews.app.ui.util.Formatters
import com.pulsenews.app.ui.util.VoiceTonePreset
import java.util.Locale

/**
 * Side-by-side Multi-Source Coverage Comparison Sheet:
 * Shows how different news outlets frame the same story so readers spot perspective differences fast.
 */
@Composable
fun CompareCoverageSheet(
    cluster: StoryCluster,
    onOpenArticle: (ArticleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.80f)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(MaterialShapes.Clover4Leaf.toShape())
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Compare ${cluster.outletCount} Outlets",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface
                    )
                    Text(
                        text = "See different headlines & framing of this event",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(cluster.allArticles, key = { "cmp_${it.id}" }) { article ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = cs.surfaceContainerLow,
                        contentColor = cs.onSurface,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable {
                                onDismiss()
                                onOpenArticle(article)
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ExpressiveSourceAvatar(
                                    title = article.sourceTitle,
                                    iconUrl = article.sourceIconUrl,
                                    size = 32.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = article.sourceTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = cs.primary
                                    )
                                    Text(
                                        text = "${Formatters.relativeTime(article.publishedAt)} · ${article.readTimeMinutes} min read",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = cs.secondaryContainer,
                                    contentColor = cs.onSecondaryContainer
                                ) {
                                    Text(
                                        text = article.sourceCategory,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = article.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = cs.onSurface
                            )

                            if (article.summary.isNotBlank()) {
                                Text(
                                    text = article.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 3,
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

/**
 * Transparent Personalization & Topic Controls Sheet:
 * Mixes "For You" interest-based ranking (with outlet-diversity balance) + manual Topic Follows + Keyword Mutes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopicControlsSheet(
    personalizedRanking: Boolean,
    groupStoryClusters: Boolean,
    followedTopics: Set<String>,
    mutedKeywords: Set<String>,
    mutedHiddenCount: Int,
    onPersonalizedRankingChange: (Boolean) -> Unit,
    onGroupClustersChange: (Boolean) -> Unit,
    onToggleFollowTopic: (String) -> Unit,
    onAddMutedKeyword: (String) -> Unit,
    onRemoveMutedKeyword: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    var customTopicInput by remember { mutableStateOf("") }
    var customMuteInput by remember { mutableStateOf("") }

    val allTopicOptions = remember(followedTopics) {
        (NewsIntelligenceEngine.defaultSuggestedTopics + followedTopics).distinct()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .imePadding()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Personalize & Topics",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = cs.onSurface
                        )
                        Text(
                            text = "Shape your ranking, follow interests & mute noise",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }

            item(key = "ranking_toggles") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "For You Interest Ranking",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "Boosts followed topics while keeping outlet diversity (off = pure chronological)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Switch(checked = personalizedRanking, onCheckedChange = onPersonalizedRankingChange)
                        }

                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Multi-Source Story Clusters",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "Group coverage of the same event across outlets to spot framing differences",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Switch(checked = groupStoryClusters, onCheckedChange = onGroupClustersChange)
                        }
                    }
                }
            }

            item(key = "followed_topics") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Followed Topics (${followedTopics.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onSurface
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allTopicOptions.forEach { topic ->
                            val selected = followedTopics.any { it.equals(topic, ignoreCase = true) }
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleFollowTopic(topic) },
                                label = { Text(topic) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customTopicInput,
                            onValueChange = { customTopicInput = it },
                            placeholder = { Text("Follow custom topic (e.g. ISRO, RBI)…") },
                            singleLine = true,
                            shape = RoundedCornerShape(50),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (customTopicInput.isNotBlank()) {
                                        onToggleFollowTopic(customTopicInput)
                                        customTopicInput = ""
                                    }
                                }
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                if (customTopicInput.isNotBlank()) {
                                    onToggleFollowTopic(customTopicInput)
                                    customTopicInput = ""
                                }
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Follow topic")
                        }
                    }
                }
            }

            item(key = "muted_keywords") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = cs.error, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Muted Keywords & Outlets",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = cs.onSurface
                            )
                        }
                        if (mutedHiddenCount > 0) {
                            Text(
                                text = "$mutedHiddenCount hidden",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.error
                            )
                        }
                    }

                    if (mutedKeywords.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            mutedKeywords.forEach { kw ->
                                InputChip(
                                    selected = true,
                                    onClick = { onRemoveMutedKeyword(kw) },
                                    label = { Text(kw) },
                                    trailingIcon = {
                                        Icon(Icons.Rounded.Close, contentDescription = "Unmute", modifier = Modifier.size(15.dp))
                                    },
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "No muted words yet. Mute spoilers, noisy keywords, or outlets anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customMuteInput,
                            onValueChange = { customMuteInput = it },
                            placeholder = { Text("Mute keyword or outlet…") },
                            singleLine = true,
                            shape = RoundedCornerShape(50),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (customMuteInput.isNotBlank()) {
                                        onAddMutedKeyword(customMuteInput)
                                        customMuteInput = ""
                                    }
                                }
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                if (customMuteInput.isNotBlank()) {
                                    onAddMutedKeyword(customMuteInput)
                                    customMuteInput = ""
                                }
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Mute")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Daily Quick Digest (concise summaries + native offline Audio Briefing) & Past Date Archives Sheet.
 */
@Composable
fun DailyDigestAndArchiveSheet(
    quickDigest: List<DigestItem>,
    dailyArchives: List<DailyBriefingArchive>,
    audioController: ArticleAudioController,
    onOpenArticle: (ArticleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Quick Digest, 1 = Past Archives
    var expandedDayKey by remember { mutableStateOf(dailyArchives.firstOrNull()?.dayKey) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily Briefings & Archive",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Concise summaries, audio commute briefing & past days",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // Tab Switcher: Quick Digest | Past Archives
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TonalToggleButton(
                    checked = selectedTab == 0,
                    onCheckedChange = { selectedTab = 0 },
                    shapes = ToggleButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Quick Digest")
                }
                TonalToggleButton(
                    checked = selectedTab == 1,
                    onCheckedChange = { selectedTab = 1 },
                    shapes = ToggleButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Past Archives (${dailyArchives.size})")
                }
            }

            // Live Audio Mini-Player if narrating
            AnimatedVisibility(visible = audioController.isActive) {
                AudioMiniPlayerBar(audioController = audioController)
            }

            if (selectedTab == 0) {
                if (quickDigest.isNotEmpty()) {
                    Button(
                        onClick = {
                            val script = buildList {
                                add("Here is your Folio daily briefing with ${quickDigest.size} top stories.")
                                quickDigest.forEachIndexed { idx, item ->
                                    add("Story ${idx + 1}, from ${item.article.sourceTitle}. ${item.article.title}. ${item.conciseSummary}")
                                }
                                add("That wraps up your daily briefing.")
                            }
                            audioController.startNarration(
                                title = "Daily Audio Briefing",
                                paragraphs = script
                            )
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Listen to Briefing (${quickDigest.size} stories · Offline Audio)")
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(quickDigest, key = { "digest_${it.article.id}" }) { item ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable {
                                    onDismiss()
                                    onOpenArticle(item.article)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.article.sourceTitle} · ${item.article.sourceCategory}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = cs.primary
                                    )
                                    if (item.outletCount >= 2) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = cs.tertiaryContainer,
                                            contentColor = cs.onTertiaryContainer
                                        ) {
                                            Text(
                                                text = "${item.outletCount} outlets",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = item.article.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = item.conciseSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                // Past Briefings & Day-by-Day Archives
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(dailyArchives, key = { it.dayKey }) { day ->
                        val isExpanded = expandedDayKey == day.dayKey
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bouncyClickable(pressedScale = 0.98f) {
                                            expandedDayKey = if (isExpanded) null else day.dayKey
                                        },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = day.dayLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = cs.onSurface
                                        )
                                        Text(
                                            text = "${day.totalStories} stories · ${day.unreadCount} unread · ${day.topCategories.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isExpanded) cs.primaryContainer else cs.surfaceContainerHigh,
                                        contentColor = if (isExpanded) cs.onPrimaryContainer else cs.onSurfaceVariant
                                    ) {
                                        Text(
                                            text = if (isExpanded) "Hide" else "Browse",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                                        day.allArticles.take(12).forEach { art ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = cs.surface,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .bouncyClickable {
                                                        onDismiss()
                                                        onOpenArticle(art)
                                                    }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = "${art.sourceTitle} · ${art.readTimeMinutes}m",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = cs.primary
                                                    )
                                                    Text(
                                                        text = art.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = cs.onSurface,
                                                        maxLines = 2,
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
                }
            }
        }
    }
}

/**
 * Playful compact Native Audio Narration control bar (Play/Pause, Skip, Speed, Stop).
 */
@Composable
fun AudioMiniPlayerBar(
    audioController: ArticleAudioController,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var showVoiceStudio by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.primaryContainer,
        contentColor = cs.onPrimaryContainer,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(cs.primary)
                        .bouncyClickable(pressedScale = 0.90f) { showVoiceStudio = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Open Voice Studio",
                        tint = cs.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .bouncyClickable(pressedScale = 0.98f) { showVoiceStudio = true }
                ) {
                    Text(
                        text = audioController.currentTitle.ifBlank { "Audio Narration" },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Part ${audioController.currentSegmentIndex + 1}/${audioController.totalSegments.coerceAtLeast(1)} · ${audioController.selectedVoiceLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Voice Picker icon button right on the mini-player
                IconButton(onClick = { showVoiceStudio = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Choose Voice", modifier = Modifier.size(18.dp))
                }

                // Playback speed pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = cs.surface.copy(alpha = 0.65f),
                    contentColor = cs.onSurface,
                    modifier = Modifier.bouncyClickable(pressedScale = 0.90f) {
                        audioController.cycleSpeed()
                    }
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.2g", audioController.speechRate)}x",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                IconButton(onClick = { audioController.skipPrevious() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { audioController.togglePlayPause() }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (audioController.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (audioController.isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = { audioController.skipNext() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { audioController.stop() }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Stop", modifier = Modifier.size(17.dp))
                }
            }

            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(cs.onPrimaryContainer.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(audioController.progressFraction)
                        .height(3.dp)
                        .background(cs.primary)
                )
            }
        }
    }

    if (showVoiceStudio) {
        VoiceStudioBottomSheet(
            audioController = audioController,
            onDismiss = { showVoiceStudio = false }
        )
    }
}

/**
 * Natural Neural Audio Voice Studio: lets users audition & choose smoother HD neural voices
 * on their device, pick Warm/Natural voice tone pitch, set reading pace, or download more
 * Google Speech Services HD voices.
 */
@Composable
fun VoiceStudioBottomSheet(
    audioController: ArticleAudioController,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        audioController.loadAvailableVoices()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(MaterialShapes.Sunny.toShape())
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Voice Studio",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Pick smoother HD neural voices, warm tone & pacing",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // 1. Voice Tone (Warmth / Pitch) Presets
            Text(
                text = "Voice Tone",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceTonePreset.entries.forEach { preset ->
                    val selected = kotlin.math.abs(audioController.speechPitch - preset.pitch) < 0.03f
                    TonalToggleButton(
                        checked = selected,
                        onCheckedChange = { audioController.setTonePitch(preset.pitch) },
                        shapes = ToggleButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(preset.label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // 2. Reading Pace (Speed)
            Text(
                text = "Reading Pace",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface
            )
            val speeds = listOf(0.85f to "0.85x", 0.98f to "Natural", 1.15f to "1.15x", 1.35f to "1.35x", 1.55f to "1.55x")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                speeds.forEach { (rate, label) ->
                    val selected = kotlin.math.abs(audioController.speechRate - rate) < 0.05f
                    TonalToggleButton(
                        checked = selected,
                        onCheckedChange = { audioController.setSpeed(rate) },
                        shapes = ToggleButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

            // 3. On-Device Neural Voices List
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Available Voices (${audioController.availableVoices.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurface
                )
                Text(
                    text = "Tap ▶ to preview",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }

            if (audioController.isLoadingVoices) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LoadingIndicator()
                        Text(
                            text = "Discovering HD neural voices on device…",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(audioController.availableVoices, key = { it.id }) { option ->
                        val isSelected = audioController.selectedVoiceId == option.id
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) cs.primaryContainer else cs.surfaceContainerLow,
                            contentColor = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) cs.primary.copy(alpha = 0.5f) else cs.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable(pressedScale = 0.98f) {
                                    audioController.selectVoice(option, previewNow = true)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (option.isHd) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = cs.primary.copy(alpha = 0.16f),
                                                contentColor = cs.primary
                                            ) {
                                                Text(
                                                    text = "HD Neural",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = cs.surfaceContainerHighest.copy(alpha = 0.7f),
                                            contentColor = cs.onSurfaceVariant
                                        ) {
                                            Text(
                                                text = if (option.isOffline) "Offline" else "Network",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = cs.surfaceContainerHighest,
                                    contentColor = cs.onSurface,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .bouncyClickable(pressedScale = 0.90f) {
                                            audioController.previewVoice(option)
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Preview ${option.displayName}",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Active voice",
                                        tint = cs.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Helpful card to download even more Google Speech Services HD Neural Voices
                    item(key = "install_more_voices") {
                        FilledTonalButton(
                            onClick = { ArticleAudioController.openInstallTtsVoices(context) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Download More HD Voices (Google TTS)")
                        }
                    }
                }
            }
        }
    }
}
