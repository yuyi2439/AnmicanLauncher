/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.settings

import android.app.Application
import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.anmican.launcher.BuildConfig
import org.anmican.launcher.LauncherUpdates
import org.anmican.launcher.R
import org.anmican.launcher.components.jre.JreComponentManager
import org.anmican.launcher.components.layout.ControlLayoutManager
import org.anmican.launcher.components.natives.NativeComponentManager
import org.anmican.launcher.components.vulkan.VulkanComponentManager
import org.anmican.launcher.settings.RuntimeGameSettings
import org.anmican.launcher.settings.Settings
import org.anmican.launcher.settings.SettingsData
import org.anmican.launcher.ui.LauncherViewModel
import org.anmican.launcher.ui.PageHeader
import org.anmican.launcher.ui.Panel
import org.anmican.launcher.ui.RefreshIconButton
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.components.AnmicanCard
import org.anmican.launcher.ui.components.AnmicanIconButton
import org.anmican.launcher.ui.components.AnmicanTextButton
import org.anmican.launcher.ui.components.HorizontalSlidingSelector
import org.anmican.launcher.ui.components.VerticalSlidingSelector
import org.anmican.launcher.ui.resetLauncherGuide
import org.anmican.launcher.ui.theme.AnmicanTheme
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TextField

internal enum class SettingsCategory(@StringRes val titleRes: Int) {
    Game(R.string.global_game_settings),
    Controls(R.string.control_layouts),
    Java(R.string.java_runtime),
    Vulkan(R.string.vulkan_drivers),
    Natives(R.string.native_libraries),
    Settings(R.string.launcher_settings),
    About(R.string.about),
}

