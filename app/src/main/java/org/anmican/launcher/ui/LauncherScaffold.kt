/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.anmican.launcher.R
import org.anmican.launcher.tasks.TaskSnapshot
import org.anmican.launcher.tasks.TaskState
import org.anmican.launcher.ui.components.PressWeight
import org.anmican.launcher.ui.components.tactilePress
import org.anmican.launcher.ui.home.HomeRoute
import org.anmican.launcher.ui.settings.SettingsRoute
import org.anmican.launcher.ui.tasks.TaskFlightController
import org.anmican.launcher.ui.tasks.TaskFlightOverlay
import org.anmican.launcher.ui.theme.AnmicanTheme
import org.anmican.launcher.utils.ScreenEdges
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import org.anmican.launcher.ui.components.SquircleShape

/**
 * 启动器无常驻一级导航栏：首页为根路由，点封面进入版本库，
 * 后台任务与全局设置统一由右上角双按钮进入。
 */
@Composable
internal fun LauncherScaffold(
    windowInsets: android.view.WindowInsets?,
    destination: Destination,
    tasks: List<TaskSnapshot>,
    taskFlight: TaskFlightController? = null,
    taskContent: @Composable (Dp) -> Unit,
    content: @Composable () -> Unit,
) {
    val navigator = LocalNavigator.current
    val showTasks = navigator.showTasks
    val density = LocalDensity.current
    val colors = AnmicanTheme.colors
    val taskTitle = stringResource(R.string.background_tasks)
    val edgePadding = with(density) {
        ScreenEdges.launcherPaddingPx(
            insets = windowInsets,
            baseHorizontalPx = 12.dp.roundToPx(),
            baseVerticalPx = 8.dp.roundToPx(),
        )
    }
    val margins = with(density) {
        Modifier.absolutePadding(
            left = edgePadding.left.toDp(),
            right = edgePadding.right.toDp(),
            top = edgePadding.top.toDp(),
            bottom = edgePadding.bottom.toDp(),
        )
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onSizeChanged { taskFlight?.updateRootSize(it) },
    ) {
        val rightInsetDp = with(density) { edgePadding.right.toDp() }
        val topInsetDp = with(density) { edgePadding.top.toDp() }
        val bottomInsetDp = with(density) { edgePadding.bottom.toDp() }
        val sheetRightDp = rightInsetDp.coerceAtLeast(10.dp)
        val sheetTopDp = topInsetDp.coerceAtLeast(10.dp)
        val sheetBottomDp = bottomInsetDp.coerceAtLeast(10.dp)
        val maxSheetWidth = (maxWidth - 48.dp).coerceAtLeast(240.dp)
        val maxTaskContentWidth = (maxSheetWidth - 28.dp - sheetRightDp).coerceAtLeast(200.dp)

        val pulseScale = remember { Animatable(1f) }
        val arrivalPulse = taskFlight?.arrivalPulse ?: 0
        LaunchedEffect(arrivalPulse) {
            if (arrivalPulse > 0) {
                pulseScale.snapTo(1f)
                pulseScale.animateTo(1.18f, spring(dampingRatio = 0.5f, stiffness = 900f))
                pulseScale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 500f))
            }
        }

        val context = LocalContext.current
        val guide = remember { LauncherGuide() }
        val activeTasks = remember(tasks) { tasks.filterNot { it.finished } }
        val runningTask = activeTasks.firstOrNull {
            it.state is TaskState.Running || it.state is TaskState.Cancelling
        }
        val runningFraction = when (val s = runningTask?.state) {
            is TaskState.Running -> s.fraction
            is TaskState.Cancelling -> s.fraction
            else -> null
        }
        val taskReservedWidth = if (runningTask != null && runningFraction != null) 132.dp else 90.dp
        val inSettings = destination is SettingsRoute
        val isHome = destination == HomeRoute.Overview

        Box(
            Modifier
                .fillMaxSize()
                .then(margins)
                .then(if (showTasks) Modifier.clearAndSetSemantics {} else Modifier),
        ) {
            CompositionLocalProvider(
                LocalMenuWidth provides taskReservedWidth,
                LocalGuide provides guide,
            ) {
                Box(Modifier.fillMaxSize()) {
                    content()
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TaskDockButton(
                    label = taskTitle,
                    tasks = tasks,
                    runningFraction = runningFraction,
                    hasActive = activeTasks.isNotEmpty(),
                    onClick = {
                        guide.complete(context, GuideTip.DOWNLOAD)
                        navigator.openTasks()
                    },
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            val bounds = coords.boundsInRoot()
                            guide.tasks = bounds
                            taskFlight?.updateTarget(bounds.center)
                        }
                        .graphicsLayer {
                            scaleX = pulseScale.value
                            scaleY = pulseScale.value
                        },
                )
                SettingsDockButton(
                    inSettings = inSettings,
                    onClick = {
                        if (inSettings) navigator.back()
                        else navigator.openSettings()
                    },
                )
            }
        }

        if (!showTasks && LocalSceneInteractive.current) {
            GuideOverlay(guide, tasks, isHome)
        }

        var dragPx by remember { mutableFloatStateOf(0f) }
        var drawerWidth by remember { mutableIntStateOf(1) }
        var rebound by remember { mutableStateOf<Job?>(null) }
        LaunchedEffect(showTasks) {
            rebound?.cancel()
            if (showTasks) dragPx = 0f
        }

        AnimatedVisibility(
            visible = showTasks,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = (1f - dragPx / drawerWidth).coerceIn(0f, 1f)
                    }
                    .background(colors.scrim)
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClickLabel = stringResource(R.string.dismiss_task),
                    ) { navigator.closeTasks() },
            )
        }

        AnimatedVisibility(
            visible = showTasks,
            modifier = Modifier.align(AbsoluteAlignment.CenterRight),
            enter = slideInHorizontally(spring(dampingRatio = 0.84f, stiffness = 460f)) { (it * 0.85f).toInt() } +
                scaleIn(
                    initialScale = 0.94f,
                    transformOrigin = TransformOrigin(1f, 0.08f),
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 460f),
                ) + fadeIn(tween(160)),
            exit = slideOutHorizontally(tween(180)) { (it * 0.9f).toInt() } +
                scaleOut(
                    targetScale = 0.96f,
                    transformOrigin = TransformOrigin(1f, 0.08f),
                    animationSpec = tween(160),
                ) + fadeOut(tween(140)),
        ) {
            val scope = rememberCoroutineScope()
            val sheetShape = SquircleShape(24.dp)
            Box(
                Modifier
                    .fillMaxHeight()
                    .padding(top = sheetTopDp, bottom = sheetBottomDp, end = sheetRightDp)
                    .widthIn(max = maxSheetWidth)
                    .onSizeChanged { drawerWidth = it.width.coerceAtLeast(1) }
                    .graphicsLayer { translationX = dragPx }
                    .draggable(
                        state = rememberDraggableState { delta ->
                            dragPx = (dragPx + delta).coerceIn(0f, drawerWidth.toFloat())
                        },
                        orientation = Orientation.Horizontal,
                        enabled = showTasks,
                        onDragStarted = { rebound?.cancel() },
                        onDragStopped = { velocity ->
                            if (dismissTasks(dragPx / drawerWidth, velocity / density.density)) {
                                navigator.closeTasks()
                            } else {
                                rebound = scope.launch {
                                    animate(
                                        initialValue = dragPx,
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.80f, stiffness = 520f),
                                    ) { value, _ -> dragPx = value }
                                }
                            }
                        },
                    )
                    .clip(sheetShape)
                    .background(colors.surface, sheetShape)
                    .border(0.75.dp, colors.borderStrong, sheetShape)
                    .semantics { paneTitle = taskTitle },
            ) {
                Row(Modifier.fillMaxHeight()) {
                    Box(
                        Modifier
                            .width(18.dp)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .width(3.5.dp)
                                .height(36.dp)
                                .background(colors.borderStrong, CircleShape),
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .padding(top = 12.dp, bottom = 12.dp, end = 12.dp),
                    ) {
                        taskContent(maxTaskContentWidth)
                    }
                }
            }
        }

        if (taskFlight != null) {
            TaskFlightOverlay(taskFlight)
        }
    }
}

