/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.settings

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.anmican.launcher.R
import org.anmican.launcher.components.jre.JreComponentManager
import org.anmican.launcher.components.jre.JreResolution
import org.anmican.launcher.components.jre.resolveForLaunch
import org.anmican.launcher.components.vulkan.VulkanComponentManager
import org.anmican.launcher.components.vulkan.VulkanResolution
import org.anmican.launcher.components.vulkan.resolveForLaunch
import org.anmican.launcher.game.BackKeyMode
import org.anmican.launcher.game.DisplayTuning
import org.anmican.launcher.game.GameBackPolicy
import org.anmican.launcher.game.GameSettingsData
import org.anmican.launcher.game.GarbageCollector
import org.anmican.launcher.game.InstanceGameSettingsData
import org.anmican.launcher.game.MemoryPolicy
import org.anmican.launcher.game.PreTouchPolicy
import org.anmican.launcher.game.effectiveRenderScale
import org.anmican.launcher.game.launch.JvmArguments
import org.anmican.launcher.game.launch.JvmMemory
import org.anmican.launcher.game.sidePadding
import org.anmican.launcher.settings.GameSettings
import org.anmican.launcher.settings.InstanceSettings
import org.anmican.launcher.settings.InstanceSettingsData
import org.anmican.launcher.settings.RuntimeGameSettings
import org.anmican.launcher.settings.Settings
import org.anmican.launcher.settings.sidePadding
import org.anmican.launcher.ui.Panel
import org.anmican.launcher.ui.SceneDropdownMenu as DropdownMenu
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.components.AnmicanCard
import org.anmican.launcher.ui.components.AnmicanTactileCard
import org.anmican.launcher.ui.components.AnmicanTextButton
import org.anmican.launcher.ui.components.HorizontalSlidingSelector
import org.anmican.launcher.ui.components.PressWeight
import org.anmican.launcher.ui.theme.AnmicanTheme
import org.anmican.launcher.utils.DeviceMemory
import org.anmican.launcher.utils.SidePadding
import org.anmican.launcher.version.GameInstance
import org.anmican.launcher.version.metadata.MinecraftVersion
import org.anmican.launcher.version.metadata.VersionRuleContext
import org.anmican.overlay.model.OverlayDisplaySettings
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TextField

private data class MemoryPreview(
    val memory: DeviceMemory.Ram?,
    val budget: JvmMemory.HeapBudget?,
    val recommendation: Result<Int>,
)

private suspend fun previewMemory(context: Context, instance: GameInstance?): MemoryPreview =
    withContext(Dispatchers.IO) {
        val memory = runCatching { DeviceMemory.readRam(context) }
        val budget =
            memory.mapCatching { JvmMemory.heapBudget(it, DeviceMemory.readSwapFreeMb()) }
        val recommendation = budget.mapCatching {
            val version = instance?.requireVersion()
            val minimum = if (version == null) JvmMemory.FALLBACK_XMX_MB else
                JvmMemory.minimumXmxMb(
                    version.resolveJvmArguments(VersionRuleContext.ANDROID_ARM64_GAME)
                )
            JvmMemory.recommend(minOf(it.totalMb, memory.getOrThrow().totalMb), minimum)
        }
        MemoryPreview(memory.getOrNull(), budget.getOrNull(), recommendation)
    }

@Composable
internal fun DefaultGameSettingsPage(calibrate: () -> Unit) {
    val defaults = remember { Settings.data.map { it.game }.distinctUntilChanged() }
    val state = defaults.collectAsStateWithLifecycle(initialValue = null).value
    if (state == null) {
        Text(
            stringResource(R.string.loading_settings),
            style = MaterialTheme.typography.bodySmall,
            color = AnmicanTheme.colors.textSecondary,
        )
        return
    }
    GameSettingsPage(state, calibrate = calibrate)
}

