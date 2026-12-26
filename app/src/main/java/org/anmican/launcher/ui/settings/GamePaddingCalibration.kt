/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.anmican.launcher.R
import org.anmican.launcher.ui.LocalSceneInteractive
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.components.AnmicanTextButton
import org.anmican.launcher.ui.theme.AnmicanTheme
import org.anmican.launcher.utils.ScreenEdges
import top.yukonga.miuix.kmp.basic.Slider

@Composable
fun GamePaddingCalibration(
    value: Int,
    defaultPadding: Int,
    onSave: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val labels = androidx.compose.ui.platform.LocalResources.current
    val colors = AnmicanTheme.colors
    var padding by rememberSaveable(value) { mutableIntStateOf(value) }
    BackHandler(enabled = LocalSceneInteractive.current, onBack = onClose)
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val maximum = ScreenEdges.maxGameSidePaddingPx(constraints.maxWidth, constraints.maxHeight)
            val sidePx = padding.coerceIn(0, maximum)
            val sideDp = with(density) { sidePx.toDp() }
            val viewportWidth = constraints.maxWidth - sidePx * 2
            val viewportHeight = constraints.maxHeight
            val frame = Color(0xFFFFD54F)
            Canvas(Modifier.fillMaxSize()) {
                val left = sidePx.toFloat()
                val right = size.width - left
                val top = 0f
                val bottom = size.height
                clipRect(left, top, right, bottom) {
                    drawRect(Color(0xFF142130))
                    val step = 32.dp.toPx()
                    var x = left
                    while (x <= right) {
                        drawLine(Color.White.copy(alpha = 0.12f), Offset(x, top), Offset(x, bottom))
                        x += step
                    }
                    var y = top
                    while (y <= bottom) {
                        drawLine(Color.White.copy(alpha = 0.12f), Offset(left, y), Offset(right, y))
                        y += step
                    }
                    val stroke = 2.dp.toPx()
                    drawRect(
                        frame,
                        Offset(left + stroke / 2, top + stroke / 2),
                        Size(
                            (right - left - stroke).coerceAtLeast(0f),
                            (bottom - top - stroke).coerceAtLeast(0f),
                        ),
                        style = Stroke(stroke),
                    )
                    val center = Offset(size.width / 2, size.height / 2)
                    drawLine(frame, center - Offset(16.dp.toPx(), 0f), center + Offset(16.dp.toPx(), 0f), stroke)
                    drawLine(frame, center - Offset(0f, 16.dp.toPx()), center + Offset(0f, 16.dp.toPx()), stroke)
                }
            }
            Text(
                stringResource(R.string.top_left),
                color = frame,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.TopStart).absolutePadding(left = sideDp + 8.dp, top = 6.dp),
            )
            Text(
                stringResource(R.string.top_right),
                color = frame,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.TopEnd).absolutePadding(right = sideDp + 8.dp, top = 6.dp),
            )
            Text(
                stringResource(R.string.bottom_left),
                color = frame,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.BottomStart).absolutePadding(left = sideDp + 8.dp, bottom = 6.dp),
            )
            Text(
                stringResource(R.string.bottom_right),
                color = frame,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.BottomEnd).absolutePadding(right = sideDp + 8.dp, bottom = 6.dp),
            )
            Column(
                Modifier.align(Alignment.TopCenter).padding(top = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.game_viewport), color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.padding_preview_hint, sidePx), color = frame, style = MaterialTheme.typography.bodySmall)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(20.dp)
                    .width(440.dp)
                    .clip(AnmicanShapes.Dialog)
                    .background(colors.surface.copy(alpha = 0.94f), AnmicanShapes.Dialog)
                    .border(0.75.dp, colors.borderStrong, AnmicanShapes.Dialog)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.px_per_side, sidePx),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "$viewportWidth × $viewportHeight",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnmicanButton(
                        onClick = { padding = sidePx - 1 },
                        enabled = sidePx > 0,
                        primary = false,
                        minHeight = 40.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .sizeIn(minWidth = 44.dp, minHeight = 40.dp)
                            .semantics { contentDescription = labels.getString(R.string.decrease_padding) },
                    ) { Text("−", style = MaterialTheme.typography.titleMedium) }
                    Slider(
                        value = sidePx.toFloat(),
                        onValueChange = { padding = it.roundToInt() },
                        valueRange = 0f..maximum.coerceAtLeast(1).toFloat(),
                        enabled = maximum > 0,
                        modifier = Modifier
                            .weight(1f)
                            .semantics {
                                contentDescription = labels.getString(R.string.side_padding)
                                stateDescription = "$sidePx px"
                            },
                    )
                    AnmicanButton(
                        onClick = { padding = sidePx + 1 },
                        enabled = sidePx < maximum,
                        primary = false,
                        minHeight = 40.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .sizeIn(minWidth = 44.dp, minHeight = 40.dp)
                            .semantics { contentDescription = labels.getString(R.string.increase_padding) },
                    ) { Text("+", style = MaterialTheme.typography.titleMedium) }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    AnmicanTextButton(
                        onClick = { padding = defaultPadding },
                        contentColor = colors.textSecondary,
                    ) { Text(stringResource(R.string.reset)) }
                    Spacer(Modifier.weight(1f))
                    AnmicanTextButton(
                        onClick = onClose,
                        contentColor = colors.textSecondary,
                    ) { Text(stringResource(R.string.cancel)) }
                    AnmicanButton(onClick = { onSave(sidePx) }, minHeight = 36.dp) {
                        Text(stringResource(R.string.save))
                    }
                }
                Text(
                    stringResource(R.string.padding_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                )
            }
        }
    }
}