@Composable
private fun SettingsDockButton(
    inSettings: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AnmicanTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val shape = SquircleShape(12.dp)
    val bg by animateColorAsState(
        if (inSettings) colors.accentSoft else colors.surface,
        label = "settingsDockBg",
    )
    val border by animateColorAsState(
        if (inSettings) colors.accent.copy(alpha = 0.25f) else colors.border,
        label = "settingsDockBorder",
    )
    val tint by animateColorAsState(
        if (inSettings) colors.accent else colors.textSecondary,
        label = "settingsDockTint",
    )
    val label = stringResource(if (inSettings) R.string.back else R.string.settings)

    Box(
        modifier = modifier
            .tactilePress(interactionSource, weight = PressWeight.Light)
            .size(36.dp)
            .clip(shape)
            .background(bg, shape)
            .border(0.75.dp, border, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_settings),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = tint,
        )
    }
}

@Composable
private fun TaskDockButton(
    label: String,
    tasks: List<TaskSnapshot>,
    runningFraction: Float?,
    hasActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AnmicanTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val shape = SquircleShape(12.dp)
    val bg by animateColorAsState(
        if (hasActive) colors.accentSoft else colors.surface,
        label = "taskDockBg",
    )
    val border by animateColorAsState(
        if (hasActive) colors.accent.copy(alpha = 0.25f) else colors.border,
        label = "taskDockBorder",
    )

    Row(
        modifier = modifier
            .tactilePress(interactionSource, weight = PressWeight.Light)
            .clip(shape)
            .background(bg, shape)
            .border(0.75.dp, border, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .height(36.dp)
            .padding(horizontal = if (runningFraction != null) 10.dp else 0.dp)
            .widthIn(min = 36.dp)
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        TaskStatusIcon(tasks)
        AnimatedContent(
            targetState = runningFraction?.let { "${(it * 100).toInt()}%" },
            transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
            label = "taskDockPct",
        ) { pct ->
            if (pct != null) {
                Text(
                    pct,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onAccentSoft,
                    maxLines = 1,
                )
            }
        }
    }
}

internal fun dismissTasks(fraction: Float, velocityDp: Float): Boolean =
    fraction > 0f && velocityDp > -650f && (fraction >= .33f || velocityDp >= 650f)

@Composable
internal fun TaskStatusIcon(tasks: List<TaskSnapshot>) {
    val colors = AnmicanTheme.colors
    val active = tasks.filterNot { it.finished }
    val running = active.filter { it.state is TaskState.Running || it.state is TaskState.Cancelling }
    val count = active.size.takeIf { it > 0 } ?: tasks.size
    val failed = tasks.any { it.state is TaskState.Failed }

    Box(contentAlignment = Alignment.Center) {
        if (running.isNotEmpty()) {
            val fraction = when (val state = running.singleOrNull()?.state) {
                is TaskState.Running -> state.fraction
                is TaskState.Cancelling -> state.fraction
                else -> null
            }
            CircularProgressIndicator(
                progress = fraction,
                size = 18.dp,
                strokeWidth = 2.2.dp,
                colors = ProgressIndicatorDefaults.progressIndicatorColors(
                    foregroundColor = colors.accent,
                    backgroundColor = colors.accent.copy(alpha = 0.22f),
                ),
            )
        } else if (active.isNotEmpty()) {
            Icon(
                painterResource(R.drawable.ic_list_alt),
                stringResource(R.string.tasks_need_attention),
                modifier = Modifier.size(18.dp),
                tint = colors.accent,
            )
        } else if (failed) {
            Icon(
                painterResource(R.drawable.ic_warning),
                stringResource(R.string.task_failed),
                modifier = Modifier.size(18.dp),
                tint = colors.danger,
            )
        } else if (tasks.any { it.state is TaskState.Succeeded }) {
            Icon(
                painterResource(R.drawable.ic_check),
                stringResource(R.string.task_complete),
                modifier = Modifier.size(18.dp),
                tint = colors.success,
            )
        } else {
            Icon(
                painterResource(R.drawable.ic_list_alt),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.textSecondary,
            )
        }
        if (count > 1 && running.isEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (failed) colors.danger else colors.accent),
            )
        }
    }
}
