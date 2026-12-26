/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.versions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.anmican.launcher.ui.userMessage
import org.anmican.launcher.AnmicanApplication
import org.anmican.launcher.R
import org.anmican.launcher.settings.InstanceSettingsData
import org.anmican.launcher.ui.LauncherUiState
import org.anmican.launcher.ui.LauncherViewModel
import org.anmican.launcher.ui.LocalNavigator
import org.anmican.launcher.ui.PageHeader
import org.anmican.launcher.ui.Panel
import org.anmican.launcher.ui.RefreshIconButton
import org.anmican.launcher.ui.SceneAlertDialog
import org.anmican.launcher.ui.SceneDropdownMenu
import org.anmican.launcher.ui.Skeleton
import org.anmican.launcher.ui.UiSection
import org.anmican.launcher.ui.components.AnmicanBadge
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.components.AnmicanIconButton
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.components.AnmicanTactileCard
import org.anmican.launcher.ui.components.AnmicanTextButton
import org.anmican.launcher.ui.components.PressWeight
import org.anmican.launcher.ui.components.tactilePress
import org.anmican.launcher.ui.home.subtitle
import org.anmican.launcher.ui.landscape.Landscape
import org.anmican.launcher.ui.landscape.LocalOpenLandscapeEditor
import org.anmican.launcher.ui.landscape.rememberLandscapeImage
import org.anmican.launcher.ui.tasks.rememberTaskOrigin
import org.anmican.launcher.ui.tasks.taskOrigin
import org.anmican.launcher.ui.theme.AnmicanTheme
import org.anmican.launcher.version.GameInstance
import org.anmican.launcher.version.messageRes
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TextField
import org.anmican.launcher.ui.components.SquircleShape

private const val TOUCH_CONTROLLER_ID = "U7KwGAnT"

internal fun versionColumns(widthDp: Float, fontScale: Float): Int =
    if (widthDp >= 2 * (104 + 208 * fontScale.coerceAtLeast(1f)) + 10) 2 else 1

