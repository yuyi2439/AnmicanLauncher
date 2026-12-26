/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.anmican.launcher.R
import org.anmican.launcher.tasks.TaskSnapshot
import org.anmican.launcher.ui.components.AnmicanIconButton
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.theme.AnmicanTheme

private fun Context.tips() = getSharedPreferences("launcher_tips", Context.MODE_PRIVATE)

internal fun resetLauncherGuide(context: Context) {
    context.tips().edit().clear().apply()
    Toast.makeText(context, R.string.done, Toast.LENGTH_SHORT).show()
}

internal enum class GuideTip(@StringRes val message: Int) {
    DOWNLOAD(R.string.tip_download),
    COVER(R.string.tip_cover),
    SWIPE(R.string.tip_swipe),
}

internal class LauncherGuide {
    var tasks by mutableStateOf(Rect.Zero)
    var cover by mutableStateOf(Rect.Zero)
    var swipe by mutableStateOf(false)
    var shownForCover by mutableStateOf(false)
    var activeTip by mutableStateOf<GuideTip?>(null)
    val nudge = Animatable(0f)

    fun complete(context: Context, tip: GuideTip) {
        if (activeTip == tip) {
            context.tips().edit().putBoolean(tip.name, true).apply()
            if (tip != GuideTip.DOWNLOAD) shownForCover = true
            activeTip = null
        }
    }
}

internal val LocalGuide = staticCompositionLocalOf { LauncherGuide() }

internal fun Modifier.guideCover(ready: Boolean, swipe: Boolean): Modifier = composed {
    val guide = LocalGuide.current
    SideEffect { guide.swipe = swipe }
    DisposableEffect(ready) {
        guide.shownForCover = false
        onDispose { guide.cover = Rect.Zero }
    }
    if (ready) {
        onGloballyPositioned { guide.cover = it.boundsInRoot() }
            .graphicsLayer { translationX = guide.nudge.value * density }
    } else {
        this
    }
}

@Composable
internal fun GuideOverlay(guide: LauncherGuide, tasks: List<TaskSnapshot>, isHome: Boolean) {
    val context = LocalContext.current
    val prefs = remember(context) { context.tips() }
    val downloading = tasks.any { it.log != null && !it.finished }
    var tip by remember(isHome, downloading, guide.cover.isEmpty, guide.swipe, guide.shownForCover) {
        mutableStateOf(
            when {
                downloading && !prefs.contains(GuideTip.DOWNLOAD.name) -> GuideTip.DOWNLOAD
                !isHome || guide.cover.isEmpty || guide.shownForCover -> null
                !prefs.contains(GuideTip.COVER.name) -> GuideTip.COVER
                guide.swipe && !prefs.contains(GuideTip.SWIPE.name) -> GuideTip.SWIPE
                else -> null
            },
        )
    }
    SideEffect { guide.activeTip = tip }
    val current = tip
    val target = if (current == GuideTip.DOWNLOAD) guide.tasks else guide.cover
    var visible by remember(current) { mutableStateOf(false) }
    LaunchedEffect(current) {
        if (current == null) return@LaunchedEffect
        delay(450)
        visible = true
        if (current == GuideTip.SWIPE) {
            try {
                guide.nudge.animateTo(-12f, spring(dampingRatio = 0.72f, stiffness = 380f))
                guide.nudge.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 420f))
            } finally {
                withContext(NonCancellable) { guide.nudge.snapTo(0f) }
            }
        }
    }
    DisposableEffect(current) {
        onDispose {
            if (current != null && guide.activeTip == current) guide.activeTip = null
        }
    }
    if (current == null || target.isEmpty) return
    val dismiss = {
        guide.complete(context, current)
        tip = null
    }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var tooltipSize by remember(current) { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val colors = AnmicanTheme.colors
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() },
    ) {
        val fullW = constraints.maxWidth
        val fullH = constraints.maxHeight
        val edgePx = with(density) { 12.dp.roundToPx() }
        val coverTopPadPx = with(density) { 14.dp.roundToPx() }
        val downloadGapPx = with(density) { 8.dp.roundToPx() }
        val raw = target.translate(-origin)
        val anchor = Rect(
            left = raw.left.coerceIn(0f, fullW.toFloat()),
            top = raw.top.coerceIn(0f, fullH.toFloat()),
            right = raw.right.coerceIn(0f, fullW.toFloat()),
            bottom = raw.bottom.coerceIn(0f, fullH.toFloat()),
        )
        val x = when (current) {
            GuideTip.DOWNLOAD -> {
                val alignedRight = anchor.right.roundToInt() - tooltipSize.width
                val maxX = (fullW - tooltipSize.width - edgePx).coerceAtLeast(edgePx)
                alignedRight.coerceIn(edgePx, maxX)
            }
            GuideTip.COVER, GuideTip.SWIPE -> {
                val centered = (anchor.center.x - tooltipSize.width / 2f).roundToInt()
                val maxX = (fullW - tooltipSize.width - edgePx).coerceAtLeast(edgePx)
                centered.coerceIn(edgePx, maxX)
            }
        }
        val y = when (current) {
            GuideTip.DOWNLOAD -> {
                val maxY = (fullH - tooltipSize.height - edgePx).coerceAtLeast(edgePx)
                (anchor.bottom.roundToInt() + downloadGapPx).coerceIn(edgePx, maxY)
            }
            GuideTip.COVER, GuideTip.SWIPE -> {
                val maxY = (fullH - tooltipSize.height - edgePx).coerceAtLeast(edgePx)
                (anchor.top.roundToInt() + coverTopPadPx).coerceIn(edgePx, maxY)
            }
        }
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.90f, animationSpec = spring(0.75f, 520f)),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.94f, animationSpec = tween(120)),
            modifier = Modifier
                .offset { IntOffset(x, y) }
                .onSizeChanged { tooltipSize = it },
        ) {
            val shape = AnmicanShapes.Control
            Row(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(shape)
                    .background(colors.accentSoft, shape)
                    .border(0.75.dp, colors.accent.copy(alpha = 0.25f), shape)
                    .clickable(onClick = dismiss)
                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(current.message),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(vertical = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onAccentSoft,
                )
                AnmicanIconButton(
                    onClick = dismiss,
                    size = 28.dp,
                    contentColor = colors.onAccentSoft,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.close),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
