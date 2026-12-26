/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.settings

import android.app.Application
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.anmican.launcher.R
import org.anmican.launcher.components.layout.ControlLayoutManager
import org.anmican.launcher.components.layout.ExportFormat
import org.anmican.launcher.components.layout.StoredControlLayout
import org.anmican.launcher.ui.SceneAlertDialog
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.components.AnmicanIconButton
import org.anmican.launcher.ui.components.AnmicanTextButton
import org.anmican.launcher.ui.theme.AnmicanTheme
import top.yukonga.miuix.kmp.basic.TextField

private enum class LayoutDialog { Detail, Rename, Delete }

@Composable
internal fun rememberControlLayoutImporter(manager: ControlLayoutManager): () -> Unit {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) manager.import(uri)
    }
    return {
        picker.launch(
            arrayOf(
                "application/json",
                "application/zip",
                "application/octet-stream",
                "text/plain",
                "*/*",
            ),
        )
    }
}

@Composable
internal fun ControlLayoutManagementPage(manager: ControlLayoutManager? = null) {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val layoutManager = manager ?: remember(app) { ControlLayoutManager.get(app) }
    val state by layoutManager.state.collectAsState()
    var pendingExportId by rememberSaveable { mutableStateOf<String?>(null) }

    val jsonExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val id = pendingExportId
        pendingExportId = null
        if (uri != null && id != null) layoutManager.export(id, uri, ExportFormat.JSON)
    }
    val zipExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        val id = pendingExportId
        pendingExportId = null
        if (uri != null && id != null) layoutManager.export(id, uri, ExportFormat.ZIP)
    }

    ComponentManagementLayout(
        busy = state.busy,
        progress = stringResource(R.string.updating_control_layouts),
        message = state.message,
    ) {
        items(state.layouts, key = { it.id }) { item ->
            val selected = (item.builtIn && state.selectedId == null) || state.selectedId == item.id
            ControlLayoutItem(
                item = item,
                selected = selected,
                enabled = !state.busy,
                onSelect = { layoutManager.select(item.id) },
                onRename = { layoutManager.rename(item.id, it) },
                onDelete = { layoutManager.delete(item.id) },
                onExport = {
                    val spec = runCatching { layoutManager.inspectExport(item.id) }.getOrNull()
                    if (spec != null) {
                        pendingExportId = item.id
                        when (spec.format) {
                            ExportFormat.JSON -> jsonExporter.launch(spec.suggestedFileName)
                            ExportFormat.ZIP -> zipExporter.launch(spec.suggestedFileName)
                        }
                    }
                },
            )
        }
        item(key = "layout-tip") {
            Text(
                stringResource(R.string.acl_control_pack_hint),
                Modifier.padding(top = 4.dp, start = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = AnmicanTheme.colors.textTertiary,
            )
        }
    }
}

@Composable
private fun ControlLayoutItem(
    item: StoredControlLayout,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
) {
    val colors = AnmicanTheme.colors
    var dialog by rememberSaveable { mutableStateOf<LayoutDialog?>(null) }
    var renameText by rememberSaveable { mutableStateOf("") }
    val dismiss = { dialog = null }

    val status = if (!item.valid) {
        stringResource(R.string.file_unavailable)
    } else {
        buildList {
            add(if (item.builtIn) stringResource(R.string.built_in) else "ACL 1.0")
            if (item.versionName.isNotEmpty()) add(item.versionName)
            if (item.author.isNotEmpty()) add(item.author)
        }.joinToString(" · ")
    }

    ComponentRecordCard(
        name = item.displayName,
        status = status,
        reason = item.errorMessage,
        selected = selected,
        enabled = enabled,
        showUnavailable = selected && !item.valid,
        onSelect = {
            if (item.valid) onSelect() else dialog = LayoutDialog.Detail
        },
    ) {
        AnmicanIconButton(onClick = { dialog = LayoutDialog.Detail }, size = 34.dp, contentColor = colors.textSecondary) {
            Icon(painterResource(R.drawable.ic_info), contentDescription = stringResource(R.string.details), modifier = Modifier.size(18.dp))
        }
        if (!item.builtIn) {
            if (item.valid) {
                AnmicanIconButton(
                    onClick = {
                        renameText = item.displayName
                        dialog = LayoutDialog.Rename
                    },
                    enabled = enabled,
                    size = 34.dp,
                    contentColor = colors.textSecondary,
                ) {
                    Icon(painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.rename), modifier = Modifier.size(18.dp))
                }
            }
            AnmicanIconButton(
                onClick = { dialog = LayoutDialog.Delete },
                enabled = enabled,
                size = 34.dp,
                contentColor = if (enabled) colors.danger else colors.textTertiary,
            ) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.delete), modifier = Modifier.size(18.dp))
            }
        }
    }

    if (dialog == LayoutDialog.Detail) {
        val detailBody = if (!item.valid) {
            item.errorMessage ?: stringResource(R.string.cannot_read_layout)
        } else {
            buildString {
                appendLine(stringResource(R.string.source, if (item.builtIn) stringResource(R.string.built_in_default_layout) else stringResource(R.string.external_acl_layout)))
                if (item.internalName.isNotEmpty() && item.internalName != item.displayName) {
                    appendLine(stringResource(R.string.internal_name, item.internalName))
                }
                if (item.author.isNotEmpty()) appendLine(stringResource(R.string.author, item.author))
                if (item.versionName.isNotEmpty()) appendLine(stringResource(R.string.version, item.versionName))
                if (item.description.isNotEmpty()) {
                    appendLine()
                    append(item.description)
                }
            }.trim()
        }
        val exportLabel = if (item.builtIn || item.resourceFileCount > 0) stringResource(R.string.export_zip) else stringResource(R.string.export_json)
        SceneAlertDialog(
            onDismissRequest = dismiss,
            title = { Text(item.displayName) },
            text = { Text(detailBody, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                AnmicanButton(onClick = dismiss, primary = false) {
                    Text(stringResource(R.string.close))
                }
            },
            dismissButton = if (item.valid) {
                {
                    AnmicanTextButton(enabled = enabled, onClick = { dismiss(); onExport() }) {
                        Text(exportLabel)
                    }
                }
            } else null,
        )
    }

    if (dialog == LayoutDialog.Rename) {
        SceneAlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.rename_layout_folder)) },
            text = {
                TextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                AnmicanButton(
                    enabled = renameText.isNotBlank() && renameText.length <= 64 && enabled,
                    onClick = { onRename(renameText); dismiss() },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                AnmicanTextButton(onClick = dismiss, contentColor = colors.textSecondary) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (dialog == LayoutDialog.Delete) {
        SceneAlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.delete_control_layout)) },
            text = { Text(stringResource(R.string.delete_layout_warning, item.displayName)) },
            confirmButton = {
                AnmicanButton(
                    enabled = enabled,
                    containerColor = colors.danger,
                    contentColor = colors.onDanger,
                    onClick = { onDelete(); dismiss() },
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                AnmicanTextButton(onClick = dismiss, contentColor = colors.textSecondary) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
