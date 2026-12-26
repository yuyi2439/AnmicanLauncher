/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.versions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.anmican.launcher.R
import org.anmican.launcher.ui.LocalNavigator
import org.anmican.launcher.ui.PageHeader
import org.anmican.launcher.ui.RefreshIconButton
import org.anmican.launcher.ui.SceneAlertDialog
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.components.AnmicanCard
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.components.AnmicanTextButton
import org.anmican.launcher.ui.components.HorizontalSlidingSelector
import org.anmican.launcher.ui.components.PressWeight
import org.anmican.launcher.ui.components.tactilePress
import org.anmican.launcher.ui.tasks.rememberTaskOrigin
import org.anmican.launcher.ui.tasks.taskOrigin
import org.anmican.launcher.ui.theme.AnmicanTheme
import org.anmican.launcher.version.GameInstance
import org.anmican.launcher.version.InstanceDirectorySnapshot
import org.anmican.launcher.version.loader.ModLoaders
import org.anmican.launcher.version.messageRes
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.TextField
import org.anmican.launcher.ui.components.SquircleShape

@Composable
internal fun InstallVersionPage(
    directory: InstanceDirectorySnapshot,
    snapshotReady: Boolean,
    vm: VersionInstallViewModel = viewModel(),
) {
    var showPacks by rememberSaveable { mutableStateOf(false) }
    val tabs = listOf("Minecraft", stringResource(R.string.pack_title))

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PageHeader(true, 260) {
            HorizontalSlidingSelector(
                items = tabs,
                selectedIndex = if (showPacks) 1 else 0,
                onSelect = { idx, _ -> showPacks = idx == 1 },
                itemHeight = 32.dp,
            ) { label, _ ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.weight(1f))
            ImportPackButton(directory, snapshotReady)
        }
        AnimatedContent(
            targetState = showPacks,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(110)) },
            label = "install-tab",
        ) { packs ->
            if (packs) PackBrowser(directory, snapshotReady)
            else MinecraftInstall(directory, snapshotReady, vm)
        }
    }
}