private data class InstanceEditor(
    val instance: GameInstance,
    val local: InstanceSettings,
    val settings: InstanceSettingsData,
    val overrides: InstanceGameSettingsData,
    val effective: GameSettingsData,
    val minJavaMajor: Int?,
    val minecraftVersion: MinecraftVersion?,
)

@Composable
internal fun InstanceSettingsPage(instance: GameInstance?) {
    if (instance == null) {
        SettingsUnavailable(null)
        return
    }
    val versionId = instance.id
    val pages = remember(instance) {
        flow {
            val version = runCatching { instance.requireVersion() }.getOrNull()
            val minJavaMajor = version?.javaVersion?.majorVersion ?: version?.let { 25 }
            val minecraftVersion = MinecraftVersion.parse(version?.minecraftVersion)
            val local = instance.settings
            val settingsFlow = local.data.distinctUntilChanged()
            val defaults = Settings.data.map { it.game }.distinctUntilChanged()
            emitAll(combine(settingsFlow, defaults) { raw, global ->
                InstanceEditor(
                    instance = instance,
                    local = local,
                    settings = raw,
                    overrides = raw.game,
                    effective = GameSettings.resolve(raw.game, global),
                    minJavaMajor = minJavaMajor,
                    minecraftVersion = minecraftVersion,
                )
            })
        }.flowOn(Dispatchers.IO).map { Result.success(it) }.catch { error ->
            if (error !is Exception || error is kotlinx.coroutines.CancellationException) throw error
            emit(Result.failure(error))
        }
    }
    val result by pages.collectAsStateWithLifecycle(initialValue = null)
    val page = result?.getOrNull()
    if (page == null) {
        Box(Modifier.padding(top = 52.dp)) {
            SettingsUnavailable(result?.exceptionOrNull())
        }
        return
    }
    GameSettingsPage(page.effective, versionId, page)
}

@Composable
private fun SettingsUnavailable(error: Throwable?) {
    Text(
        error?.let { stringResource(R.string.game_settings_read_error, it.message.orEmpty()) }
            ?: stringResource(R.string.loading_settings),
        style = MaterialTheme.typography.bodySmall,
        color = AnmicanTheme.colors.textSecondary,
    )
}

@Composable
private fun GameSettingsPage(
    state: GameSettingsData,
    versionId: String? = null,
    page: InstanceEditor? = null,
    calibrate: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = LocalLifecycleOwner.current.lifecycleScope
    val colors = AnmicanTheme.colors
    val local = page?.local
    val overrides = page?.overrides
    val fallbackMemory = overrides != null && overrides.memory == null
    var preview by remember(versionId) { mutableStateOf<MemoryPreview?>(null) }
    LaunchedEffect(page?.instance) { preview = previewMemory(context, page?.instance) }
    val scroll = rememberScrollState()
    val fallbackLabel = stringResource(R.string.use_global_settings)

    val fields: @Composable ColumnScope.() -> Unit = {
        if (page != null) InstanceComponents(page)
        Panel {
            Text(
                stringResource(R.string.max_jvm_heap),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            val memory = (state.memory as? MemoryPolicy.Fixed)?.mib
            MemorySetting(
                savedXmx = memory,
                usingGlobal = fallbackMemory,
                globalLabel = if (local != null) {
                    val value = memory?.let { "$it MiB" } ?: stringResource(R.string.automatic_recommended)
                    "$fallbackLabel · $value"
                } else null,
                preview = preview,
                onSelectGlobal = if (local != null) ({
                    scope.launch { local.updateData { it.copy(game = it.game.copy(memory = null)) } }
                }) else null,
            ) { value ->
                val policy = value?.let { MemoryPolicy.Fixed(it) } ?: MemoryPolicy.Auto
                scope.launch {
                    if (local != null) local.updateData { it.copy(game = it.game.copy(memory = policy)) }
                    else Settings.updateData { it.copy(game = it.game.copy(memory = policy)) }
                }
            }
        }
        if (page != null) org.anmican.launcher.ui.versions.InstanceSettingsPanel(page.instance, true)
        AdvancedJvmSettings(state, page)
        if (calibrate != null) {
            CollapsibleSettings(R.string.display_and_input) {
                GlobalDisplaySettings(state, calibrate)
            }
        }
        if (page != null) {
            val hasOverrides = page.overrides != InstanceGameSettingsData() ||
                page.settings.jreId != null ||
                page.settings.vulkanId != null
            AnmicanTextButton(
                enabled = hasOverrides,
                contentColor = colors.danger,
                onClick = {
                    scope.launch {
                        page.local.updateData {
                            it.copy(
                                game = InstanceGameSettingsData(),
                                jreId = null,
                                vulkanId = null,
                            )
                        }
                    }
                },
            ) {
                Text(stringResource(R.string.reset_all_version_settings))
            }
        }
    }
    if (versionId == null) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = fields,
        )
    } else {
        org.anmican.launcher.ui.InstancePage(
            title = stringResource(R.string.launch_settings),
            name = versionId,
            scroll = scroll,
            summary = {
                Panel {
                    Text(
                        versionId,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                }
            },
            content = fields,
        )
    }
}

