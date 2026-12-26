/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.anmican.launcher.ui.theme.AnmicanTheme

@Immutable
private data class SegmentBounds(val startPx: Float, val endPx: Float)

// Asymmetric springs: the edge moving toward the target leads quickly while the trailing edge
// follows slightly softer, creating a fluid liquid-pill stretch across skipped items.
private val LeadingSpring = spring<Float>(dampingRatio = 0.80f, stiffness = 640f)
private val TrailingSpring = spring<Float>(dampingRatio = 0.78f, stiffness = 360f)

/**
 * Horizontal segmented selector with a single continuously sliding, spring-stretching indicator.
 * Works identically for 2 items or many, and handles rapid mid-flight interruptions gracefully.
 */
@Composable
internal fun <T> HorizontalSlidingSelector(
    items: List<T>,
    selectedIndex: Int,
    onSelect: (Int, T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trackColor: Color = AnmicanTheme.colors.surfaceSunken,
    indicatorColor: Color = AnmicanTheme.colors.surface,
    indicatorBorderColor: Color = AnmicanTheme.colors.border,
    activeContentColor: Color = AnmicanTheme.colors.textPrimary,
    inactiveContentColor: Color = AnmicanTheme.colors.textSecondary,
    cornerRadius: Dp = 12.dp,
    trackPadding: Dp = 3.dp,
    itemHeight: Dp = 34.dp,
    spacing: Dp = 2.dp,
    fillWidth: Boolean = false,
    itemContent: @Composable (item: T, selected: Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val bounds = remember(items.size) { mutableStateMapOf<Int, SegmentBounds>() }
    val startAnim = remember { Animatable(0f) }
    val endAnim = remember { Animatable(0f) }
    var initialized by remember { mutableIntStateOf(-1) }
    var lastIndex by remember { mutableIntStateOf(selectedIndex) }

    val target = bounds[selectedIndex]
    LaunchedEffect(selectedIndex, target) {
        if (target == null) return@LaunchedEffect
        if (initialized < 0) {
            startAnim.snapTo(target.startPx)
            endAnim.snapTo(target.endPx)
            initialized = selectedIndex
            lastIndex = selectedIndex
        } else {
            val movingForward = selectedIndex >= lastIndex
            lastIndex = selectedIndex
            initialized = selectedIndex
            launch {
                startAnim.animateTo(
                    targetValue = target.startPx,
                    animationSpec = if (movingForward) TrailingSpring else LeadingSpring,
                )
            }
            launch {
                endAnim.animateTo(
                    targetValue = target.endPx,
                    animationSpec = if (movingForward) LeadingSpring else TrailingSpring,
                )
            }
        }
    }

    val outerShape = SquircleShape(cornerRadius)
    val innerRadius = (cornerRadius - trackPadding).coerceAtLeast(6.dp)
    val innerShape = SquircleShape(innerRadius)
    val heightPx = with(density) { itemHeight.toPx() }

    Box(
        modifier = modifier
            .clip(outerShape)
            .background(trackColor, outerShape)
            .border(0.75.dp, AnmicanTheme.colors.border, outerShape)
            .padding(trackPadding),
    ) {
        if (initialized >= 0 && endAnim.value > startAnim.value) {
            val widthDp = with(density) { (endAnim.value - startAnim.value).coerceAtLeast(0f).toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(startAnim.value.roundToInt(), 0) }
                    .width(widthDp)
                    .height(with(density) { heightPx.toDp() })
                    .clip(innerShape)
                    .background(indicatorColor, innerShape)
                    .border(0.75.dp, indicatorBorderColor, innerShape),
            )
        }
        Row(
            modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                val interactionSource = remember(index) { MutableInteractionSource() }
                val fg by animateColorAsState(
                    if (!enabled) AnmicanTheme.colors.textTertiary
                    else if (isSelected) activeContentColor else inactiveContentColor,
                    label = "hSegFg",
                )
                Box(
                    modifier = (if (fillWidth) Modifier.weight(1f) else Modifier)
                        .height(itemHeight)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInParent()
                            bounds[index] = SegmentBounds(pos.x, pos.x + coords.size.width.toFloat())
                        }
                        .tactilePress(interactionSource, weight = PressWeight.Light, enabled = enabled)
                        .clip(innerShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            enabled = enabled,
                        ) { onSelect(index, item) }
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CompositionLocalProvider(LocalContentColor provides fg) {
                        itemContent(item, isSelected)
                    }
                }
            }
        }
    }
}

