package com.pulsenews.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsenews.app.ui.theme.PlayfulSpinningEmblem
import com.pulsenews.app.ui.theme.bouncyClickable

@Stable
class ScrollChromeController(
    private val hideThresholdPx: Float = 28f,
    private val showThresholdPx: Float = 16f
) {
    var isVisible by mutableStateOf(true)
        private set

    private var accumulatedDelta by mutableFloatStateOf(0f)

    fun show() {
        isVisible = true
        accumulatedDelta = 0f
    }

    fun hide() {
        isVisible = false
        accumulatedDelta = 0f
    }

    fun toggle() {
        isVisible = !isVisible
        accumulatedDelta = 0f
    }

    fun onScrollDelta(deltaY: Float) {
        if (deltaY == 0f) return
        if ((deltaY < 0f && accumulatedDelta > 0f) || (deltaY > 0f && accumulatedDelta < 0f)) {
            accumulatedDelta = 0f
        }
        accumulatedDelta += deltaY

        if (accumulatedDelta <= -hideThresholdPx && isVisible) {
            isVisible = false
            accumulatedDelta = 0f
        } else if (accumulatedDelta >= showThresholdPx && !isVisible) {
            isVisible = true
            accumulatedDelta = 0f
        }
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            onScrollDelta(available.y)
            return Offset.Zero
        }
    }
}

@Composable
fun rememberScrollChromeController(): ScrollChromeController = remember { ScrollChromeController() }

/**
 * Material 3 Expressive Floating Header Card with cheerful gradient icon medallion.
 */
@Composable
fun ExpressiveFloatingHeader(
    visible: Boolean,
    title: String,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingShape: Shape = MaterialShapes.SoftBurst.toShape(),
    leadingContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    leadingContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    leadingGradient: Pair<Color, Color>? = null,
    onLeadingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val effectsSpring = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(animationSpec = spatialSpring) { -it - 40 } + fadeIn(effectsSpring),
        exit = slideOutVertically(animationSpec = spatialSpring) { -it - 40 } + fadeOut(effectsSpring),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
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
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (leadingIcon != null) {
                    PlayfulSpinningEmblem(
                        icon = leadingIcon,
                        shape = leadingShape,
                        containerColor = leadingContainerColor,
                        contentColor = leadingContentColor,
                        triggerKey = title,
                        size = 42.dp,
                        iconSize = 21.dp,
                        onClick = onLeadingClick
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    content = actions
                )
            }
        }
    }
}

data class FloatingNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0,
    val accentStart: Color = Color(0xFF2563EB),
    val accentEnd: Color = Color(0xFF7C3AED)
)

/**
 * Playful Material 3 Expressive Split Floating Bottom Dock:
 * Calm, refined M3E tonal pill with springy icon scale bounce and haptic tap.
 */
@Composable
fun ExpressiveFloatingBottomDock(
    visible: Boolean,
    destinations: List<FloatingNavDestination>,
    selectedRoute: String?,
    onSelectDestination: (FloatingNavDestination) -> Unit,
    actionIcon: ImageVector,
    actionContentDescription: String,
    actionActive: Boolean = false,
    actionGradient: Pair<Color, Color> = Color(0xFF2563EB) to Color(0xFF8B5CF6),
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val effectsSpring = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(animationSpec = spatialSpring) { it + 80 } + fadeIn(effectsSpring),
        exit = slideOutVertically(animationSpec = spatialSpring) { it + 80 } + fadeOut(effectsSpring),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = cs.surfaceContainerHigh.copy(alpha = 0.97f),
                contentColor = cs.onSurface,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    destinations.forEach { dest ->
                        val selected = selectedRoute == dest.route
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) cs.primaryContainer else Color.Transparent,
                            label = "navPillBg"
                        )
                        val pillFg by animateColorAsState(
                            targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            label = "navPillFg"
                        )
                        val horizontalPad by animateDpAsState(
                            targetValue = if (selected) 16.dp else 12.dp,
                            label = "navPillPad"
                        )
                        val iconScale by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1f,
                            animationSpec = androidx.compose.animation.core.spring(
                                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                            ),
                            label = "navIconScale"
                        )

                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(pillBg)
                                .bouncyClickable(pressedScale = 0.92f) {
                                    onSelectDestination(dest)
                                }
                                .padding(horizontal = horizontalPad),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val iconMod = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                if (dest.badgeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge { Text(dest.badgeCount.toString()) }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                            tint = pillFg,
                                            modifier = iconMod
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                        tint = pillFg,
                                        modifier = iconMod
                                    )
                                }

                                AnimatedVisibility(visible = selected) {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = pillFg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            val actionCorner by animateDpAsState(
                targetValue = if (actionActive) 18.dp else 28.dp,
                label = "dockActionShape"
            )
            val actionBg by animateColorAsState(
                targetValue = if (actionActive) cs.tertiaryContainer else cs.primary,
                label = "dockActionBg"
            )
            val actionFg by animateColorAsState(
                targetValue = if (actionActive) cs.onTertiaryContainer else cs.onPrimary,
                label = "dockActionFg"
            )

            Surface(
                shape = RoundedCornerShape(actionCorner),
                color = actionBg,
                contentColor = actionFg,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(56.dp)
                    .bouncyClickable(pressedScale = 0.89f) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onActionClick()
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = actionContentDescription,
                        tint = actionFg,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HeaderPillIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    tint: Color? = null,
    isSpinning: Boolean = false,
    badgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val bg = if (highlighted) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.82f)
    val fg = tint ?: if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurface

    val spinAngle = if (isSpinning) {
        val transition = rememberInfiniteTransition(label = "headerIconSpin")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spinAngle"
        ).value
    } else {
        0f
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        contentColor = fg,
        modifier = modifier.size(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (badgeCount > 0) {
                BadgedBox(
                    badge = {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text(if (badgeCount > 9) "9+" else badgeCount.toString())
                        }
                    }
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = fg,
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer {
                                if (isSpinning) rotationZ = spinAngle
                            }
                    )
                }
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = fg,
                    modifier = Modifier
                        .size(19.dp)
                        .graphicsLayer {
                            if (isSpinning) rotationZ = spinAngle
                        }
                )
            }
        }
    }
}

@Composable
fun FloatingActionPopover(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = expanded,
        enter = scaleIn(initialScale = 0.85f) + fadeIn() + slideInVertically { it / 2 },
        exit = scaleOut(targetScale = 0.85f) + fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}

@Composable
fun FloatingActionPopoverItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 8.dp,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