@Composable
private fun InstanceComponents(page: InstanceEditor) {
    val context = LocalContext.current
    val scope = LocalLifecycleOwner.current.lifecycleScope
    val app = context.applicationContext as Application
    val jreState by remember(app) { JreComponentManager.get(app) }.state.collectAsState()
    val vulkanState by remember(app) { VulkanComponentManager.get(app) }.state.collectAsState()
    val jrePinnedId = page.settings.jreId
    val vulkanPinnedId = page.settings.vulkanId
    val autoJre = remember(jreState, page.minJavaMajor) {
        jreState.resolveForLaunch(page.minJavaMajor, null)
    }
    val effectiveJre = remember(jreState, page.minJavaMajor, jrePinnedId) {
        jreState.resolveForLaunch(page.minJavaMajor, jrePinnedId)
    }
    val autoVulkan = remember(vulkanState, page.minecraftVersion) {
        vulkanState.resolveForLaunch(page.minecraftVersion, null)
    }
    val effectiveVulkan = remember(vulkanState, page.minecraftVersion, vulkanPinnedId) {
        vulkanState.resolveForLaunch(page.minecraftVersion, vulkanPinnedId)
    }
    val currentJreTitle = jrePinnedId?.let { id -> jreState.items.firstOrNull { it.id == id }?.name }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 500.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)) 2 else 1
        FlowRow(
            maxItemsInEachRow = columns,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ComponentPicker(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.java_runtime),
                selectedId = jrePinnedId,
                autoLabel = (autoJre as? JreResolution.Matched)?.let {
                    stringResource(R.string.auto_selected_component, it.item.name)
                } ?: stringResource(R.string.automatic_recommended),
                statusText = (effectiveJre as? JreResolution.Failed)?.let { failed ->
                    if (failed.detail != null && failed.detail != currentJreTitle) {
                        listOfNotNull(failed.summary, failed.detail).joinToString(" · ")
                    } else failed.summary
                },
                missingLabel = stringResource(R.string.pinned_jre_missing),
                options = jreState.items.map { item ->
                    val resolved = jreState.resolveForLaunch(page.minJavaMajor, item.id)
                    val failed = resolved as? JreResolution.Failed
                    DropdownOption(
                        id = item.id,
                        title = item.name,
                        subtitle = listOfNotNull(
                            item.version?.let { "Java $it" },
                            failed?.summary,
                        ).joinToString(" · ").takeIf { it.isNotEmpty() },
                        isError = failed != null,
                    )
                },
                onSelect = { selected ->
                    scope.launch { page.local.updateData { it.copy(jreId = selected) } }
                },
            )
            ComponentPicker(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.vulkan_drivers),
                selectedId = vulkanPinnedId,
                autoLabel = (autoVulkan as? VulkanResolution.Matched)?.let {
                    stringResource(R.string.auto_selected_component, it.item.name)
                } ?: stringResource(R.string.automatic_recommended),
                statusText = (effectiveVulkan as? VulkanResolution.Failed)?.let { failed ->
                    failed.detail ?: failed.summary
                },
                missingLabel = stringResource(R.string.pinned_vulkan_missing),
                options = vulkanState.items.map { item ->
                    val resolved = vulkanState.resolveForLaunch(page.minecraftVersion, item.id)
                    val failed = resolved as? VulkanResolution.Failed
                    DropdownOption(
                        id = item.id,
                        title = item.name,
                        subtitle = failed?.let { it.detail?.lineSequence()?.firstOrNull() ?: it.summary },
                        isError = failed != null,
                    )
                },
                onSelect = { selected ->
                    scope.launch { page.local.updateData { it.copy(vulkanId = selected) } }
                },
            )
        }
    }
}