@Composable
internal fun VersionsPage(
    state: LauncherUiState,
    vm: LauncherViewModel,
    installationVm: VersionInstallViewModel,
    initialSelectedId: String? = null,
) {
    val navigator = LocalNavigator.current
    val installation by installationVm.state.collectAsState()
    val edit = LocalOpenLandscapeEditor.current
    val haptics = LocalHapticFeedback.current
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    val repairOrigin = rememberTaskOrigin()
    val onInstall = { navigator.open(VersionRoute.Install) }
    val query = rememberTextFieldState()
    val visible = if (state.installedVersions.size <= 3) {
        state.installedVersions
    } else {
        state.installedVersions.filter { it.id.contains(query.text.trim(), ignoreCase = true) }
    }

    var focusedId by rememberSaveable(initialSelectedId) {
        mutableStateOf(initialSelectedId ?: state.launchVersionId ?: state.installedVersions.firstOrNull()?.id)
    }
    val selectedVersion = state.installedVersions.firstOrNull { it.id == focusedId }
        ?: state.installedVersions.firstOrNull { it.id == state.launchVersionId }
        ?: state.installedVersions.firstOrNull()

    var showRename by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    var showExport by rememberSaveable { mutableStateOf(false) }
    var more by rememberSaveable { mutableStateOf(false) }
    var editedName by rememberSaveable { mutableStateOf("") }
    val activeTarget = selectedVersion
    val activeName = activeTarget?.id.orEmpty()
    val nameError = GameInstance.validateName(editedName)?.messageRes()
        ?: R.string.name_already_in_use.takeIf {
            editedName != activeName && state.versionDirectory.isNameOccupied(editedName)
        }
    val dialogCanModify = activeTarget != null &&
        !state.busy && !installation.isBusy(activeName) && !state.scanningInstalled

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PageHeader(true, 224) { roomy ->
            val enabled = !state.busy && !state.scanningInstalled
            Text(
                stringResource(R.string.versions),
                style = type.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
            )
            if (state.installedVersionsReady) {
                AnmicanBadge(text = state.installedVersions.size.toString())
            } else {
                Skeleton(Modifier.width(26.dp).height(18.dp), SquircleShape(6.dp))
            }
            if (roomy && state.installedVersions.size > 3) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(AnmicanShapes.Small)
                        .background(colors.surface)
                        .border(0.75.dp, colors.border, AnmicanShapes.Small)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_search_mod),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.textTertiary,
                    )
                    BasicTextField(
                        state = query,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        modifier = Modifier.weight(1f),
                        textStyle = type.bodyMedium.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        decorator = { field ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (query.text.isEmpty()) {
                                    Text(
                                        stringResource(R.string.instance_name),
                                        style = type.bodySmall,
                                        color = colors.textTertiary,
                                        maxLines = 1,
                                    )
                                }
                                field()
                            }
                        },
                    )
                }
            } else {
                Box(Modifier.weight(1f))
            }
            RefreshIconButton(
                refreshing = state.scanningInstalled,
                onClick = vm::refreshInstalledVersions,
                contentDescription = stringResource(R.string.refresh_local_versions),
                enabled = enabled,
                tonal = true,
            )
            ImportPackButton(
                directory = state.versionDirectory,
                snapshotReady = state.installedVersionsReady,
                enabled = enabled,
            )
            if (roomy) {
                AnmicanButton(
                    onClick = onInstall,
                    enabled = enabled,
                    minHeight = 36.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(stringResource(R.string.install_game), style = type.labelLarge, maxLines = 1)
                }
            } else {
                AnmicanIconButton(
                    onClick = onInstall,
                    enabled = enabled,
                    tonal = true,
                    size = 36.dp,
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                    border = null,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.install_game),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (state.installedVersionsReady && state.installedVersions.isEmpty()) {
            UiSection(
                stringResource(R.string.no_game_versions_yet),
                stringResource(R.string.first_install_hint),
            ) {
                Text(
                    stringResource(R.string.version_isolation_hint),
                    style = type.bodyMedium,
                    color = colors.textSecondary,
                )
            }
            return@Column
        }

        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(0.40f)
                    .fillMaxHeight()
                    .selectableGroup(),
                contentPadding = PaddingValues(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!state.installedVersionsReady) {
                    items(4) {
                        Skeleton(
                            Modifier
                                .fillMaxWidth()
                                .height(68.dp),
                            shape = AnmicanShapes.Control,
                        )
                    }
                }
                items(visible, key = { it.id }) { version ->
                    val isFocused = selectedVersion?.id == version.id
                    val isActive = state.launchVersionId == version.id
                    val canSelect = version.launchable && !state.busy && !state.scanningInstalled &&
                        !installation.isBusy(version.id)
                    VersionListCard(
                        version = version,
                        focused = isFocused,
                        active = isActive,
                        onClick = {
                            if (!isFocused) {
                                focusedId = version.id
                            } else if (!isActive && canSelect) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                vm.selectInstalled(version.id)
                            }
                        },
                    )
                }
            }

            AnimatedContent(
                targetState = selectedVersion?.id,
                modifier = Modifier
                    .weight(0.60f)
                    .fillMaxHeight(),
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.97f,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 520f),
                    )) togetherWith fadeOut(tween(120))
                },
                label = "version-detail",
            ) { targetId ->
                val target = state.installedVersions.firstOrNull { it.id == targetId }
                if (target == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (!state.installedVersionsReady) {
                            Skeleton(Modifier.fillMaxSize(), shape = AnmicanShapes.Card)
                        }
                    }
                    return@AnimatedContent
                }
                val name = target.id
                val isActive = state.launchVersionId == name
                val operating = installation.isBusy(name)
                val canModify = !state.busy && !operating && !state.scanningInstalled
                val canSetActive = !isActive && target.launchable && canModify
                val editLabel = stringResource(R.string.landscape_edit)
                val issue = target.configurationError?.userMessage(R.string.cannot_read_version_json)
                    ?: target.unsupportedReason

                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(116.dp)
                            .clip(AnmicanShapes.Card)
                            .combinedClickable(
                                enabled = canModify && edit != null,
                                onClickLabel = null,
                                onClick = {},
                                onLongClickLabel = editLabel,
                                hapticFeedbackEnabled = false,
                                onLongClick = if (canModify && edit != null) ({
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val _ = edit(target)
                                }) else null,
                            ),
                    ) {
                        Landscape(target.id, rememberLandscapeImage(target), Modifier.fillMaxSize())
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.08f),
                                        0.45f to Color.Black.copy(alpha = 0.22f),
                                        1f to Color.Black.copy(alpha = 0.72f),
                                    ),
                                ),
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isActive) {
                                Row(
                                    modifier = Modifier
                                        .clip(SquircleShape(10.dp))
                                        .background(colors.accent.copy(alpha = 0.90f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_check),
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = colors.onAccent,
                                    )
                                    Text(
                                        stringResource(R.string.selected_version),
                                        style = type.labelSmall,
                                        color = colors.onAccent,
                                    )
                                }
                            } else if (canSetActive) {
                                val setSrc = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .tactilePress(setSrc, weight = PressWeight.Light)
                                        .clip(SquircleShape(10.dp))
                                        .background(Color.Black.copy(alpha = 0.40f))
                                        .clickable(
                                            interactionSource = setSrc,
                                            indication = LocalIndication.current,
                                        ) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            vm.selectInstalled(target.id)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        stringResource(R.string.set_as_active_version),
                                        style = type.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                            Box {
                                val moreSrc = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .tactilePress(moreSrc, weight = PressWeight.Light)
                                        .size(32.dp)
                                        .clip(SquircleShape(10.dp))
                                        .background(Color.Black.copy(alpha = 0.36f))
                                        .clickable(
                                            interactionSource = moreSrc,
                                            indication = LocalIndication.current,
                                        ) { more = true }
                                        .taskOrigin(repairOrigin),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_more_vert),
                                        contentDescription = stringResource(R.string.more_actions),
                                        modifier = Modifier.size(18.dp),
                                        tint = Color.White,
                                    )
                                }
                                SceneDropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                                    if (edit != null) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.landscape_edit)) },
                                            enabled = canModify,
                                            onClick = {
                                                more = false
                                                val _ = edit(target)
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.repair_version)) },
                                        enabled = !state.busy && !installation.versionBusy && target.minecraftVersion != null,
                                        onClick = {
                                            more = false
                                            repairOrigin.capture()
                                            if (vm.repairVersion(name)) navigator.dismissForTask()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.rename_version_action)) },
                                        enabled = canModify,
                                        onClick = {
                                            more = false
                                            editedName = name
                                            showRename = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                stringResource(R.string.delete_version),
                                                color = colors.danger,
                                            )
                                        },
                                        enabled = canModify,
                                        onClick = {
                                            more = false
                                            showDelete = true
                                        },
                                    )
                                }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                target.id,
                                style = type.headlineSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = canModify) {
                                        editedName = name
                                        showRename = true
                                    },
                            )
                            Text(
                                target.subtitle(),
                                style = type.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (issue != null) {
                        Text(
                            issue,
                            color = colors.danger,
                            style = type.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }

                    Row(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VersionTile(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            icon = R.drawable.ic_tune,
                            label = R.string.launch_settings,
                            enabled = canModify,
                            onClick = { navigator.open(VersionRoute.LaunchSettings(name)) },
                        )
                        if (target.loader != null) {
                            VersionTile(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                icon = R.drawable.ic_layers,
                                label = R.string.manage_mods,
                                enabled = canModify,
                                onClick = { navigator.open(VersionRoute.Mods(name)) },
                            )
                        }
                    }

                    AnmicanTactileCard(
                        onClick = { showExport = true },
                        enabled = canModify && target.minecraftVersion != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        weight = PressWeight.Card,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Row(
                            Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(SquircleShape(10.dp))
                                    .background(colors.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_download_mod),
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                    tint = colors.accent,
                                )
                            }
                            Text(
                                stringResource(R.string.pack_export),
                                style = type.titleSmall,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                painterResource(R.drawable.ic_next),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = colors.textTertiary,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRename && activeTarget != null) {
        SceneAlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text(stringResource(R.string.rename_version)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = stringResource(R.string.version_name),
                        singleLine = true,
                        enabled = dialogCanModify,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        stringResource(nameError ?: R.string.version_name_hint),
                        style = type.bodySmall,
                        color = if (nameError != null) colors.danger else colors.textSecondary,
                    )
                }
            },
            confirmButton = {
                AnmicanButton(
                    enabled = dialogCanModify && editedName != activeName && nameError == null,
                    onClick = {
                        vm.renameVersion(activeTarget, editedName) { renamed ->
                            showRename = false
                            focusedId = renamed
                        }
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                AnmicanTextButton(
                    onClick = { showRename = false },
                    contentColor = colors.textSecondary,
                ) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (showDelete && activeTarget != null) {
        SceneAlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.confirm_version_deletion)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.delete_version_warning, activeName))
                    Text(
                        activeTarget.directory.toString(),
                        style = type.bodySmall,
                        color = colors.textTertiary,
                    )
                }
            },
            confirmButton = {
                AnmicanButton(
                    enabled = dialogCanModify,
                    containerColor = colors.danger,
                    contentColor = colors.onDanger,
                    onClick = {
                        showDelete = false
                        val deletedId = activeTarget.id
                        vm.deleteVersion(activeTarget) {
                            if (initialSelectedId != null && deletedId == initialSelectedId) {
                                navigator.popIfCurrent(VersionRoute.Manage(initialSelectedId))
                            }
                        }
                    },
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                AnmicanTextButton(
                    onClick = { showDelete = false },
                    contentColor = colors.textSecondary,
                ) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (showExport && activeTarget != null) {
        ExportPackDialog(activeTarget) { showExport = false }
    }
}

@Composable
private fun VersionTile(
    modifier: Modifier,
    icon: Int,
    label: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = AnmicanTheme.colors
    AnmicanTactileCard(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        weight = PressWeight.Card,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(SquircleShape(12.dp))
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                stringResource(label),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun VersionListCard(
    version: GameInstance,
    focused: Boolean,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = AnmicanTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val borderColor by animateColorAsState(
        if (focused) colors.accent else colors.border,
        tween(160),
        label = "versionListBorder",
    )
    val shape = AnmicanShapes.Control
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .tactilePress(interactionSource, weight = PressWeight.Card)
            .clip(shape)
            .border(if (focused) 2.dp else 0.75.dp, borderColor, shape)
            .selectable(
                selected = focused,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Landscape(version.id, rememberLandscapeImage(version), Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.74f),
                        0.65f to Color.Black.copy(alpha = 0.44f),
                        1f to Color.Black.copy(alpha = 0.24f),
                    ),
                ),
        )
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VersionIcon(version.loaderName ?: if (version.launchable) null else "unknown", 28.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    version.id,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    version.subtitle(),
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (active) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = stringResource(R.string.selected_version),
                    tint = colors.onAccent,
                    modifier = Modifier
                        .size(22.dp)
                        .background(colors.accent, CircleShape)
                        .padding(3.dp),
                )
            } else if (!version.launchable) {
                Icon(
                    painterResource(R.drawable.ic_warning),
                    contentDescription = null,
                    tint = colors.dangerSoft,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
internal fun InstanceSettingsPanel(
    instance: GameInstance,
    enabled: Boolean,
) {
    val navigator = LocalNavigator.current
    val app = LocalContext.current.applicationContext as AnmicanApplication
    val colors = AnmicanTheme.colors
    val scope = rememberCoroutineScope()
    fun save(rescan: Boolean = false, change: (InstanceSettingsData) -> InstanceSettingsData) {
        scope.launch {
            try {
                instance.settings.updateData { change(it) }
                if (rescan) app.versionInstaller.requestUpdateScan()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.widget.Toast.makeText(app, error.message, android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
    val setting by produceState<Result<InstanceSettingsData>?>(null, instance) {
        try {
            instance.settings.data.collect { value = Result.success(it) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            value = Result.failure(error)
        }
    }
    val options = setting?.getOrNull()
    var showTouchPassthroughInfo by rememberSaveable(instance.id) { mutableStateOf(false) }
    var showGameBridgeInfo by rememberSaveable(instance.id) { mutableStateOf(false) }
    Panel {
        InstanceSwitch(
            label = stringResource(R.string.check_for_vanilla_updates_automatically),
            checked = options?.autoCheckVanillaUpdates,
            enabled = enabled,
            onChange = { next -> save(rescan = true) { it.copy(autoCheckVanillaUpdates = next) } },
        )
        InstanceSwitch(
            label = stringResource(R.string.touch_passthrough),
            checked = options?.touchPassthrough,
            enabled = enabled,
            onChange = { next -> save { it.copy(touchPassthrough = next) } },
            onInfo = { showTouchPassthroughInfo = true },
        )
        InstanceSwitch(
            label = stringResource(R.string.game_bridge),
            checked = options?.gameBridgeEnabled,
            enabled = enabled,
            onChange = { next -> save { it.copy(gameBridgeEnabled = next) } },
            onInfo = { showGameBridgeInfo = true },
        )
        if (setting?.isFailure == true) {
            Text(
                stringResource(R.string.cannot_read_instance_settings),
                color = colors.danger,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    if (showTouchPassthroughInfo) {
        SceneAlertDialog(
            onDismissRequest = { showTouchPassthroughInfo = false },
            title = { Text(stringResource(R.string.touch_passthrough)) },
            text = { Text(stringResource(R.string.touch_passthrough_hint)) },
            dismissButton = if (instance.loader != null) {
                {
                    AnmicanTextButton(
                        enabled = enabled,
                        onClick = {
                            showTouchPassthroughInfo = false
                            navigator.open(
                                VersionRoute.ModDetail(instance.id, ModDetailSource.Online(TOUCH_CONTROLLER_ID)),
                            )
                        },
                    ) { Text(stringResource(R.string.touch_controller_details)) }
                }
            } else null,
            confirmButton = {
                AnmicanButton(onClick = { showTouchPassthroughInfo = false }, primary = false) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
    if (showGameBridgeInfo) {
        SceneAlertDialog(
            onDismissRequest = { showGameBridgeInfo = false },
            title = { Text(stringResource(R.string.game_bridge)) },
            text = { Text(stringResource(R.string.game_bridge_hint)) },
            confirmButton = {
                AnmicanButton(onClick = { showGameBridgeInfo = false }, primary = false) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}

@Composable
private fun InstanceSwitch(
    label: String,
    checked: Boolean?,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
    onInfo: (() -> Unit)? = null,
) {
    val colors = AnmicanTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            if (onInfo != null) {
                AnmicanIconButton(onClick = onInfo, size = 32.dp, contentColor = colors.textSecondary) {
                    Icon(
                        painterResource(R.drawable.ic_info),
                        contentDescription = stringResource(R.string.details),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
        Switch(
            checked = checked == true,
            onCheckedChange = onChange,
            enabled = enabled && checked != null,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}
