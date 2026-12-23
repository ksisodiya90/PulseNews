package com.pulsenews.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Tracks scroll direction with a gentle deadzone threshold so:
 * - Dragging thumb UP (scrolling DOWN through content, deltaY < 0) hides floating bars smoothly.
 * - Dragging thumb DOWN slightly (scrolling UP toward top, deltaY > 0) springs them back immediately.
 */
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
        // Reset accumulator if direction flips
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
 * Material 3 Expressive Floating Header Card:
 * Rounded tonal capsule with optional decorative MaterialShapes emblem, bold title + non-truncating
 * subtitle, and pill action buttons. Glides smoothly off-screen on scroll-down and springs back on scroll-up.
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(leadingShape)
                            .background(leadingContainerColor)
                            .then(
                                if (onLeadingClick != null) Modifier.clickable(onClick = onLeadingClick)
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = leadingContentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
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
                        overflow = TextOverflow.Ellipsis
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
    val badgeCount: Int = 0
)

/**
 * Signature Material 3 Expressive Split Floating Bottom Dock:
 * - Left: Floating rounded-pill navigation capsule with springy primaryContainer active pill
 * - Right: Detached circular expressive primary action button (e.g., Search on Today, Add on Sources)
 * Glides smoothly downward off-screen during uninterrupted reading and springs back on scroll-up.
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
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val effectsSpring = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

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
            // Left Floating Pill Navigation Capsule
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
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
                            targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            label = "navPillBg"
                        )
                        val pillFg by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            label = "navPillFg"
                        )
                        val horizontalPad by animateDpAsState(
                            targetValue = if (selected) 16.dp else 12.dp,
                            label = "navPillPad"
                        )

                        Surface(
                            onClick = { onSelectDestination(dest) },
                            shape = RoundedCornerShape(50),
                            color = pillBg,
                            contentColor = pillFg
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(44.dp)
                                    .padding(horizontal = horizontalPad),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (dest.badgeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge { Text(dest.badgeCount.toString()) }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                AnimatedVisibility(visible = selected) {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            // Right Detached Circular Expressive Primary Action Button
            val actionBg by animateColorAsState(
                targetValue = if (actionActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                label = "dockActionBg"
            )
            val actionFg by animateColorAsState(
                targetValue = if (actionActive) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary,
                label = "dockActionFg"
            )
            val actionCorner by animateDpAsState(
                targetValue = if (actionActive) 18.dp else 28.dp,
                label = "dockActionShape"
            )

            Surface(
                onClick = onActionClick,
                shape = RoundedCornerShape(actionCorner),
                color = actionBg,
                contentColor = actionFg,
                shadowElevation = 10.dp,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = actionContentDescription,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact circular tonal icon button used inside Floating Expressive Headers.
 */
@Composable
fun HeaderPillIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = if (highlighted) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
    val fg = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        contentColor = fg,
        modifier = modifier.size(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Compact expressive quick action popup menu shown above the detached right circle on Sources screen.
 */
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