@Composable
private fun CollapsibleSettings(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val colors = AnmicanTheme.colors
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "collapseChevron",
    )
    AnmicanCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(title),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Icon(
                painterResource(R.drawable.ic_down),
                stringResource(if (expanded) R.string.collapse else R.string.expand),
                Modifier
                    .size(20.dp)
                    .rotate(rotation),
                tint = colors.textSecondary,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(spring(dampingRatio = 0.86f, stiffness = 440f)) + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun AdvancedJvmSettings(state: GameSettingsData, page: InstanceEditor?) {
    val scope = LocalLifecycleOwner.current.lifecycleScope
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    val local = page?.local
    val inheritGc = page != null && page.overrides.garbageCollector == null
    val inheritPreTouch = page != null && page.overrides.preTouch == null
    val saved = page?.overrides?.customJvmArgs.orEmpty()
    var draft by rememberSaveable(page?.instance?.id, saved) { mutableStateOf(saved) }

    CollapsibleSettings(R.string.advanced_jvm_settings) {
        Text(stringResource(R.string.game_gc_title), style = type.titleSmall, color = colors.textPrimary)
        val gcOptions = buildList<GarbageCollector?> {
            if (local != null) add(null)
            addAll(GarbageCollector.entries)
        }
        val selectedGcIdx = if (local != null && inheritGc) 0
        else gcOptions.indexOf(state.garbageCollector).coerceAtLeast(0)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            HorizontalSlidingSelector(
                items = gcOptions,
                selectedIndex = selectedGcIdx,
                onSelect = { _, collector ->
                    scope.launch {
                        if (local != null) local.updateData {
                            it.copy(game = it.game.copy(garbageCollector = collector))
                        } else if (collector != null) Settings.updateData {
                            it.copy(game = it.game.copy(garbageCollector = collector))
                        }
                    }
                },
                itemHeight = 32.dp,
            ) { collector, _ ->
                val text = if (collector == null) {
                    stringResource(R.string.use_global_settings)
                } else {
                    stringResource(collector.labelRes())
                }
                Text(text, style = type.labelLarge, maxLines = 1)
            }
        }
        Text(
            stringResource(state.garbageCollector.descriptionRes()),
            style = type.bodySmall,
            color = colors.textSecondary,
        )

        HorizontalDivider(color = colors.border)

        Text("AlwaysPreTouch", style = type.titleSmall, color = colors.textPrimary)
        val preTouchOptions = buildList<PreTouchPolicy?> {
            if (local != null) add(null)
            addAll(PreTouchPolicy.entries)
        }
        val selectedPtIdx = if (local != null && inheritPreTouch) 0
        else preTouchOptions.indexOf(state.preTouch).coerceAtLeast(0)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            HorizontalSlidingSelector(
                items = preTouchOptions,
                selectedIndex = selectedPtIdx,
                onSelect = { _, policy ->
                    scope.launch {
                        if (local != null) local.updateData {
                            it.copy(game = it.game.copy(preTouch = policy))
                        } else if (policy != null) Settings.updateData {
                            it.copy(game = it.game.copy(preTouch = policy))
                        }
                    }
                },
                itemHeight = 32.dp,
            ) { policy, _ ->
                val text = if (policy == null) {
                    stringResource(R.string.use_global_settings)
                } else {
                    stringResource(policy.labelRes())
                }
                Text(text, style = type.labelLarge, maxLines = 1)
            }
        }
        Text(stringResource(R.string.pre_touch_hint), style = type.bodySmall, color = colors.textSecondary)

        if (local != null) {
            HorizontalDivider(color = colors.border)
            Text(stringResource(R.string.custom_jvm_arguments), style = type.titleSmall, color = colors.textPrimary)
            CustomJvmArgsSetting(saved, draft, { draft = it }) { value ->
                scope.launch { local.updateData { it.copy(game = it.game.copy(customJvmArgs = value)) } }
            }
        }
    }
}

