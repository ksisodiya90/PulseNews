package com.pulsenews.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pulsenews.app.data.local.ArticleEntity
import com.pulsenews.app.domain.model.HealthStatus
import com.pulsenews.app.ui.theme.LocalHealthColors
import com.pulsenews.app.ui.theme.PlayfulBookmarkButton
import com.pulsenews.app.ui.theme.PlayfulPalette
import com.pulsenews.app.ui.theme.bouncyClickable
import com.pulsenews.app.ui.theme.playfulGentleFloat
import com.pulsenews.app.ui.util.Formatters
import com.pulsenews.app.ui.util.rememberAdaptiveImageModel
import kotlin.math.abs

@Composable
fun ExpressiveSourceAvatar(
    title: String,
    iconUrl: String?,
    size: Dp = 44.dp,
    shapeSeed: Int = title.hashCode(),
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val decorativeShape: Shape = when (abs(shapeSeed) % 4) {
        0 -> MaterialShapes.Cookie9Sided.toShape()
        1 -> MaterialShapes.Clover4Leaf.toShape()
        2 -> MaterialShapes.SoftBurst.toShape()
        else -> MaterialShapes.Sunny.toShape()
    }
    val (containerColor, contentColor) = when (abs(shapeSeed) % 3) {
        0 -> cs.primaryContainer to cs.onPrimaryContainer
        1 -> cs.secondaryContainer to cs.onSecondaryContainer
        else -> cs.tertiaryContainer to cs.onTertiaryContainer
    }
    val initials = title.trim()
        .split(Regex("\\s+"))
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "R" }

    Box(
        modifier = modifier
            .size(size)
            .clip(decorativeShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = contentColor
        )
        if (!iconUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .size(size * 0.62f)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = iconUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(size * 0.52f)
                        .clip(CircleShape)
                )
            }
        }
    }
}

