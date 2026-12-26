/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui

import android.app.Application
import android.view.WindowInsets
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SceneInfo
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.delay
import org.anmican.launcher.R
import org.anmican.launcher.account.AccountManager
import org.anmican.launcher.components.jre.JreComponentManager
import org.anmican.launcher.components.vulkan.VulkanComponentManager
import org.anmican.launcher.tasks.TaskRegistry
import org.anmican.launcher.ui.components.AnmicanIconButton
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.home.HomeRoute
import org.anmican.launcher.ui.home.homeEntries
import org.anmican.launcher.ui.settings.settingsEntries
import org.anmican.launcher.ui.tasks.LocalTaskFlight
import org.anmican.launcher.ui.tasks.TaskFlightController
import org.anmican.launcher.ui.tasks.TaskPanel
import org.anmican.launcher.ui.theme.AnmicanTheme
import org.anmican.launcher.ui.versions.MeteredNetworkDownloadDialog
import org.anmican.launcher.ui.versions.VanillaUpdateConfirmation
import org.anmican.launcher.ui.versions.VersionInstallViewModel
import org.anmican.launcher.ui.versions.installTaskActions
import org.anmican.launcher.ui.versions.versionEntries

@Composable
fun LauncherApp(
    taskRegistry: TaskRegistry,
    modifier: Modifier = Modifier,
    vm: LauncherViewModel = viewModel(),
    windowInsets: WindowInsets? = null,
    onCalibrateGamePadding: () -> Unit = {},
) {
    val app = LocalContext.current.applicationContext as Application
    val interactive = LocalSceneInteractive.current
    val jre = remember(app) { JreComponentManager.get(app) }.state.collectAsState()
    val vulkan = remember(app) { VulkanComponentManager.get(app) }.state.collectAsState()
    val launcherState = vm.state.collectAsState()
    val state by launcherState
    val catalog = AccountManager.catalog.collectAsStateWithLifecycle(initialValue = null)
    val taskState = taskRegistry.tasks.collectAsState()
    val tasks by taskState
    val launchGate = vm.launchGate.collectAsState()
    val installationVm: VersionInstallViewModel = viewModel()
    val installation by installationVm.state.collectAsState()
    val meteredPrompt by installationVm.meteredPrompt.collectAsState()
    val pendingVanillaUpdates by installationVm.pendingVanillaUpdates.collectAsState()
    val taskFlight = remember { TaskFlightController() }
    LaunchedEffect(taskRegistry) {
        taskRegistry.launched.collect { event -> taskFlight.launch(event.icon) }
    }

    if (interactive) {
        val activeMetered = meteredPrompt
        val activeUpdate = pendingVanillaUpdates.firstOrNull()
        when {
            activeMetered != null -> MeteredNetworkDownloadDialog(
                taskTitle = activeMetered.taskTitle,
                onWaitForWifi = { installationVm.waitForWifi(activeMetered.taskId) },
                onContinueOnMetered = { installationVm.continueOnMetered(activeMetered.taskId) },
                onCancel = { taskRegistry.requestCancel(activeMetered.taskId) },
            )
            activeUpdate != null -> VanillaUpdateConfirmation(
                update = activeUpdate,
                canConfirm = !installation.isBusy(activeUpdate.instanceId),
                onConfirm = { installationVm.confirmVanillaUpdate(activeUpdate) },
                onSkip = { installationVm.skipVanillaUpdate(activeUpdate) },
            )
        }
    }

    val backStack = rememberLauncherBackStack()
    val tasksVisible = rememberSaveable { mutableStateOf(false) }
    val focusedTaskId = rememberSaveable { mutableStateOf<Long?>(null) }
    val taskDismissPop = remember { mutableStateOf(false) }
    val navigator = remember(backStack, tasksVisible, focusedTaskId, taskDismissPop, installationVm) {
        LauncherNavigator(backStack, tasksVisible, focusedTaskId, taskDismissPop, installationVm::prepareInstallForm)
    }
    val destination = backStack.last()
    val showTasks = navigator.showTasks
    BackHandler(enabled = interactive && showTasks, onBack = navigator::back)

    val focusManager = LocalFocusManager.current
    LaunchedEffect(destination, showTasks) { focusManager.clearFocus(force = true) }

    CompositionLocalProvider(
        LocalNavigator provides navigator,
        LocalTaskFlight provides taskFlight,
    ) {
        Box(
            modifier
                .fillMaxSize()
                .background(AnmicanTheme.colors.background),
        ) {
            LauncherScaffold(
                windowInsets = windowInsets,
                destination = destination,
                tasks = tasks,
                taskFlight = taskFlight,
                taskContent = { maxContentWidth ->
                    TaskPanel(
                        maxContentWidth = maxContentWidth,
                        tasks = tasks,
                        selectedId = navigator.selectedTaskId,
                        onSelect = navigator::selectTask,
                        onCancel = taskRegistry::requestCancel,
                        onClearFinished = taskRegistry::acknowledge,
                        actionsFor = { task ->
                            installTaskActions(task, state, installation, installationVm)
                        },
                    )
                },
            ) {
                LauncherNavDisplay(
                    backStack = backStack,
                    pageBackEnabled = interactive && !showTasks,
                    onBack = navigator::back,
                    taskDismissPop = navigator.isTaskDismissPop,
                    onClearTaskDismissPop = navigator::clearTaskDismissPop,
                    modifier = Modifier.fillMaxSize(),
                    entryProvider = entryProvider {
                        homeEntries(
                            launcherState,
                            catalog,
                            vm,
                            launchGate,
                        )
                        versionEntries(
                            launcherState = launcherState,
                            vm = vm,
                            installationVm = installationVm,
                        )
                        settingsEntries(
                            vm = vm,
                            onCalibrateGamePadding = onCalibrateGamePadding,
                        )
                    },
                )
            }
        }
    }

    var acknowledgedJre by rememberSaveable { mutableStateOf<String?>(null) }
    var acknowledgedDriver by rememberSaveable { mutableStateOf<String?>(null) }
    val launcherMessage = state.message
    val jreProblem = jre.value.error?.takeUnless { it == acknowledgedJre }
    val driverProblem = vulkan.value.error?.takeUnless { it == acknowledgedDriver }
    val message = launcherMessage ?: jreProblem ?: driverProblem
    val dismissCurrent: (String) -> Unit = { current ->
        when {
            launcherMessage == current -> vm.dismissMessage(current)
            jreProblem == current -> acknowledgedJre = current
            else -> acknowledgedDriver = current
        }
    }
    LaunchedEffect(message, interactive) {
        if (interactive && message != null) {
            delay(4200)
            dismissCurrent(message)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .padding(bottom = 16.dp, start = 24.dp, end = 24.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = interactive && message != null,
            enter = slideInVertically(spring(dampingRatio = 0.78f, stiffness = 540f)) { it / 2 } + fadeIn(tween(150)),
            exit = slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(130)),
        ) {
            val shown = message.orEmpty()
            val colors = AnmicanTheme.colors
            Row(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .clip(AnmicanShapes.Control)
                    .background(colors.surface)
                    .border(0.75.dp, colors.borderStrong, AnmicanShapes.Control)
                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    shown,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                AnmicanIconButton(
                    onClick = { dismissCurrent(shown) },
                    size = 30.dp,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.close),
                        modifier = Modifier.size(16.dp),
                        tint = colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun LauncherNavDisplay(
    backStack: List<Destination>,
    pageBackEnabled: Boolean,
    onBack: () -> Unit,
    taskDismissPop: Boolean,
    onClearTaskDismissPop: () -> Unit,
    modifier: Modifier,
    entryProvider: (Destination) -> NavEntry<Destination>,
) {
    val currentTaskDismissPop by rememberUpdatedState(taskDismissPop)
    LaunchedEffect(taskDismissPop) {
        if (taskDismissPop) {
            delay(260)
            onClearTaskDismissPop()
        }
    }
    val entries = rememberDecoratedNavEntries(
        backStack = backStack,
        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
    ) { destination ->
        val entry = entryProvider(destination)
        NavEntry(destination, contentKey = entry.contentKey, metadata = entry.metadata) {
            Box(Modifier.fillMaxSize()) { entry.Content() }
        }
    }

    val sceneState = rememberSceneState(entries, listOf(SinglePaneSceneStrategy()), onBack = onBack)
    val backEvent = rememberNavigationEventState(
        currentInfo = SceneInfo(sceneState.currentScene),
        backInfo = sceneState.previousScenes.map { SceneInfo(it) },
    )
    NavigationBackHandler(
        backEvent,
        isBackEnabled = pageBackEnabled && backStack.size > 1,
        onBackCompleted = onBack,
    )

    val slideSpring = remember { spring<IntOffset>(dampingRatio = 0.88f, stiffness = 480f) }
    val scaleSpring = remember { spring<Float>(dampingRatio = 0.88f, stiffness = 480f) }

    NavDisplay(
        sceneState = sceneState,
        navigationEventState = backEvent,
        modifier = modifier,
        transitionSpec = {
            // Apple-style horizontal push with subtle depth recession on background scene
            (slideInHorizontally(slideSpring) { (it * 0.14f).toInt() } +
                fadeIn(tween(190))) togetherWith
                (slideOutHorizontally(slideSpring) { (-it * 0.06f).toInt() } +
                    scaleOut(targetScale = 0.965f, animationSpec = scaleSpring) +
                    fadeOut(tween(160)))
        },
        popTransitionSpec = {
            if (currentTaskDismissPop) {
                fadeIn(tween(200)) togetherWith (
                    scaleOut(targetScale = 0.94f, animationSpec = scaleSpring) + fadeOut(tween(180))
                )
            } else {
                ((slideInHorizontally(slideSpring) { (-it * 0.06f).toInt() } +
                    scaleIn(initialScale = 0.965f, animationSpec = scaleSpring) +
                    fadeIn(tween(190))) togetherWith
                    (slideOutHorizontally(slideSpring) { (it * 0.14f).toInt() } +
                        fadeOut(tween(160)))).apply { targetContentZIndex = -1f }
            }
        },
    )
}