@StringRes
private fun PreTouchPolicy.labelRes(): Int = when (enabled) {
    null -> R.string.version_default
    true -> R.string.on
    false -> R.string.pre_touch_off
}

@StringRes
private fun GarbageCollector.labelRes(): Int = when (this) {
    GarbageCollector.VERSION -> R.string.game_gc_version
    GarbageCollector.G1GC -> R.string.game_gc_g1
    GarbageCollector.ZGC -> R.string.game_gc_zgc
}

@StringRes
private fun GarbageCollector.descriptionRes(): Int = when (this) {
    GarbageCollector.VERSION -> R.string.game_gc_version_description
    GarbageCollector.G1GC -> R.string.game_gc_g1_description
    GarbageCollector.ZGC -> R.string.game_gc_zgc_description
}

@Composable
private fun GlobalDisplaySettings(state: GameSettingsData, calibrate: () -> Unit) {
    val scope = LocalLifecycleOwner.current.lifecycleScope
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    val runtimeSettings by RuntimeGameSettings.data.collectAsStateWithLifecycle(initialValue = null)
    val useRuntimeDisplay = runtimeSettings?.displaySettingsMigrated == true
    val sidePadding = if (useRuntimeDisplay) runtimeSettings!!.sidePadding else state.sidePadding
    val renderScale = if (useRuntimeDisplay) runtimeSettings!!.effectiveRenderScale else state.effectiveRenderScale

    StepSlider(
        label = stringResource(R.string.render_scale),
        saved = renderScale,
        range = DisplayTuning.renderScaleRange,
        step = DisplayTuning.RENDER_SCALE_STEP,
        format = { OverlayDisplaySettings.formatScale(it) },
        description = stringResource(R.string.render_scale_hint),
    ) { value ->
        val rounded = (value * 100).roundToInt() / 100f
        scope.launch {
            RuntimeGameSettings.updateData {
                it.copy(displaySettingsMigrated = true, renderScale = rounded)
            }
        }
    }

    val padding = (sidePadding as? SidePadding.Fixed)?.let { "${it.px} px" } ?: stringResource(R.string.auto)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AnmicanButton(
            onClick = calibrate,
            primary = false,
            minHeight = 36.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        ) { Text(stringResource(R.string.side_padding_summary, padding), style = type.labelLarge) }
        if (sidePadding is SidePadding.Fixed) {
            AnmicanTextButton(
                onClick = {
                    scope.launch {
                        RuntimeGameSettings.updateData {
                            it.copy(displaySettingsMigrated = true, sidePaddingPx = null)
                        }
                    }
                },
                contentColor = colors.textSecondary,
            ) { Text(stringResource(R.string.restore_automatic_padding)) }
        }
    }

    HorizontalDivider(color = colors.border)

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.show_keyboard_automatically_in_game),
            Modifier.weight(1f),
            style = type.titleSmall,
            color = colors.textPrimary,
        )
        Switch(state.autoShowKeyboard, { enabled ->
            scope.launch { Settings.updateData { it.copy(game = it.game.copy(autoShowKeyboard = enabled)) } }
        })
    }

    Text(stringResource(R.string.map_back_to_esc), style = type.titleSmall, color = colors.textPrimary)
    Text(
        when {
            Build.VERSION.SDK_INT >= GameBackPolicy.API_CALLBACK_DEFAULT_ON ->
                stringResource(R.string.modern_back_hint)
            Build.VERSION.SDK_INT >= GameBackPolicy.API_CALLBACK_INTRODUCED ->
                stringResource(R.string.back_test_hint)
            else -> stringResource(R.string.legacy_back_hint)
        },
        style = type.bodySmall,
        color = colors.textSecondary,
    )
    val backModes = listOf(
        Triple(BackKeyMode.Auto, stringResource(R.string.auto), true),
        Triple(
            BackKeyMode.Callback,
            stringResource(R.string.new_callback),
            Build.VERSION.SDK_INT >= GameBackPolicy.API_CALLBACK_INTRODUCED,
        ),
        Triple(BackKeyMode.Legacy, stringResource(R.string.legacy_back_key), true),
    )
    val selectedBackIdx = backModes.indexOfFirst { it.first == runtimeSettings?.backKeyMode }.coerceAtLeast(0)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        HorizontalSlidingSelector(
            items = backModes,
            selectedIndex = selectedBackIdx,
            enabled = runtimeSettings != null,
            onSelect = { _, (mode, _, supported) ->
                if (supported && runtimeSettings != null) {
                    scope.launch { RuntimeGameSettings.updateData { it.copy(backKeyMode = mode) } }
                }
            },
            itemHeight = 32.dp,
        ) { (_, label, _), _ ->
            Text(label, style = type.labelLarge, maxLines = 1)
        }
    }
}

