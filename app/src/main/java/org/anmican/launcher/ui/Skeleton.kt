/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import org.anmican.launcher.ui.theme.AnmicanTheme
import org.anmican.launcher.ui.components.SquircleShape

internal class SkeletonPulse {
    val progress = Animatable(0f)
    var placeholders by mutableIntStateOf(0)
}

internal val LocalSkeletonPulse = staticCompositionLocalOf<SkeletonPulse?> { null }

@Composable
internal fun rememberSkeletonPulse(): SkeletonPulse {
    val pulse = remember { SkeletonPulse() }
    val active = pulse.placeholders > 0
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        pulse.progress.snapTo(0f)
        pulse.progress.animateTo(
            1f,
            infiniteRepeatable(tween(1450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        )
    }
    return pulse
}

@Composable
internal fun Skeleton(modifier: Modifier, shape: Shape = SquircleShape(6.dp)) {
    val color = rememberSkeletonColor(visible = true)
    Spacer(modifier.clip(shape).drawBehind { drawRect(color()) })
}

@Composable
internal fun rememberSkeletonColor(visible: Boolean): () -> Color {
    val pulse = LocalSkeletonPulse.current
    if (visible && pulse != null) {
        DisposableEffect(pulse) {
            pulse.placeholders++
            onDispose { pulse.placeholders-- }
        }
    }
    val colors = AnmicanTheme.colors
    return remember(colors, pulse) {
        val base = lerp(colors.background, colors.surfaceSunken, 0.72f)
        val peak = lerp(base, colors.textPrimary, 0.06f)
        return@remember { lerp(base, peak, pulse?.progress?.value ?: 0f) }
    }
}
