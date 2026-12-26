/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.theme.AnmicanTheme

internal val LocalSceneInteractive = staticCompositionLocalOf { true }

@Composable
internal fun Modifier.sceneInteraction(interactive: Boolean): Modifier {
    val ownsInput by rememberUpdatedState(interactive)
    val touchGuard = pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (!ownsInput) event.changes.forEach { it.consume() }
            }
        }
    }
    return if (interactive) touchGuard else touchGuard
        .focusProperties { canFocus = false }
        .onPreviewKeyEvent { true }
        .semantics { hideFromAccessibility() }
}

/**
 * Miuix-inspired squircle alert dialog with smooth spring entrance and zero heavy Material elevation.
 */
@Composable
internal fun SceneAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    if (!LocalSceneInteractive.current) return
    val colors = AnmicanTheme.colors
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        val scale = remember { Animatable(0.92f) }
        val alpha = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            launch {
                scale.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 520f))
            }
            launch {
                alpha.animateTo(1f, tween(160))
            }
        }
        val shape = AnmicanShapes.Dialog
        Column(
            modifier = modifier
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(min = 280.dp, max = 640.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                }
                .clip(shape)
                .background(colors.surface, shape)
                .border(0.75.dp, colors.borderStrong, shape)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (title != null) {
                CompositionLocalProvider(
                    LocalContentColor provides colors.textPrimary,
                    LocalTextStyle provides MaterialTheme.typography.titleLarge,
                ) {
                    Box(Modifier.fillMaxWidth()) { title() }
                }
            }
            if (text != null) {
                CompositionLocalProvider(
                    LocalContentColor provides colors.textSecondary,
                    LocalTextStyle provides MaterialTheme.typography.bodyMedium,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                    ) { text() }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (dismissButton != null) dismissButton()
                    confirmButton()
                }
            }
        }
    }
}

@Composable
internal fun SceneDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    if (LocalSceneInteractive.current) Dialog(onDismissRequest, properties, content)
}

@Composable
internal fun SceneDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalSceneInteractive.current) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier
                .border(0.75.dp, AnmicanTheme.colors.borderStrong, AnmicanShapes.Control),
            shape = AnmicanShapes.Control,
            containerColor = AnmicanTheme.colors.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            content = content,
        )
    }
}