/** Slider that previews locally while dragging and only persists on release. */
@Composable
private fun StepSlider(
    label: String,
    saved: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    format: (Float) -> String,
    description: String,
    onSave: (Float) -> Unit,
) {
    val colors = AnmicanTheme.colors
    val intervals = ((range.endInclusive - range.start) / step).roundToInt()
    fun snap(raw: Float) = (range.start + ((raw - range.start) / step).roundToInt() * step)
        .coerceIn(range)

    var value by remember(saved) { mutableFloatStateOf(saved) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(format(value), style = MaterialTheme.typography.labelLarge, color = colors.accent)
        }
        Slider(
            value = value,
            onValueChange = { value = snap(it) },
            onValueChangeFinished = { if (value != saved) onSave(value) },
            valueRange = range,
            steps = (intervals - 1).coerceAtLeast(0),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}

@Composable
private fun CustomJvmArgsSetting(
    saved: String,
    draft: String,
    onEdit: (String) -> Unit,
    onSave: (String?) -> Unit,
) {
    val colors = AnmicanTheme.colors
    val normalized = draft.trim()
    val parsed = remember(draft) { runCatching { JvmArguments.parseCustomArgs(draft) } }
    val error = parsed.exceptionOrNull()?.message
    val count = parsed.getOrNull()?.size ?: 0
    val modified = normalized != saved
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextField(
            value = draft,
            onValueChange = onEdit,
            minLines = 2,
            maxLines = 6,
            label = stringResource(R.string.jvm_argument_example),
            useLabelAsPlaceholder = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            error ?: if (count > 0) {
                stringResource(R.string.parsed_arguments_hint, count)
            } else {
                stringResource(R.string.argument_syntax_hint)
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (error != null) colors.danger else colors.textSecondary,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnmicanButton(
                enabled = modified && error == null,
                minHeight = 34.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                onClick = {
                    onEdit(normalized)
                    onSave(normalized.ifEmpty { null })
                },
            ) { Text(stringResource(R.string.save), style = MaterialTheme.typography.labelLarge) }
            if (draft.isNotEmpty() || saved.isNotEmpty()) {
                AnmicanTextButton(
                    contentColor = colors.textSecondary,
                    onClick = {
                        onEdit("")
                        if (saved.isNotEmpty()) onSave(null)
                    },
                ) { Text(stringResource(R.string.clear)) }
            }
        }
    }
}

@Composable
private fun MemorySetting(
    savedXmx: Int?,
    usingGlobal: Boolean,
    globalLabel: String?,
    preview: MemoryPreview?,
    onSelectGlobal: (() -> Unit)?,
    onChange: (Int?) -> Unit,
) {
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    val minManualXmx = JvmMemory.MANUAL_MINIMUM_MB
    val recommendation = preview?.recommendation
    val recommended = recommendation?.getOrNull()
    val memory = preview?.memory
    val maxManualXmx =
        memory?.let { JvmMemory.manualLimitMb(it.totalMb, it.lowMemoryThresholdMb) } ?: 0
    val normalizedXmx = savedXmx?.let { JvmMemory.normalizeManual(it, maxManualXmx) }
    var jvmXmx by rememberSaveable(normalizedXmx, maxManualXmx) {
        mutableIntStateOf(normalizedXmx ?: 0)
    }

    val modes = buildList {
        if (onSelectGlobal != null && globalLabel != null) add("global" to globalLabel)
        add("auto" to stringResource(R.string.automatic_recommended))
        add("manual" to stringResource(R.string.manual))
    }
    val selectedModeIdx = when {
        onSelectGlobal != null && usingGlobal -> 0
        savedXmx == null -> modes.indexOfFirst { it.first == "auto" }
        else -> modes.indexOfFirst { it.first == "manual" }
    }.coerceAtLeast(0)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            HorizontalSlidingSelector(
                items = modes,
                selectedIndex = selectedModeIdx,
                onSelect = { _, (key, _) ->
                    when (key) {
                        "global" -> onSelectGlobal?.invoke()
                        "auto" -> onChange(null)
                        "manual" -> {
                            if (maxManualXmx >= minManualXmx && (usingGlobal || savedXmx == null)) {
                                onChange(normalizedXmx ?: minOf(JvmMemory.DEFAULT_MAXIMUM_MB, maxManualXmx))
                            }
                        }
                    }
                },
                itemHeight = 32.dp,
            ) { (_, label), _ ->
                Text(label, style = type.labelLarge, maxLines = 1)
            }
        }
        if (savedXmx == null) {
            val message = if (recommended == null) {
                recommendation?.exceptionOrNull()?.message ?: stringResource(R.string.calculating_heap_limit)
            } else {
                stringResource(R.string.estimated_heap_limit, recommended)
            }
            Text(message, style = type.bodySmall, color = colors.textSecondary)
        } else if (normalizedXmx == null) {
            Text(
                if (preview == null) stringResource(R.string.calculating_heap_limit)
                else stringResource(R.string.cannot_determine_the_available_heap_range),
                style = type.bodySmall,
                color = colors.textSecondary,
            )
        } else {
            Text(
                stringResource(R.string.heap_limit, jvmXmx),
                style = type.titleSmall,
                color = colors.accent,
            )
            if (maxManualXmx > minManualXmx) {
                val steps = ((maxManualXmx - minManualXmx) / JvmMemory.MANUAL_STEP_MB - 1).coerceAtLeast(0)
                Slider(
                    value = jvmXmx.toFloat().coerceIn(minManualXmx.toFloat(), maxManualXmx.toFloat()),
                    onValueChange = {
                        jvmXmx = checkNotNull(JvmMemory.normalizeManual(it.roundToInt(), maxManualXmx))
                    },
                    onValueChangeFinished = {
                        if (jvmXmx != normalizedXmx) onChange(jvmXmx)
                        jvmXmx = normalizedXmx
                    },
                    valueRange = minManualXmx.toFloat()..maxManualXmx.toFloat(),
                    steps = steps,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("$minManualXmx MiB", style = type.bodySmall, color = colors.textTertiary)
                    Text("$maxManualXmx MiB", style = type.bodySmall, color = colors.textTertiary)
                }
            }
            Text(
                stringResource(R.string.initial_heap_hint),
                style = type.bodySmall,
                color = colors.textSecondary,
            )
        }
        val budget = preview?.budget
        if (memory != null && budget != null) {
            val gameMb = if (savedXmx == null) recommended else normalizedXmx?.let { jvmXmx }
            MemoryUsageBar(memory, budget, gameMb)
        }
    }
}

