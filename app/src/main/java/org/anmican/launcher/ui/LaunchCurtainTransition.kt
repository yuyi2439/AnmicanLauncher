/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.anmican.launcher.ui.components.PressWeight
import org.anmican.launcher.ui.components.tactilePress
import org.anmican.launcher.ui.theme.AnmicanTheme

internal data class LaunchCurtainTransition(
    val sharedTransitionScope: SharedTransitionScope,
    val animatedVisibilityScope: AnimatedVisibilityScope,
    val landscapeRadius: State<Dp>,
    val editingTransition: Boolean,
    val captionAlpha: State<Float>,
    val launchTransition: Boolean,
    val buttonColor: State<Color>,
    val buttonContentColor: State<Color>,
    val buttonRadius: State<Dp>,
)

internal val LocalLaunchCurtainTransition =
    staticCompositionLocalOf<LaunchCurtainTransition?> { null }
internal val LocalLaunchPresentation = staticCompositionLocalOf<LaunchPresentation?> { null }

internal const val KEY_LAUNCH_CAPTION = "launch-caption"
internal const val KEY_LAUNCH_ACTION = "launch-action"

internal const val LANDSCAPE_TRANSITION_MS = 360
internal const val LAUNCH_TRANSITION_MS = 550
internal val LaunchEasing = FastOutSlowInEasing
internal val HomeLandscapeRadius = 24.dp
internal val EditorLandscapeRadius = 20.dp
internal val HomeLaunchButtonRadius = 16.dp
internal val CurtainLaunchButtonRadius = 24.dp
private data class LandscapeKey(val instanceId: String?)

@Composable
internal fun Modifier.sharedLandscape(instanceId: String?, restingRadius: Dp = HomeLandscapeRadius): Modifier {
    val transition = LocalLaunchCurtainTransition.current
        ?: return clip(RoundedCornerShape(restingRadius))
    val duration = if (transition.launchTransition) LAUNCH_TRANSITION_MS else LANDSCAPE_TRANSITION_MS
    return launcherSharedElement(LandscapeKey(instanceId), duration = duration)
        .clip(RoundedCornerShape(transition.landscapeRadius.value))
}

@Composable
internal fun Modifier.landscapeCaptionOverlay(enabled: Boolean): Modifier {
    val transition = LocalLaunchCurtainTransition.current ?: return this
    if (!enabled || !transition.editingTransition) return this
    return with(transition.sharedTransitionScope) {
        this@landscapeCaptionOverlay
            .renderInSharedTransitionScopeOverlay(zIndexInOverlay = 1f)
            .graphicsLayer {
                alpha = transition.captionAlpha.value
                shape = RoundedCornerShape(bottomStart = HomeLandscapeRadius, bottomEnd = HomeLandscapeRadius)
                clip = true
            }
    }
}

@Composable
internal fun Modifier.landscapeScrim(restingAlpha: Float = 1f): Modifier {
    val captionAlpha = LocalLaunchCurtainTransition.current?.captionAlpha
    return drawWithCache {
        val gradientHeight = minOf(size.height * .48f, 188.dp.toPx())
        val brush = Brush.verticalGradient(
            0f to Color.Transparent,
            .38f to Color.Black.copy(alpha = .50f),
            1f to Color.Black.copy(alpha = .80f),
            startY = size.height - gradientHeight,
            endY = size.height,
        )
        onDrawWithContent {
            drawContent()
            val alpha = captionAlpha?.value ?: restingAlpha
            if (alpha > 0f && gradientHeight > 0f) drawRect(brush, alpha = alpha)
        }
    }
}

@Composable
internal fun Modifier.launcherSharedElement(
    key: Any,
    enabled: Boolean = true,
    zIndexInOverlay: Float = 0f,
    duration: Int = LAUNCH_TRANSITION_MS,
): Modifier {
    if (!enabled) return this
    val transition = LocalLaunchCurtainTransition.current ?: return this
    val bounds = remember(duration) { BoundsTransform { _, _ -> tween(duration, easing = LaunchEasing) } }
    return with(transition.sharedTransitionScope) {
        this@launcherSharedElement.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = transition.animatedVisibilityScope,
            boundsTransform = bounds,
            zIndexInOverlay = zIndexInOverlay,
        )
    }
}

@Composable
internal fun LaunchActionButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    curtain: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    val transition = LocalLaunchCurtainTransition.current
    val morphing = transition?.launchTransition == true
    val colors = AnmicanTheme.colors
    val baseBg = if (morphing) transition.buttonColor.value else if (curtain) colors.danger else colors.accent
    val baseFg = if (morphing) transition.buttonContentColor.value else if (curtain) colors.onDanger else colors.onAccent
    val background = if (enabled || morphing) baseBg else baseBg.copy(alpha = 0.55f)
    val foreground = if (enabled || morphing) baseFg else baseFg.copy(alpha = 0.8f)
    val radius = if (morphing) transition.buttonRadius.value
        else if (curtain) CurtainLaunchButtonRadius else HomeLaunchButtonRadius
    val shareBounds = !curtain || morphing || transition?.sharedTransitionScope?.isTransitionActive == true
    val shape = RoundedCornerShape(radius)
    val interactionSource = remember { MutableInteractionSource() }

    CompositionLocalProvider(LocalContentColor provides foreground) {
        Box(
            modifier = Modifier
                .launcherSharedElement(KEY_LAUNCH_ACTION, enabled = shareBounds, zIndexInOverlay = 2f)
                .tactilePress(interactionSource, weight = PressWeight.Medium, enabled = enabled)
                .then(modifier)
                .semantics { role = Role.Button }
                .clip(shape)
                .background(background, shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}
