/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.anmican.launcher.ui.theme.AnmicanTheme
import top.yukonga.miuix.kmp.squircle.addSquircleRect

/** Continuous-curvature superellipse shape backed by Miuix's squircle geometry. */
@Immutable
internal data class SquircleShape(val cornerRadius: Dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val radiusPx = with(density) { cornerRadius.toPx() }
        val path = Path().apply {
            addSquircleRect(
                width = size.width,
                height = size.height,
                cornerRadius = radiusPx,
                squircleEnabled = true,
            )
        }
        return Outline.Generic(path)
    }
}

/** Shared corner tokens matching Miuix's superellipse aesthetic. */
internal object AnmicanShapes {
    val SmallRadius = 10.dp
    val ControlRadius = 14.dp
    val CardRadius = 18.dp
    val DialogRadius = 24.dp
    val CoverRadius = 24.dp

    val Small: Shape = SquircleShape(SmallRadius)
    val Control: Shape = SquircleShape(ControlRadius)
    val Card: Shape = SquircleShape(CardRadius)
    val Dialog: Shape = SquircleShape(DialogRadius)
    val Cover: Shape = SquircleShape(CoverRadius)
}

/** Physical press scale & spring tuning grouped by component mass. */
@Immutable
internal enum class PressWeight(
    val pressedScale: Float,
    val pressStiffness: Float,
    val releaseDamping: Float,
    val releaseStiffness: Float,
) {
    Light(
        pressedScale = 0.91f,
        pressStiffness = 1200f,
        releaseDamping = 0.66f,
        releaseStiffness = 680f,
    ),
    Medium(
        pressedScale = 0.955f,
        pressStiffness = 1100f,
        releaseDamping = 0.74f,
        releaseStiffness = 560f,
    ),
    Card(
        pressedScale = 0.982f,
        pressStiffness = 950f,
        releaseDamping = 0.80f,
        releaseStiffness = 480f,
    ),
}

/**
 * Global ripple-free [IndicationNodeFactory].
 * Renders only a subtle press/hover tint plus a crisp focus ring for keyboard/gamepad users.
 */
@Immutable
internal class AnmicanIndication(
    private val pressColor: Color,
    private val hoverColor: Color,
    private val focusColor: Color,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        Node(interactionSource, pressColor, hoverColor, focusColor)

    override fun hashCode(): Int {
        var result = pressColor.hashCode()
        result = 31 * result + hoverColor.hashCode()
        result = 31 * result + focusColor.hashCode()
        return result
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AnmicanIndication) return false
        return pressColor == other.pressColor &&
            hoverColor == other.hoverColor &&
            focusColor == other.focusColor
    }

    private class Node(
        private val interactionSource: InteractionSource,
        private val pressColor: Color,
        private val hoverColor: Color,
        private val focusColor: Color,
    ) : Modifier.Node(), DrawModifierNode {
        private var isPressed = false
        private var isHovered = false
        private var isFocused = false
        private val overlayAlpha = Animatable(0f)

        private fun updateTarget() {
            val target = when {
                isPressed -> 1f
                isHovered -> 0.55f
                else -> 0f
            }
            val spec = if (isPressed) {
                spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1400f)
            } else {
                spring<Float>(dampingRatio = 0.92f, stiffness = 520f)
            }
            coroutineScope.launch { overlayAlpha.animateTo(target, spec) }
        }

        override fun onAttach() {
            coroutineScope.launch {
                interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> {
                            isPressed = true
                            updateTarget()
                        }
                        is PressInteraction.Release, is PressInteraction.Cancel -> {
                            isPressed = false
                            updateTarget()
                        }
                        is HoverInteraction.Enter -> {
                            isHovered = true
                            updateTarget()
                        }
                        is HoverInteraction.Exit -> {
                            isHovered = false
                            updateTarget()
                        }
                        is FocusInteraction.Focus -> {
                            isFocused = true
                            updateTarget()
                        }
                        is FocusInteraction.Unfocus -> {
                            isFocused = false
                            updateTarget()
                        }
                    }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            val alpha = overlayAlpha.value
            if (alpha > 0.005f) {
                val baseColor = if (isPressed) pressColor else hoverColor
                drawRect(color = baseColor.copy(alpha = baseColor.alpha * alpha))
            }
            if (isFocused) {
                val strokePx = 1.75.dp.toPx()
                val inset = strokePx / 2f
                val corner = (minOf(size.width, size.height) * 0.22f).coerceAtMost(14.dp.toPx())
                drawRoundRect(
                    color = focusColor,
                    topLeft = Offset(inset, inset),
                    size = Size(
                        (size.width - strokePx).coerceAtLeast(0f),
                        (size.height - strokePx).coerceAtLeast(0f),
                    ),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(strokePx),
                )
            }
        }
    }
}

/**
 * Adds spring-driven physical press scaling in the graphics layer (zero recomposition).
 */