@Composable
private fun MemoryUsageBar(memory: DeviceMemory.Ram, budget: JvmMemory.HeapBudget, gameMb: Int?) {
    val used = memory.totalMb - memory.availableMb
    val threshold = memory.lowMemoryThresholdMb.coerceAtMost(memory.availableMb)
    val game = (gameMb ?: 0).coerceAtMost(budget.totalMb)
    val remaining = memory.availableMb - threshold + budget.swapMb - game
    val colors = AnmicanTheme.colors
    val usedColor = colors.accent
    val thresholdColor = colors.warning
    val gameColor = colors.accent.copy(alpha = 0.42f)
    val segments = listOf(
        used to usedColor,
        threshold to thresholdColor,
        game to gameColor,
        remaining to colors.surfaceSunken,
    )
    val labels = listOf(
        Triple(stringResource(R.string.used), "$used MiB", usedColor),
        Triple(stringResource(R.string.low_memory_threshold), "${memory.lowMemoryThresholdMb} MiB", thresholdColor),
        Triple(stringResource(R.string.game_heap_limit), gameMb?.let { "$it MiB" } ?: "—", gameColor),
    )
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val swap = if (budget.swapMb > 0) stringResource(R.string.includes_mib_swap, budget.swapMb) else ""
            Text(
                stringResource(R.string.physical_memory, memory.totalMb, swap),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.surfaceSunken),
            ) {
                segments.forEach { (amount, color) ->
                    if (amount > 0) {
                        Spacer(
                            Modifier
                                .weight(amount.toFloat())
                                .fillMaxHeight()
                                .background(color),
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                labels.forEach { (label, value, color) ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            Modifier
                                .padding(top = 4.dp)
                                .size(8.dp)
                                .background(color, RoundedCornerShape(2.5.dp)),
                        )
                        Column {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Text(value, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        }
                    }
                }
            }
            if (gameMb != null && gameMb > game) {
                Text(
                    stringResource(R.string.heap_over_budget, gameMb - game),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.warning,
                )
            }
        }
    }
}

