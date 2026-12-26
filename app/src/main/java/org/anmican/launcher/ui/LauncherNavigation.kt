/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer
import org.anmican.launcher.tasks.TaskId
import org.anmican.launcher.ui.home.HomeRoute
import org.anmican.launcher.ui.home.homeRouteSerializers
import org.anmican.launcher.ui.settings.SettingsRoute
import org.anmican.launcher.ui.settings.settingsRouteSerializers
import org.anmican.launcher.ui.versions.VersionRoute
import org.anmican.launcher.ui.versions.versionRouteSerializers

internal interface Destination : NavKey

internal val launcherRouteSerializers = SerializersModule {
    include(homeRouteSerializers)
    include(versionRouteSerializers)
    include(settingsRouteSerializers)
}

private val launcherBackStackConfiguration = SavedStateConfiguration {
    serializersModule = launcherRouteSerializers
}

@Composable
internal fun rememberLauncherBackStack(): NavBackStack<Destination> =
    rememberSerializable(
        serializer = serializer(),
        configuration = launcherBackStackConfiguration
    ) {
        NavBackStack(HomeRoute.Overview)
    }

internal fun NavBackStack<Destination>.openPage(destination: Destination) {
    if (last() != destination) add(destination)
}

/**
 * 打开全局设置页；若返回栈中已有 [SettingsRoute.Overview]，将其移至栈顶，
 * 避免重复压栈并保证返回时回到打开设置前的调用页。
 */
internal fun NavBackStack<Destination>.openSettings() {
    Snapshot.withMutableSnapshot {
        val target = SettingsRoute.Overview
        if (last() == target) return@withMutableSnapshot
        val existing = indexOfLast { it == target }
        if (existing >= 0) removeAt(existing)
        add(target)
    }
}

internal fun NavBackStack<Destination>.back() {
    if (size > 1) removeAt(lastIndex)
}

internal val LocalNavigator = staticCompositionLocalOf<LauncherNavigator> {
    error("Launcher navigation is unavailable outside LauncherApp")
}

internal class LauncherNavigator(
    private val stack: NavBackStack<Destination>,
    private val tasksVisible: MutableState<Boolean>,
    private val focusedTaskId: MutableState<Long?> = mutableStateOf(null),
    private val taskDismissPop: MutableState<Boolean> = mutableStateOf(false),
    private val prepareInstall: () -> Unit,
) {
    val showTasks get() = tasksVisible.value
    val selectedTaskId: TaskId? get() = focusedTaskId.value?.let(::TaskId)
    val canGoBack get() = stack.size > 1
    val isTaskDismissPop get() = taskDismissPop.value

    fun clearTaskDismissPop() {
        taskDismissPop.value = false
    }

    fun open(destination: Destination) {
        taskDismissPop.value = false
        if (destination == VersionRoute.Install && stack.last() != destination) prepareInstall()
        stack.openPage(destination)
    }

    fun openSettings() {
        taskDismissPop.value = false
        stack.openSettings()
    }

    fun openTasks(taskId: TaskId? = null) {
        focusedTaskId.value = taskId?.value
        tasksVisible.value = true
    }

    fun selectTask(taskId: TaskId?) {
        focusedTaskId.value = taskId?.value
    }

    fun closeTasks() {
        tasksVisible.value = false
        focusedTaskId.value = null
    }

    fun back() {
        if (showTasks) {
            if (focusedTaskId.value != null) {
                focusedTaskId.value = null
            } else {
                closeTasks()
            }
        } else {
            taskDismissPop.value = false
            stack.back()
        }
    }

    fun dismissForTask() {
        if (stack.size > 1) {
            Snapshot.withMutableSnapshot {
                taskDismissPop.value = true
                stack.back()
            }
        }
    }

    // Deletion can finish after the user has navigated elsewhere.
    fun popIfCurrent(destination: Destination) {
        if (stack.last() == destination) {
            taskDismissPop.value = false
            stack.back()
        }
    }
}