@Composable
internal fun Modifier.tactilePress(
    interactionSource: InteractionSource,
    weight: PressWeight = PressWeight.Medium,
    enabled: Boolean = true,
): Modifier {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(interactionSource, enabled, weight) {
        if (!enabled) {
            scale.animateTo(1f, spring(dampingRatio = weight.releaseDamping, stiffness = weight.releaseStiffness))
            return@LaunchedEffect
        }
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    launch {
                        scale.animateTo(
                            targetValue = weight.pressedScale,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = weight.pressStiffness,
                            ),
                        )
                    }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    launch {
                        scale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = weight.releaseDamping,
                                stiffness = weight.releaseStiffness,
                            ),
                        )
                    }
                }
            }
        }
    }
    return graphicsLayer {
        val s = scale.value
        scaleX = s
        scaleY = s
    }
}

@Composable
internal fun AnmicanCard(
    modifier: Modifier = Modifier,
    shape: Shape = AnmicanShapes.Card,
    color: Color = AnmicanTheme.colors.surface,
    contentColor: Color = AnmicanTheme.colors.textPrimary,
    border: BorderStroke? = BorderStroke(0.75.dp, AnmicanTheme.colors.border),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(
            modifier = modifier
                .clip(shape)
                .background(color, shape)
                .then(if (border != null) Modifier.border(border, shape) else Modifier)
                .padding(contentPadding),
            content = content,
        )
    }
}

@Composable
internal fun AnmicanTactileCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    shape: Shape = AnmicanShapes.Card,
    color: Color = AnmicanTheme.colors.surface,
    contentColor: Color = AnmicanTheme.colors.textPrimary,
    border: BorderStroke? = BorderStroke(0.75.dp, AnmicanTheme.colors.border),
    weight: PressWeight = PressWeight.Card,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = AnmicanTheme.colors.let { androidx.compose.foundation.LocalIndication.current },
            enabled = enabled,
            onClick = onClick,
            onLongClick = onLongClick,
        )
    } else {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.foundation.LocalIndication.current,
            enabled = enabled,
            onClick = onClick,
        )
    }
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(
            modifier = modifier
                .tactilePress(interactionSource, weight = weight, enabled = enabled)
                .clip(shape)
                .background(color, shape)
                .then(if (border != null) Modifier.border(border, shape) else Modifier)
                .then(clickModifier)
                .padding(contentPadding),
            content = content,
        )
    }
}

@Composable
internal fun AnmicanButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    shape: Shape = AnmicanShapes.Control,
    containerColor: Color = if (primary) AnmicanTheme.colors.accent else AnmicanTheme.colors.surfaceSunken,
    contentColor: Color = if (primary) AnmicanTheme.colors.onAccent else AnmicanTheme.colors.textPrimary,
    border: BorderStroke? = if (primary) null else BorderStroke(0.75.dp, AnmicanTheme.colors.border),
    minHeight: Dp = 40.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        if (enabled) containerColor else AnmicanTheme.colors.surfaceSunken,
        label = "anmicanButtonBg",
    )
    val fg by animateColorAsState(
        if (enabled) contentColor else AnmicanTheme.colors.textTertiary,
        label = "anmicanButtonFg",
    )
    CompositionLocalProvider(LocalContentColor provides fg) {
        Box(
            modifier = modifier
                .tactilePress(interactionSource, weight = PressWeight.Medium, enabled = enabled)
                .semantics { role = Role.Button }
                .clip(shape)
                .background(bg, shape)
                .then(if (border != null && enabled) Modifier.border(border, shape) else Modifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    enabled = enabled,
                    onClick = onClick,
                ),
            propagateMinConstraints = true,
        ) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = minHeight)
                    .padding(contentPadding),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

@Composable
internal fun AnmicanTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = AnmicanTheme.colors.accent,
    shape: Shape = AnmicanShapes.Small,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val fg = if (enabled) contentColor else AnmicanTheme.colors.textTertiary
    CompositionLocalProvider(LocalContentColor provides fg) {
        Row(
            modifier = modifier
                .tactilePress(interactionSource, weight = PressWeight.Light, enabled = enabled)
                .semantics { role = Role.Button }
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    enabled = enabled,
                    onClick = onClick,
                )
                .defaultMinSize(minHeight = 36.dp)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
internal fun AnmicanIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tonal: Boolean = false,
    size: Dp = 38.dp,
    shape: Shape = AnmicanShapes.Small,
    containerColor: Color = if (tonal) AnmicanTheme.colors.surfaceSunken else Color.Transparent,
    contentColor: Color = AnmicanTheme.colors.textPrimary,
    border: BorderStroke? = if (tonal) BorderStroke(0.75.dp, AnmicanTheme.colors.border) else null,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val fg = if (enabled) contentColor else AnmicanTheme.colors.textTertiary
    CompositionLocalProvider(LocalContentColor provides fg) {
        Box(
            modifier = modifier
                .tactilePress(interactionSource, weight = PressWeight.Light, enabled = enabled)
                .semantics { role = Role.Button }
                .defaultMinSize(minWidth = size, minHeight = size)
                .clip(shape)
                .then(if (containerColor != Color.Transparent) Modifier.background(containerColor, shape) else Modifier)
                .then(if (border != null) Modifier.border(border, shape) else Modifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    enabled = enabled,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
internal fun AnmicanBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = AnmicanTheme.colors.surfaceSunken,
    contentColor: Color = AnmicanTheme.colors.textSecondary,
) {
    Box(
        modifier = modifier
            .clip(SquircleShape(8.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Text(
            text = text,
            color = contentColor,
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}
