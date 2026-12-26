/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.versions

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.anmican.launcher.R
import org.anmican.launcher.appString
import org.anmican.launcher.ui.LocalNavigator
import org.anmican.launcher.ui.PageHeader
import org.anmican.launcher.ui.Panel
import org.anmican.launcher.ui.RefreshIconButton
import org.anmican.launcher.ui.SceneAlertDialog
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.components.AnmicanIconButton
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.components.AnmicanTactileCard
import org.anmican.launcher.ui.components.AnmicanTextButton
import org.anmican.launcher.ui.components.PressWeight
import org.anmican.launcher.ui.home.subtitle
import org.anmican.launcher.ui.theme.AnmicanTheme
import org.anmican.launcher.ui.theme.ModrinthBrandGreen
import org.anmican.launcher.ui.theme.ModrinthBrandOnGreen
import org.anmican.launcher.version.GameInstance
import org.anmican.launcher.version.mods.InstalledMod
import org.anmican.launcher.version.mods.InstanceMods
import org.anmican.launcher.version.mods.ModGroup
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Switch

@Composable
internal fun InstanceModsPage(
    instance: GameInstance,
    manager: InstanceMods,
) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    val scope = rememberCoroutineScope()
    val groups by manager.groups.collectAsState()
    var loadError by remember(manager) { mutableStateOf<String?>(null) }
    var importing by remember(manager) { mutableStateOf(false) }
    val actionMutex = remember(manager) { Mutex() }
    var removing by remember(manager) { mutableStateOf<InstalledMod?>(null) }

    fun runAction(showImportProgress: Boolean = false, action: suspend () -> Unit) {
        scope.launch {
            actionMutex.withLock {
                if (showImportProgress) importing = true
                try {
                    action()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Toast.makeText(
                        context,
                        failure.message ?: appString(R.string.mod_operation_failed),
                        Toast.LENGTH_SHORT,
                    ).show()
                } finally {
                    if (showImportProgress) importing = false
                }
            }
        }
    }

    var refresh by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    LaunchedEffect(manager, refresh) {
        loadError = null
        refreshing = true
        try {
            manager.refreshGroups()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            loadError = failure.message ?: appString(R.string.mod_list_read_failed)
        } finally {
            refreshing = false
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { runAction(showImportProgress = true) { manager.importJar(it) } }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PageHeader(true, 160) { roomy ->
            Text(
                stringResource(R.string.manage_mods),
                style = type.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
            )
            Text(
                if (roomy) "·  ${instance.id}  ·  ${instance.subtitle()}" else instance.id,
                Modifier.weight(1f),
                style = type.bodySmall,
                color = colors.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            RefreshIconButton(
                refreshing = refreshing,
                onClick = { refresh++ },
                contentDescription = stringResource(R.string.mod_refresh),
                enabled = !importing && !refreshing,
                tonal = true,
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (instance.loaderName != null && instance.minecraftVersion != null) {
                AnmicanButton(
                    onClick = { navigator.open(VersionRoute.ModDownloads(instance.id)) },
                    containerColor = ModrinthBrandGreen,
                    contentColor = ModrinthBrandOnGreen,
                    minHeight = 38.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_download_mod),
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(stringResource(R.string.mod_download_modrinth), style = type.labelLarge)
                }
            }
            AnmicanButton(
                onClick = { picker.launch(arrayOf("*/*")) },
                enabled = !importing,
                primary = false,
                minHeight = 38.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_import),
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Text(stringResource(R.string.mod_import_local), style = type.labelLarge)
            }
        }

        if (instance.loaderName == null || instance.minecraftVersion == null) {
            Text(
                stringResource(R.string.mod_requires_loader_hint),
                style = type.bodySmall,
                color = colors.textSecondary,
            )
        }
        ModPageStatus(stringResource(R.string.mod_importing).takeIf { importing }, loadError)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            if (groups?.isEmpty() == true) {
                item {
                    Panel {
                        Text(
                            stringResource(R.string.mod_folder_empty),
                            style = type.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
            items(groups.orEmpty(), key = { it.key }) { group ->
                if (group.mods.size == 1) {
                    val mod = group.mods.single()
                    SingleModCard(
                        mod = mod,
                        manager = manager,
                        enabled = !importing,
                        onOpen = {
                            navigator.open(VersionRoute.ModDetail(instance.id, ModDetailSource.Local(mod.filename)))
                        },
                        onToggle = { checked ->
                            runAction { manager.setEnabled(mod.file, checked) }
                        },
                        onDelete = { removing = mod },
                    )
                } else {
                    MultiVersionModCard(
                        group = group,
                        manager = manager,
                        enabled = !importing,
                        onOpen = { mod ->
                            navigator.open(VersionRoute.ModDetail(instance.id, ModDetailSource.Local(mod.filename)))
                        },
                        onToggleGroup = { checked ->
                            val peers = group.mods.map { it.file }
                            runAction {
                                if (checked) manager.enableOnly(group.primary.file, peers)
                                else manager.disableGroup(peers)
                            }
                        },
                        onSelectVersion = { mod ->
                            val peers = group.mods.map { it.file }
                            runAction { manager.enableOnly(mod.file, peers) }
                        },
                        onDelete = { removing = it },
                    )
                }
            }
        }
    }

    removing?.let { mod ->
        SceneAlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.mod_delete_title)) },
            text = { Text(stringResource(R.string.mod_delete_message, instance.id, mod.jarName)) },
            confirmButton = {
                AnmicanButton(
                    containerColor = colors.danger,
                    contentColor = colors.onDanger,
                    onClick = {
                        removing = null
                        runAction { manager.remove(mod.file) }
                    },
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                AnmicanTextButton(onClick = { removing = null }, contentColor = colors.textSecondary) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SingleModCard(
    mod: InstalledMod,
    manager: InstanceMods,
    enabled: Boolean,
    onOpen: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = AnmicanTheme.colors
    val openLabel = stringResource(R.string.mod_open_details)
    val subtitle = listOfNotNull(
        mod.metadata.version?.takeIf { it.isNotBlank() },
        mod.jarName.takeIf { it != mod.displayName },
    ).joinToString(" · ")
    AnmicanTactileCard(
        onClick = onOpen,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$openLabel: ${mod.displayName}" },
        weight = PressWeight.Card,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ModIcon(mod.displayName, local = { manager.icon(mod.file) }, size = 36.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    mod.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Switch(
                checked = mod.enabled,
                enabled = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.semantics { contentDescription = mod.displayName },
            )
            AnmicanIconButton(onClick = onDelete, enabled = enabled, size = 34.dp, contentColor = colors.textSecondary) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    stringResource(R.string.mod_delete_label, mod.jarName),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun MultiVersionModCard(
    group: ModGroup,
    manager: InstanceMods,
    enabled: Boolean,
    onOpen: (InstalledMod) -> Unit,
    onToggleGroup: (Boolean) -> Unit,
    onSelectVersion: (InstalledMod) -> Unit,
    onDelete: (InstalledMod) -> Unit,
) {
    val colors = AnmicanTheme.colors
    val anyEnabled = group.enabledMods.isNotEmpty()
    val versionCount = stringResource(R.string.mod_version_count, group.mods.size)
    val openLabel = stringResource(R.string.mod_open_details)
    val primary = group.primary
    val headerSubtitle = when {
        group.hasConflict -> stringResource(R.string.mod_multi_version_conflict)
        anyEnabled -> listOfNotNull(primary.metadata.version, versionCount).joinToString(" · ")
        else -> versionCount
    }
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ModIcon(group.displayName, local = { manager.icon(primary.file) }, size = 36.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        group.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        headerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (group.hasConflict) colors.danger else colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = anyEnabled,
                    enabled = enabled,
                    onCheckedChange = onToggleGroup,
                    modifier = Modifier.semantics { contentDescription = group.displayName },
                )
            }
            HorizontalDivider(color = colors.border)
            group.mods.forEach { mod ->
                val label = listOfNotNull(
                    mod.metadata.version?.takeIf { it.isNotBlank() },
                    mod.jarName,
                ).joinToString(" · ")
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(AnmicanShapes.Small)
                        .clickable(enabled = enabled, onClickLabel = openLabel) { onOpen(mod) }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RadioButton(
                        selected = mod.enabled,
                        enabled = enabled,
                        onClick = { onSelectVersion(mod) },
                    )
                    Text(
                        label,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (mod.enabled) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AnmicanIconButton(onClick = { onDelete(mod) }, enabled = enabled, size = 32.dp, contentColor = colors.textSecondary) {
                        Icon(
                            painterResource(R.drawable.ic_delete),
                            stringResource(R.string.mod_delete_label, mod.jarName),
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}