/**
 * Vertical rail / sidebar list with a single continuously sliding, spring-stretching indicator.
 * Used for both the primary launcher navigation rail and the settings category sidebar.
 */
@Composable
internal fun <T> VerticalSlidingSelector(
    items: List<T>,
    selectedIndex: Int,
    onSelect: (Int, T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    indicatorColor: Color = AnmicanTheme.colors.indicatorSurface,
    indicatorBorderColor: Color = AnmicanTheme.colors.accent.copy(alpha = 0.22f),
    activeContentColor: Color = AnmicanTheme.colors.accent,
    inactiveContentColor: Color = AnmicanTheme.colors.textSecondary,
    cornerRadius: Dp = 14.dp,
    spacing: Dp = 4.dp,
    showAccentBar: Boolean = false,
    itemModifier: Modifier = Modifier,
    itemContent: @Composable (item: T, selected: Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val bounds = remember(items.size) { mutableStateMapOf<Int, SegmentBounds>() }
    val startAnim = remember { Animatable(0f) }
    val endAnim = remember { Animatable(0f) }
    var initialized by remember { mutableIntStateOf(-1) }
    var lastIndex by remember { mutableIntStateOf(selectedIndex) }
    val visibleSelection = selectedIndex in items.indices

    val target = bounds[selectedIndex]
    LaunchedEffect(selectedIndex, target, visibleSelection) {
        if (!visibleSelection || target == null) return@LaunchedEffect
        if (initialized < 0) {
            startAnim.snapTo(target.startPx)
            endAnim.snapTo(target.endPx)
            initialized = selectedIndex
            lastIndex = selectedIndex
        } else {
            val movingDown = selectedIndex >= lastIndex
            lastIndex = selectedIndex
            initialized = selectedIndex
            launch {
                startAnim.animateTo(
                    targetValue = target.startPx,
                    animationSpec = if (movingDown) TrailingSpring else LeadingSpring,
                )
            }
            launch {
                endAnim.animateTo(
                    targetValue = target.endPx,
                    animationSpec = if (movingDown) LeadingSpring else TrailingSpring,
                )
            }
        }
    }

    val shape = SquircleShape(cornerRadius)
    Box(modifier = modifier) {
        if (visibleSelection && initialized >= 0 && endAnim.value > startAnim.value) {
            val heightDp = with(density) { (endAnim.value - startAnim.value).coerceAtLeast(0f).toDp() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, startAnim.value.roundToInt()) }
                    .height(heightDp)
                    .clip(shape)
                    .background(indicatorColor, shape)
                    .border(0.75.dp, indicatorBorderColor, shape),
            ) {
                if (showAccentBar) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 3.dp)
                            .width(3.dp)
                            .height((heightDp * 0.42f).coerceIn(12.dp, 22.dp))
                            .clip(CircleShape)
                            .background(activeContentColor),
                    )
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                val interactionSource = remember(index) { MutableInteractionSource() }
                val fg by animateColorAsState(
                    if (!enabled) AnmicanTheme.colors.textTertiary
                    else if (isSelected) activeContentColor else inactiveContentColor,
                    label = "vSegFg",
                )
                Box(
                    modifier = itemModifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInParent()
                            bounds[index] = SegmentBounds(pos.y, pos.y + coords.size.height.toFloat())
                        }
                        .tactilePress(interactionSource, weight = PressWeight.Medium, enabled = enabled)
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            enabled = enabled,
                        ) { onSelect(index, item) }
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    CompositionLocalProvider(LocalContentColor provides fg) {
                        itemContent(item, isSelected)
                    }
                }
            }
        }
    }
}

/** Smoothly morphing pill dot indicator linked directly to HorizontalPager position. */
@Composable
internal fun SlidingPagerDots(
    count: Int,
    position: () -> Float,
    modifier: Modifier = Modifier,
    dotSize: Dp = 6.dp,
    activeWidth: Dp = 18.dp,
    spacing: Dp = 5.dp,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.42f),
) {
    if (count <= 1) return
    val current = position().coerceIn(0f, (count - 1).toFloat())
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.28f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val distance = kotlin.math.abs(current - index).coerceIn(0f, 1f)
            val focus = 1f - distance
            val width = dotSize + (activeWidth - dotSize) * focus
            val color = androidx.compose.ui.graphics.lerp(inactiveColor, activeColor, focus)
            Box(
                modifier = Modifier
                    .width(width)
                    .height(dotSize)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