@Composable
internal fun SettingsPage(
    initial: SettingsCategory,
    vm: LauncherViewModel,
    calibrate: () -> Unit,
) {
    var category by rememberSaveable(initial) { mutableStateOf(initial) }
    val state = rememberSaveableStateHolder()
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    val app = LocalContext.current.applicationContext as Application
    val jreState by remember(app) { JreComponentManager.get(app) }.state.collectAsState()
    val vulkanState by remember(app) { VulkanComponentManager.get(app) }.state.collectAsState()
    val layoutManager = remember(app) { ControlLayoutManager.get(app) }
    val layoutState by layoutManager.state.collectAsState()
    val nativeState by remember(app) { NativeComponentManager.get(app) }.state.collectAsState()
    val natives = remember { NativePageActions() }
    val importJre = rememberJreImporter(vm, jreState.busy)
    val importVulkan = rememberVulkanImporter(vm)
    val importControlLayout = rememberControlLayoutImporter(layoutManager)

    val categories = SettingsCategory.entries
    val selectedIndex = categories.indexOf(category)
    val hasComponentActions = category in listOf(
        SettingsCategory.Java,
        SettingsCategory.Vulkan,
        SettingsCategory.Controls,
        SettingsCategory.Natives,
    )

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PageHeader(true, 160) { roomy ->
            Text(
                stringResource(R.string.settings),
                style = type.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
            )
            Text(
                "·  ${stringResource(category.titleRes)}",
                modifier = Modifier.weight(1f),
                style = type.bodySmall,
                color = colors.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (hasComponentActions) {
                val busy = when (category) {
                    SettingsCategory.Natives -> nativeState.busy
                    SettingsCategory.Java -> jreState.busy
                    SettingsCategory.Vulkan -> vulkanState.busy
                    SettingsCategory.Controls -> layoutState.busy
                    else -> false
                }
                val loaded = when (category) {
                    SettingsCategory.Java -> jreState.loaded
                    SettingsCategory.Vulkan -> vulkanState.loaded
                    SettingsCategory.Controls -> layoutState.loaded
                    else -> true
                }
                val onImport = when (category) {
                    SettingsCategory.Natives -> natives::importZip
                    SettingsCategory.Java -> importJre
                    SettingsCategory.Vulkan -> importVulkan
                    SettingsCategory.Controls -> importControlLayout
                    else -> ({})
                }
                if (category == SettingsCategory.Controls) {
                    RefreshIconButton(
                        refreshing = busy,
                        onClick = layoutManager::refresh,
                        contentDescription = stringResource(R.string.refresh_file_status),
                        enabled = !busy,
                        tonal = true,
                    )
                }
                if (category == SettingsCategory.Natives) {
                    val label = stringResource(R.string.download_jna)
                    if (roomy) {
                        AnmicanButton(
                            onClick = natives::downloadJna,
                            enabled = !busy,
                            primary = false,
                            minHeight = 34.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Icon(painterResource(R.drawable.ic_download_mod), null, Modifier.size(16.dp))
                            Text(label, style = type.labelLarge, maxLines = 1)
                        }
                    } else {
                        AnmicanIconButton(onClick = natives::downloadJna, enabled = !busy, tonal = true, size = 34.dp) {
                            Icon(painterResource(R.drawable.ic_download_mod), label, Modifier.size(17.dp))
                        }
                    }
                }
                if (roomy) {
                    AnmicanButton(
                        onClick = onImport,
                        enabled = loaded && !busy,
                        minHeight = 34.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_import), null, Modifier.size(16.dp))
                        Text(stringResource(R.string.import_label), style = type.labelLarge, maxLines = 1)
                    }
                } else {
                    AnmicanIconButton(
                        onClick = onImport,
                        enabled = loaded && !busy,
                        tonal = true,
                        size = 34.dp,
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                        border = null,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_import),
                            stringResource(R.string.import_label),
                            Modifier.size(17.dp),
                        )
                    }
                }
            }
        }

        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val wide = maxWidth >= 560.dp * scale
            val slideSpring = remember { spring<IntOffset>(dampingRatio = 0.88f, stiffness = 480f) }

            val bodyContent: @Composable (Modifier) -> Unit = { mod ->
                AnimatedContent(
                    targetState = category,
                    modifier = mod,
                    transitionSpec = {
                        val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                        (slideInVertically(slideSpring) { (it * 0.05f * dir).toInt() } + fadeIn(tween(170))) togetherWith
                            (slideOutVertically(slideSpring) { (-it * 0.03f * dir).toInt() } + fadeOut(tween(110)))
                    },
                    label = "settingsCategoryBody",
                ) { activeCategory ->
                    SettingsCategoryBody(state, activeCategory, vm, layoutManager, natives, calibrate)
                }
            }

            if (wide) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AnmicanCard(
                        modifier = Modifier
                            .width(164.dp * scale)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(6.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            VerticalSlidingSelector(
                                items = categories,
                                selectedIndex = selectedIndex,
                                onSelect = { _, item -> category = item },
                                indicatorColor = colors.indicatorSurface,
                                indicatorBorderColor = colors.accent.copy(alpha = 0.20f),
                                activeContentColor = colors.accent,
                                inactiveContentColor = colors.textSecondary,
                                cornerRadius = 12.dp,
                                spacing = 3.dp,
                                showAccentBar = true,
                            ) { item, isSelected ->
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 42.dp)
                                        .padding(start = 14.dp, end = 10.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        stringResource(item.titleRes),
                                        style = type.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    bodyContent(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        HorizontalSlidingSelector(
                            items = categories,
                            selectedIndex = selectedIndex,
                            onSelect = { _, item -> category = item },
                            itemHeight = 32.dp,
                        ) { item, _ ->
                            Text(
                                stringResource(item.titleRes),
                                style = type.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }
                    bodyContent(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryBody(
    state: SaveableStateHolder,
    category: SettingsCategory,
    vm: LauncherViewModel,
    layoutManager: ControlLayoutManager,
    natives: NativePageActions,
    calibrate: () -> Unit,
) {
    state.SaveableStateProvider(category) {
        when (category) {
            SettingsCategory.Game -> DefaultGameSettingsPage(calibrate)
            SettingsCategory.Controls -> ControlLayoutManagementPage(layoutManager)
            SettingsCategory.Java -> JreManagementPage(vm)
            SettingsCategory.Vulkan -> VulkanManagementPage(vm)
            SettingsCategory.Natives -> NativePackagesPage(natives)
            SettingsCategory.Settings -> LauncherSettingsSection()
            SettingsCategory.About -> AboutSettings()
        }
    }
}

@Composable
private fun AboutSettings() {
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val scope = LocalLifecycleOwner.current.lifecycleScope
        Panel {
            val runtimeState by RuntimeGameSettings.data.collectAsState(initial = null)
            val guideContext = LocalContext.current
            Text(
                stringResource(R.string.quick_start_and_troubleshooting),
                style = type.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                buildString {
                    appendLine(stringResource(R.string.quick_start_accounts))
                    appendLine(stringResource(R.string.quick_start_environment))
                    appendLine(stringResource(R.string.quick_start_touch))
                    append(stringResource(R.string.quick_start_logs))
                },
                style = type.bodySmall,
                color = colors.textSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnmicanButton(
                    onClick = { resetLauncherGuide(guideContext) },
                    primary = false,
                    minHeight = 34.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(stringResource(R.string.reset_launcher_guide), style = type.labelLarge)
                }
                val alreadyReset = runtimeState?.let {
                    !it.menuOnboardingDone && !it.gameplayOnboardingDone && !it.inventoryExitHintShown
                } == true
                AnmicanButton(
                    enabled = runtimeState != null && !alreadyReset,
                    primary = false,
                    minHeight = 34.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    onClick = {
                        scope.launch {
                            RuntimeGameSettings.updateData {
                                it.copy(
                                    menuOnboardingDone = false,
                                    gameplayOnboardingDone = false,
                                    inventoryExitHintShown = false,
                                )
                            }
                        }
                    },
                ) {
                    Text(
                        stringResource(if (alreadyReset) R.string.tutorial_reset else R.string.reset_touch_tutorial),
                        style = type.labelLarge,
                    )
                }
            }
        }
        Panel {
            Text(
                stringResource(R.string.about_launcher),
                style = type.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                stringResource(R.string.minecraft_disclaimer),
                style = type.bodySmall,
                color = colors.textSecondary,
            )
            HorizontalDivider(color = colors.border)
            val handler = LocalUriHandler.current
            val context = LocalContext.current
            Text(stringResource(R.string.bmclapi_credit), style = type.bodyMedium, color = colors.textPrimary)
            AnmicanTextButton(onClick = {
                try {
                    handler.openUri("https://bmclapidoc.bangbang93.com/")
                } catch (_: IllegalArgumentException) {
                    android.widget.Toast.makeText(context, R.string.bmclapi_link_failed, android.widget.Toast.LENGTH_SHORT).show()
                }
            }) { Text(stringResource(R.string.bmclapi_terms)) }
            HorizontalDivider(color = colors.border)
            LauncherUpdateButton()
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun LauncherUpdateButton() {
    val colors = AnmicanTheme.colors
    val scope = rememberCoroutineScope()
    val handler = LocalUriHandler.current
    var checking by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Int?>(null) }
    val displayVersion = when (BuildConfig.BUILD_TYPE) {
        "dev" -> "${BuildConfig.VERSION_NAME} (Dev)"
        "debug" -> "${BuildConfig.VERSION_NAME} (Debug)"
        else -> BuildConfig.VERSION_NAME
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(R.string.launcher_version, displayVersion),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
        )
        AnmicanButton(
            enabled = !checking,
            primary = false,
            minHeight = 34.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            onClick = {
                checking = true
                status = null
                scope.launch {
                    try {
                        val url = LauncherUpdates.check(BuildConfig.VERSION_NAME)
                        if (url == null) {
                            status = R.string.launcher_up_to_date
                        } else {
                            try {
                                handler.openUri(url)
                            } catch (_: IllegalArgumentException) {
                                status = R.string.release_open_failed
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        status = R.string.update_check_failed
                    } finally {
                        checking = false
                    }
                }
            },
        ) {
            Text(
                stringResource(if (checking) R.string.checking_updates else R.string.check_updates),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
    status?.let {
        Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}

@Composable
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun LauncherLanguageSettings() {
    val manager = LocalContext.current.getSystemService(LocaleManager::class.java) ?: return
    var selected by remember(manager) { mutableStateOf(manager.applicationLocales.get(0)?.language.orEmpty()) }
    val options = listOf(
        "" to stringResource(R.string.follow_system),
        "en" to "English",
        "zh-CN" to "简体中文",
    )
    val selectedIdx = options.indexOfFirst { selected == it.first.substringBefore('-') }.coerceAtLeast(0)
    Panel {
        Text(
            stringResource(R.string.launcher_language),
            style = MaterialTheme.typography.titleMedium,
            color = AnmicanTheme.colors.textPrimary,
        )
        HorizontalSlidingSelector(
            items = options,
            selectedIndex = selectedIdx,
            onSelect = { _, (tag, _) ->
                manager.applicationLocales = LocaleList.forLanguageTags(tag)
                selected = tag.substringBefore('-')
            },
            itemHeight = 32.dp,
        ) { (_, label), _ ->
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun LanguageSettings() {
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    Panel {
        val scope = LocalLifecycleOwner.current.lifecycleScope
        val saved = loadedSettings() ?: return@Panel
        var draft by rememberSaveable { mutableStateOf<String?>(null) }
        Text(
            stringResource(R.string.fill_in_game_options),
            style = type.titleMedium,
            color = colors.textPrimary,
        )
        Text(
            stringResource(R.string.fill_game_options_hint),
            style = type.bodySmall,
            color = colors.textSecondary,
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.game_language),
                Modifier.weight(1f),
                style = type.titleSmall,
                color = colors.textPrimary,
            )
            Switch(saved.version.autoFillLanguage, { enabled ->
                scope.launch {
                    Settings.updateData {
                        it.copy(version = it.version.copy(autoFillLanguage = enabled))
                    }
                }
            })
        }
        if (saved.version.autoFillLanguage) {
            val valid = runCatching {
                org.anmican.launcher.version.GameOptions.language(
                    draft ?: saved.version.defaultGameLanguage
                )
            }.isSuccess
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextField(
                    value = draft ?: saved.version.defaultGameLanguage,
                    onValueChange = { draft = it },
                    trailingIcon = {
                        draft?.let { language ->
                            AnmicanTextButton(
                                enabled = valid,
                                onClick = {
                                    scope.launch {
                                        Settings.updateData {
                                            it.copy(version = it.version.copy(defaultGameLanguage = language))
                                        }
                                    }
                                    draft = null
                                },
                            ) { Text(stringResource(R.string.save)) }
                        }
                    },
                    label = stringResource(R.string.game_language_code),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    if (valid) stringResource(R.string.language_code_hint)
                    else stringResource(R.string.invalid_language_characters),
                    style = type.bodySmall,
                    color = if (valid) colors.textSecondary else colors.danger,
                )
            }
        }
        HorizontalDivider(color = colors.border)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.enable_fullscreen),
                Modifier.weight(1f),
                style = type.titleSmall,
                color = colors.textPrimary,
            )
            Switch(saved.version.autoFillFullscreen, { enabled ->
                scope.launch {
                    Settings.updateData {
                        it.copy(version = it.version.copy(autoFillFullscreen = enabled))
                    }
                }
            })
        }
    }
}

@Composable
private fun loadedSettings(): SettingsData? {
    val saved by Settings.data.collectAsStateWithLifecycle(initialValue = null)
    if (saved == null) Text(
        stringResource(R.string.loading_settings),
        style = MaterialTheme.typography.bodySmall,
        color = AnmicanTheme.colors.textSecondary,
    )
    return saved
}

@Composable
internal fun LauncherSettingsSection() {
    val scope = LocalLifecycleOwner.current.lifecycleScope
    val state = loadedSettings() ?: return
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    val download = state.download

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            LauncherLanguageSettings()
        }
        Panel {
            Text(
                stringResource(R.string.download_network),
                style = type.titleMedium,
                color = colors.textPrimary,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(R.string.warn_on_metered_network),
                        style = type.titleSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        stringResource(R.string.warn_on_metered_network_hint),
                        style = type.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Switch(
                    checked = download.warnOnMeteredNetwork,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            Settings.updateData {
                                it.copy(download = it.download.copy(warnOnMeteredNetwork = enabled))
                            }
                        }
                    },
                )
            }
        }
        LanguageSettings()
        Spacer(Modifier.height(4.dp))
    }
}