@Composable
fun HealthStatusBadge(
    status: HealthStatus,
    httpCode: Int?,
    latencyMs: Long?,
    modifier: Modifier = Modifier
) {
    val healthColors = LocalHealthColors.current
    val (bg, fg, icon, label) = when (status) {
        HealthStatus.HEALTHY -> Quad(
            healthColors.healthyContainer,
            healthColors.onHealthyContainer,
            Icons.Rounded.CheckCircle,
            buildString {
                append("Healthy")
                if (httpCode != null) append(" · $httpCode")
                if (latencyMs != null && latencyMs > 0) append(" · ${Formatters.formatLatency(latencyMs)}")
            }
        )
        HealthStatus.DEGRADED -> Quad(
            healthColors.degradedContainer,
            healthColors.onDegradedContainer,
            Icons.Rounded.Warning,
            buildString {
                append("Slow / Empty")
                if (latencyMs != null && latencyMs > 0) append(" · ${Formatters.formatLatency(latencyMs)}")
            }
        )
        HealthStatus.ERROR -> Quad(
            healthColors.errorContainer,
            healthColors.onErrorContainer,
            Icons.Rounded.Error,
            if (httpCode != null) "Error · HTTP $httpCode" else "Unreachable"
        )
        HealthStatus.UNKNOWN -> Quad(
            healthColors.unknownContainer,
            healthColors.onUnknownContainer,
            Icons.AutoMirrored.Rounded.HelpOutline,
            "Not checked"
        )
    }

    val animatedBg by animateColorAsState(bg, label = "healthBg")
    val animatedFg by animateColorAsState(fg, label = "healthFg")

    Surface(
        modifier = modifier,
        color = animatedBg,
        contentColor = animatedFg,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun ExpressiveEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(cs.primary.copy(alpha = 0.08f))
            )
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .playfulGentleFloat(amplitudeDp = 4f)
                    .clip(MaterialShapes.SoftBurst.toShape())
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = cs.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = cs.onSurface.copy(alpha = 0.72f)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * 1. BIG LIST / HERO MAGAZINE CARD — Clean F-pattern editorial hierarchy, strict 8pt spacing,
 * subtle primary-tint border, opacity-driven text hierarchy, and 44dp touch targets.
 */
@Composable
fun ArticleBigCard(
    article: ArticleEntity,
    isFeatured: Boolean = false,
    noImageMode: Boolean = false,
    dataSaverMode: Boolean = false,
    colorfulCards: Boolean = true,
    clusterOutletCount: Int = 1,
    clusterOutletNames: List<String> = emptyList(),
    onCompareCoverage: (() -> Unit)? = null,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val readAlpha = if (article.isRead) 0.76f else 1.0f
    val cardShape = if (isFeatured) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large
    val palette = PlayfulPalette.cardGradientFor(article.id, article.sourceCategory)
    val categoryIcon = PlayfulPalette.categoryIcon(article.sourceCategory)
    val adaptiveImage = rememberAdaptiveImageModel(article.imageUrl, dataSaverMode, isHero = isFeatured)

    val titleColor = if (colorfulCards) palette.titleColor else cs.onSurface
    val bodyColor = if (colorfulCards) palette.titleColor.copy(alpha = 0.76f) else cs.onSurface.copy(alpha = 0.76f)
    val metaColor = if (colorfulCards) palette.titleColor.copy(alpha = 0.62f) else cs.onSurface.copy(alpha = 0.62f)
    val accentColor = if (colorfulCards) palette.accent else cs.primary
    val borderColor = if (colorfulCards) cs.primary.copy(alpha = 0.09f) else cs.outlineVariant.copy(alpha = 0.35f)
    val fallbackBg = if (isFeatured) cs.surfaceContainerHigh else cs.surfaceContainerLow

    Card(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick),
        shape = cardShape,
        border = BorderStroke(1.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = if (colorfulCards) Color.Transparent else fallbackBg,
            contentColor = titleColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (colorfulCards) Modifier.background(palette.brush)
                    else Modifier
                )
        ) {
            if (!noImageMode && !article.imageUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (isFeatured) 16f / 9.5f else 16f / 9f)
                        .padding(if (isFeatured) 0.dp else 12.dp)
                        .clip(
                            if (isFeatured) RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                            else MaterialTheme.shapes.medium
                        )
                        .background(cs.surfaceContainerHighest)
                ) {
                    AsyncImage(
                        model = adaptiveImage,
                        contentDescription = article.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.24f))
                                )
                            )
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        shape = RoundedCornerShape(50),
                        color = if (colorfulCards) palette.badgeBg.copy(alpha = 0.94f)
                        else cs.primary.copy(alpha = 0.92f),
                        contentColor = if (colorfulCards) palette.badgeFg else cs.onPrimary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(categoryIcon, contentDescription = null, modifier = Modifier.size(13.dp))
                            Text(
                                text = if (isFeatured) "TOP · ${(article.cityName ?: article.sourceCategory).uppercase()}"
                                else (article.cityName ?: article.sourceCategory).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (article.fullContentFetched && !article.fullContentText.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            shape = RoundedCornerShape(50),
                            color = cs.surface.copy(alpha = 0.92f),
                            contentColor = accentColor
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.OfflinePin, contentDescription = null, modifier = Modifier.size(13.dp))
                                Text("Offline", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(readAlpha)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (noImageMode || article.imageUrl.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (colorfulCards) palette.badgeBg else cs.primaryContainer,
                            contentColor = if (colorfulCards) palette.badgeFg else cs.onPrimaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(categoryIcon, contentDescription = null, modifier = Modifier.size(12.dp))
                                Text(
                                    text = article.cityName ?: article.sourceCategory,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else if (!article.sourceIconUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = article.sourceIconUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.RssFeed,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = article.sourceTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "· ${Formatters.relativeTime(article.publishedAt)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = metaColor
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = article.title,
                    style = if (isFeatured) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (article.summary.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = article.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = bodyColor,
                        maxLines = if (isFeatured) 3 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (clusterOutletCount >= 2 && onCompareCoverage != null) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = cs.primary.copy(alpha = 0.08f),
                        contentColor = cs.primary,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.14f)),
                        modifier = Modifier.bouncyClickable(pressedScale = 0.94f, onClick = onCompareCoverage)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text(
                                text = "Compare $clusterOutletCount outlets · ${clusterOutletNames.take(3).joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = metaColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${article.readTimeMinutes} min read",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = metaColor
                        )
                        if (article.isRead) {
                            Text(
                                text = "· Read",
                                style = MaterialTheme.typography.labelMedium,
                                color = metaColor
                            )
                        }
                    }

                    PlayfulBookmarkButton(
                        isBookmarked = article.isBookmarked,
                        activeTint = accentColor,
                        inactiveTint = metaColor,
                        onClick = onBookmarkClick,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
        }
    }
}

/**
 * 2. SMALL LIST CARD — Compact scannable row with subtle tint, multi-source pill, and bouncy press.
 */
@Composable
fun ArticleSmallListCard(
    article: ArticleEntity,
    noImageMode: Boolean = false,
    dataSaverMode: Boolean = false,
    colorfulCards: Boolean = true,
    clusterOutletCount: Int = 1,
    onCompareCoverage: (() -> Unit)? = null,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val readAlpha = if (article.isRead) 0.72f else 1.0f
    val palette = PlayfulPalette.cardGradientFor(article.id, article.sourceCategory)
    val categoryIcon = PlayfulPalette.categoryIcon(article.sourceCategory)
    val adaptiveImage = rememberAdaptiveImageModel(article.imageUrl, dataSaverMode, isHero = false)

    val titleColor = if (colorfulCards) palette.titleColor else MaterialTheme.colorScheme.onSurface
    val bodyColor = if (colorfulCards) palette.bodyColor else MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = if (colorfulCards) palette.accent else MaterialTheme.colorScheme.primary
    val borderColor = if (colorfulCards) palette.borderColor.copy(alpha = 0.6f)
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(if (colorfulCards) 1.2.dp else 1.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = if (colorfulCards) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = titleColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (colorfulCards) Modifier.background(palette.brush) else Modifier)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!noImageMode && !article.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = adaptiveImage,
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                )
            } else if (colorfulCards) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(palette.badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon,
                        contentDescription = null,
                        tint = palette.badgeFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(readAlpha),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = article.sourceTitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "· ${Formatters.relativeTime(article.publishedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = bodyColor,
                        maxLines = 1
                    )
                }

                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${article.cityName ?: article.sourceCategory} · ${article.readTimeMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = bodyColor
                    )
                    if (article.fullContentFetched && !article.fullContentText.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = "Offline ready",
                            tint = accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (clusterOutletCount >= 2 && onCompareCoverage != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.bouncyClickable(pressedScale = 0.92f, onClick = onCompareCoverage)
                        ) {
                            Text(
                                text = "+${clusterOutletCount - 1} outlets",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            PlayfulBookmarkButton(
                isBookmarked = article.isBookmarked,
                activeTint = accentColor,
                inactiveTint = bodyColor,
                onClick = onBookmarkClick,
                iconSize = 19.dp,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

/**
 * 3. UNIFORM GRID CARD — Clean 2-column vibrant gradient card.
 */
@Composable
fun ArticleGridCard(
    article: ArticleEntity,
    noImageMode: Boolean = false,
    dataSaverMode: Boolean = false,
    colorfulCards: Boolean = true,
    clusterOutletCount: Int = 1,
    onCompareCoverage: (() -> Unit)? = null,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val readAlpha = if (article.isRead) 0.74f else 1.0f
    val palette = PlayfulPalette.cardGradientFor(article.id, article.sourceCategory)
    val categoryIcon = PlayfulPalette.categoryIcon(article.sourceCategory)
    val adaptiveImage = rememberAdaptiveImageModel(article.imageUrl, dataSaverMode, isHero = false)

    val titleColor = if (colorfulCards) palette.titleColor else MaterialTheme.colorScheme.onSurface
    val bodyColor = if (colorfulCards) palette.bodyColor else MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = if (colorfulCards) palette.accent else MaterialTheme.colorScheme.primary
    val borderColor = if (colorfulCards) palette.borderColor.copy(alpha = 0.65f)
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(if (colorfulCards) 1.25.dp else 1.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = if (colorfulCards) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = titleColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (colorfulCards) Modifier.background(palette.brush) else Modifier)
        ) {
            if (!noImageMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 11f)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    if (!article.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = adaptiveImage,
                            contentDescription = article.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.brush),
                            contentAlignment = Alignment.Center
                        ) {
                            ExpressiveSourceAvatar(
                                title = article.sourceTitle,
                                iconUrl = article.sourceIconUrl,
                                size = 48.dp,
                                shapeSeed = article.id.toInt()
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(50),
                        color = if (colorfulCards) palette.badgeBg.copy(alpha = 0.92f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        contentColor = if (colorfulCards) palette.badgeFg else MaterialTheme.colorScheme.onSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(categoryIcon, contentDescription = null, modifier = Modifier.size(11.dp))
                            Text(
                                text = article.cityName ?: article.sourceCategory,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (clusterOutletCount >= 2 && onCompareCoverage != null) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .bouncyClickable(pressedScale = 0.90f, onClick = onCompareCoverage),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Text(
                                text = "$clusterOutletCount outlets",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(readAlpha)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (noImageMode) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (colorfulCards) palette.badgeBg else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (colorfulCards) palette.badgeFg else MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(categoryIcon, contentDescription = null, modifier = Modifier.size(11.dp))
                            Text(
                                text = article.cityName ?: article.sourceCategory,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Text(
                    text = article.sourceTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    minLines = 3,
                    maxLines = if (noImageMode) 4 else 3,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${Formatters.relativeTime(article.publishedAt)} · ${article.readTimeMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = bodyColor,
                        maxLines = 1
                    )
                    PlayfulBookmarkButton(
                        isBookmarked = article.isBookmarked,
                        activeTint = accentColor,
                        inactiveTint = bodyColor,
                        onClick = onBookmarkClick,
                        iconSize = 17.dp,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

/**
 * 4. PINTEREST-STYLE STAGGERED MASONRY CARD — Organic varied image aspect ratio,
 * subtle editorial tint, multi-source pill, and bouncy tactile feel.
 */
@Composable
fun ArticlePinterestCard(
    article: ArticleEntity,
    noImageMode: Boolean = false,
    dataSaverMode: Boolean = false,
    colorfulCards: Boolean = true,
    clusterOutletCount: Int = 1,
    onCompareCoverage: (() -> Unit)? = null,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val readAlpha = if (article.isRead) 0.74f else 1.0f
    val variant = abs(article.id.toInt()) % 4
    val showImage = !noImageMode && !article.imageUrl.isNullOrBlank()
    val palette = PlayfulPalette.cardGradientFor(article.id, article.sourceCategory)
    val categoryIcon = PlayfulPalette.categoryIcon(article.sourceCategory)
    val adaptiveImage = rememberAdaptiveImageModel(article.imageUrl, dataSaverMode, isHero = false)

    val imageAspectRatio = when (variant) {
        0 -> 0.82f
        1 -> 1.05f
        2 -> 1.32f
        else -> 0.92f
    }

    val titleColor = if (colorfulCards) palette.titleColor else MaterialTheme.colorScheme.onSurface
    val bodyColor = if (colorfulCards) palette.bodyColor else MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = if (colorfulCards) palette.accent else MaterialTheme.colorScheme.primary
    val borderColor = if (colorfulCards) palette.borderColor.copy(alpha = 0.7f)
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(if (colorfulCards) 1.3.dp else 1.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = if (colorfulCards) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = titleColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (colorfulCards) Modifier.background(palette.brush) else Modifier)
        ) {
            if (showImage) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(imageAspectRatio)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    AsyncImage(
                        model = adaptiveImage,
                        contentDescription = article.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (clusterOutletCount >= 2 && onCompareCoverage != null) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .bouncyClickable(pressedScale = 0.90f, onClick = onCompareCoverage),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Text(
                                text = "$clusterOutletCount outlets",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(50),
                        color = if (colorfulCards) palette.badgeBg.copy(alpha = 0.94f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                        contentColor = if (colorfulCards) palette.badgeFg else MaterialTheme.colorScheme.onSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(categoryIcon, contentDescription = null, modifier = Modifier.size(11.dp))
                            Text(
                                text = article.cityName ?: article.sourceCategory,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(readAlpha)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!showImage) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (colorfulCards) palette.badgeBg else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (colorfulCards) palette.badgeFg else MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(categoryIcon, contentDescription = null, modifier = Modifier.size(11.dp))
                            Text(
                                text = article.cityName ?: article.sourceCategory,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!noImageMode && !article.sourceIconUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = article.sourceIconUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                        )
                    }
                    Text(
                        text = article.sourceTitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = article.title,
                    style = if (!showImage) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor,
                    maxLines = if (variant == 0 || !showImage) 5 else 4,
                    overflow = TextOverflow.Ellipsis
                )

                if (article.summary.isNotBlank() && (!showImage || variant % 2 == 1)) {
                    Text(
                        text = article.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = bodyColor,
                        maxLines = if (!showImage) 4 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${Formatters.relativeTime(article.publishedAt)} · ${article.readTimeMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = bodyColor,
                        maxLines = 1
                    )
                    PlayfulBookmarkButton(
                        isBookmarked = article.isBookmarked,
                        activeTint = accentColor,
                        inactiveTint = bodyColor,
                        onClick = onBookmarkClick,
                        iconSize = 17.dp,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ArticleListCard(
    article: ArticleEntity,
    noImageMode: Boolean = false,
    colorfulCards: Boolean = true,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier
) = ArticleSmallListCard(
    article = article,
    noImageMode = noImageMode,
    colorfulCards = colorfulCards,
    onClick = onClick,
    onBookmarkClick = onBookmarkClick,
    modifier = modifier
)