@Composable
private fun MinecraftInstall(
    directory: InstanceDirectorySnapshot,
    snapshotReady: Boolean,
    vm: VersionInstallViewModel,
) {
    val navigator = LocalNavigator.current
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    val installOrigin = rememberTaskOrigin()
    val state by vm.state.collectAsState()
    val nameError = when {
        !snapshotReady -> R.string.reading_existing_version_names
        else -> GameInstance.validateName(state.instanceName)?.messageRes()
            ?: R.string.name_already_in_use.takeIf { directory.isNameOccupied(state.instanceName) }
    }
    var showLog by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val contentWidth = maxOf(maxWidth, 540.dp)
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .width(contentWidth)
                .fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            InstallPane(Modifier.weight(1f)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    InstallHeading(1, stringResource(R.string.install_game_step), Modifier.weight(1f))
                    RefreshIconButton(
                        refreshing = state.loadingVersions,
                        onClick = vm::refreshVersions,
                        contentDescription = stringResource(R.string.refresh_versions),
                        enabled = !state.versionBusy,
                        tonal = true,
                    )
                }
                if (state.versions.isNotEmpty()) {
                    GameVersionPicker(state, vm)
                } else if (!state.versionBusy && state.formError == null) {
                    Text(
                        stringResource(R.string.no_versions_hint),
                        style = type.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            InstallPane(Modifier.weight(0.95f)) {
                InstallHeading(2, stringResource(R.string.install_loader))
                LoaderPicker(state, vm)
            }
            InstallPane(Modifier.weight(1.1f)) {
                InstallHeading(3, stringResource(R.string.install_summary))
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    state.installTarget?.let { target ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            VersionIcon(state.loader?.displayName, 28.dp)
                            Column {
                                Text(
                                    target.id.orEmpty(),
                                    style = type.titleSmall,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    listOfNotNull(
                                        state.loader?.displayName ?: stringResource(R.string.vanilla),
                                        state.loaderBuild?.version,
                                    ).joinToString(" · "),
                                    style = type.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                        TextField(
                            value = state.instanceName,
                            onValueChange = vm::setInstanceName,
                            label = stringResource(R.string.instance_name),
                            singleLine = true,
                            enabled = !state.versionBusy,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (nameError != null) {
                            Text(
                                stringResource(nameError),
                                style = type.bodySmall,
                                color = if (snapshotReady) colors.danger else colors.textSecondary,
                            )
                        }
                    }
                    if (state.loadingVersions && state.versions.isEmpty()) {
                        Text(
                            stringResource(R.string.loading_version_manifest),
                            style = type.bodySmall,
                            color = colors.textSecondary,
                        )
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    } else {
                        state.formError?.let {
                            Text(
                                it,
                                color = colors.danger,
                                maxLines = 2,
                                style = type.bodySmall,
                            )
                        }
                    }
                    if (state.log.isNotEmpty()) {
                        AnmicanTextButton(onClick = { showLog = true }) {
                            Text(stringResource(R.string.version_lookup_log))
                        }
                    }
                }
                AnmicanButton(
                    onClick = {
                        installOrigin.capture()
                        if (vm.install()) navigator.dismissForTask()
                    },
                    enabled = state.canInstall && nameError == null,
                    minHeight = 44.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .taskOrigin(installOrigin),
                ) {
                    Text(stringResource(R.string.install_this_version), style = type.labelLarge)
                }
            }
        }
    }

    if (showLog) SceneAlertDialog(
        onDismissRequest = { showLog = false },
        title = { Text(stringResource(R.string.version_lookup_log)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 260.dp)) {
                items(state.log) {
                    Text(it, style = type.bodySmall, color = colors.textSecondary)
                }
            }
        },
        confirmButton = {
            AnmicanButton(onClick = { showLog = false }, primary = false) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@Composable
private fun InstallPane(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    AnmicanCard(
        modifier = modifier.fillMaxHeight(),
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
private fun InstallHeading(step: Int, title: String, modifier: Modifier = Modifier) {
    val colors = AnmicanTheme.colors
    Row(
        modifier.heightIn(min = 38.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(SquircleShape(8.dp))
                .background(colors.accentSoft)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(
                step.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onAccentSoft,
            )
        }
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
    }
}

@Composable
private fun GameVersionPicker(state: VersionInstallUiState, vm: VersionInstallViewModel) {
    val channels = remember(state.versions) {
        VersionChannel.entries.associateWith { it.versionsIn(state.versions) }
    }
    val target = state.installTarget ?: return
    val channel = VersionChannel.entries.firstOrNull { it.type == target.type } ?: return
    val versions = channels.getValue(channel)
    val channelList = VersionChannel.entries

    HorizontalSlidingSelector(
        items = channelList,
        selectedIndex = channelList.indexOf(channel).coerceAtLeast(0),
        onSelect = { _, option ->
            val entries = channels.getValue(option)
            if (option != channel && entries.isNotEmpty() && !state.versionBusy) {
                vm.selectInstallTarget(entries.first())
            }
        },
        enabled = !state.versionBusy,
        fillWidth = true,
        itemHeight = 32.dp,
    ) { option, _ ->
        val title = when (option) {
            VersionChannel.RELEASE -> R.string.install_releases
            VersionChannel.SNAPSHOT -> R.string.install_snapshots
        }
        Text(stringResource(title), style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }

    key(channel) {
        InstallChoiceList(
            entries = versions,
            selected = target,
            enabled = !state.versionBusy,
            label = { it.id.orEmpty() },
            detail = { it.releaseTime.orEmpty().substringBefore('T') },
            onSelect = vm::selectInstallTarget,
        )
    }
}

@Composable
private fun LoaderPicker(state: VersionInstallUiState, vm: VersionInstallViewModel) {
    val colors = AnmicanTheme.colors
    val loader = state.loader
    val enabled = !state.versionBusy && state.installTarget != null
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (loader == null || choosing) {
        LazyColumn(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(listOf(null) + ModLoaders.adapters) { option ->
                val selected = loader == option
                val bg by animateColorAsState(
                    if (selected) colors.surfaceSelected else Color.Transparent,
                    tween(140),
                    label = "loaderRowBg",
                )
                val src = remember(option?.id) { MutableInteractionSource() }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .tactilePress(src, weight = PressWeight.Card, enabled = enabled)
                        .clip(AnmicanShapes.Small)
                        .background(bg)
                        .clickable(
                            interactionSource = src,
                            indication = LocalIndication.current,
                            enabled = enabled,
                        ) {
                            vm.selectLoader(option)
                            choosing = false
                        }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VersionIcon(option?.displayName, 24.dp)
                    Text(
                        option?.displayName ?: stringResource(R.string.vanilla),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) colors.accent else colors.textPrimary,
                    )
                    RadioButton(selected = selected, onClick = null, enabled = enabled)
                }
            }
        }
    } else {
        val src = remember { MutableInteractionSource() }
        Row(
            Modifier
                .fillMaxWidth()
                .tactilePress(src, weight = PressWeight.Medium, enabled = enabled)
                .clip(AnmicanShapes.Small)
                .background(colors.accentSoft)
                .clickable(
                    interactionSource = src,
                    indication = LocalIndication.current,
                    enabled = enabled,
                ) { choosing = true }
                .heightIn(min = 42.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VersionIcon(loader.displayName, 20.dp)
            Text(
                loader.displayName,
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onAccentSoft,
            )
            Icon(
                painterResource(R.drawable.ic_down),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.onAccentSoft,
            )
        }
        key(state.installTarget?.id, loader.id) { LoaderBuildPicker(state, vm) }
    }
}

@Composable
private fun <T> InstallChoiceList(
    entries: List<T>,
    selected: T?,
    enabled: Boolean,
    label: (T) -> String,
    detail: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    val colors = AnmicanTheme.colors
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = entries.indexOf(selected).coerceAtLeast(0))
    LazyColumn(
        Modifier.fillMaxWidth(),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        items(entries) { entry ->
            val checked = selected == entry
            val bg by animateColorAsState(
                if (checked) colors.surfaceSelected else Color.Transparent,
                tween(140),
                label = "choiceBg",
            )
            val src = remember(entry) { MutableInteractionSource() }
            Row(
                Modifier
                    .fillMaxWidth()
                    .tactilePress(src, weight = PressWeight.Card, enabled = enabled)
                    .clip(AnmicanShapes.Small)
                    .background(bg)
                    .selectable(
                        selected = checked,
                        interactionSource = src,
                        indication = LocalIndication.current,
                        enabled = enabled,
                        role = Role.RadioButton,
                    ) { onSelect(entry) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        label(entry),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (checked) colors.accent else colors.textPrimary,
                    )
                    Text(
                        detail(entry),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                RadioButton(selected = checked, onClick = null, enabled = enabled)
            }
        }
    }
}

@Composable
private fun LoaderBuildPicker(state: VersionInstallUiState, vm: VersionInstallViewModel) {
    val colors = AnmicanTheme.colors
    when (val catalogue = state.loaderCatalogue) {
        LoaderCatalogue.Loading -> {
            Text(
                stringResource(R.string.loading_versions, state.loader?.displayName.orEmpty()),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        is LoaderCatalogue.Failed -> Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(
                stringResource(R.string.failed_to_load_versions, state.loader?.displayName.orEmpty(), catalogue.message),
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
            )
            AnmicanTextButton(onClick = vm::refreshLoader, enabled = !state.versionBusy) {
                Text(stringResource(R.string.retry))
            }
        }
        is LoaderCatalogue.Available -> if (catalogue.builds.isEmpty()) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.no_loader_for_this_minecraft_version, state.loader?.displayName.orEmpty()),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                AnmicanTextButton(onClick = vm::refreshLoader, enabled = !state.versionBusy) {
                    Text(stringResource(R.string.refresh_loaders))
                }
            }
        } else {
            InstallChoiceList(
                entries = catalogue.builds,
                selected = state.loaderBuild,
                enabled = !state.versionBusy,
                label = { it.version },
                detail = { stringResource(if (it.stable) R.string.stable else R.string.preview) },
                onSelect = vm::selectLoaderBuild,
            )
        }
        null -> Unit
    }
}