private data class DropdownOption(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val isError: Boolean = false,
)

@Composable
private fun ComponentPicker(
    modifier: Modifier,
    title: String,
    selectedId: String?,
    autoLabel: String,
    statusText: String?,
    missingLabel: String,
    options: List<DropdownOption>,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = AnmicanTheme.colors
    val current = options.firstOrNull { it.id == selectedId }
    val missing = selectedId != null && current == null
    val value = if (selectedId == null) autoLabel else current?.title ?: missingLabel
    Box(modifier) {
        AnmicanTactileCard(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            weight = PressWeight.Card,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        value,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (missing) colors.danger else colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!missing && statusText != null) {
                        Text(
                            statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.danger,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    painterResource(R.drawable.ic_down),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.textTertiary,
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 280.dp),
        ) {
            DropdownMenuItem(
                text = { Text(autoLabel, color = colors.textPrimary) },
                trailingIcon = if (selectedId == null) {
                    {
                        Icon(
                            painterResource(R.drawable.ic_check),
                            stringResource(R.string.selected_component),
                            tint = colors.accent,
                        )
                    }
                } else null,
                onClick = { expanded = false; onSelect(null) },
            )
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(option.title, color = colors.textPrimary)
                            option.subtitle?.let { subtitle ->
                                Text(
                                    subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (option.isError) colors.danger else colors.textSecondary,
                                )
                            }
                        }
                    },
                    trailingIcon = if (option.id == selectedId) {
                        {
                            Icon(
                                painterResource(R.drawable.ic_check),
                                stringResource(R.string.selected_component),
                                tint = colors.accent,
                            )
                        }
                    } else null,
                    onClick = { expanded = false; onSelect(option.id) },
                )
            }
        }
    }
}
