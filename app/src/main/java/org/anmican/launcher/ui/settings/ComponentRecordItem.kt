/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.anmican.launcher.R
import org.anmican.launcher.components.probe.ProbeState
import org.anmican.launcher.ui.SceneAlertDialog
import org.anmican.launcher.ui.components.AnmicanBadge
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.components.AnmicanCard
import org.anmican.launcher.ui.components.AnmicanIconButton
import org.anmican.launcher.ui.components.AnmicanTactileCard
import org.anmican.launcher.ui.components.AnmicanTextButton
import org.anmican.launcher.ui.components.PressWeight
import org.anmican.launcher.ui.theme.AnmicanTheme
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.TextField

private enum class RecordDialog { Rename, Delete, Detail }

@Composable
internal fun ComponentRecordItem(
    name: String,
    removable: Boolean,
    builtIn: Boolean,
    probing: Boolean,
    probeState: ProbeState,
    enabled: Boolean,
    versionLabel: String? = null,
    passedLabel: String = stringResource(R.string.check_passed),
    probeReport: (() -> String)? = null,
    onTest: () -> Unit,
    onRename: (String) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    var dialog by rememberSaveable { mutableStateOf<RecordDialog?>(null) }
    var renameText by rememberSaveable { mutableStateOf("") }
    val dismiss = { dialog = null }
    val status = if (probing) stringResource(R.string.checking_progress) else when (probeState) {
        ProbeState.Pending -> stringResource(R.string.check_pending)
        is ProbeState.Ready -> passedLabel
        is ProbeState.Failed -> stringResource(R.string.check_failed_status)
        is ProbeState.Missing -> stringResource(R.string.files_missing)
    }
    val reason = if (probing) null else when (probeState) {
        is ProbeState.Failed -> probeState.reason
        is ProbeState.Missing -> probeState.reason
        else -> null
    }
    val isReady = !probing && probeState is ProbeState.Ready
    val badgeBg = when {
        reason != null -> colors.dangerSoft
        isReady -> colors.successSoft
        probing -> colors.accentSoft
        else -> colors.surfaceSunken
    }
    val badgeFg = when {
        reason != null -> colors.danger
        isReady -> colors.success
        probing -> colors.onAccentSoft
        else -> colors.textSecondary
    }

    AnmicanCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
    ) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .widthIn(min = 200.dp),
            ) {
                Text(name, style = type.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (builtIn) {
                        AnmicanBadge(
                            text = stringResource(R.string.component_bundled),
                            containerColor = colors.accentSoft,
                            contentColor = colors.onAccentSoft,
                        )
                    }
                    AnmicanBadge(
                        text = listOfNotNull(status, versionLabel).joinToString(" · "),
                        containerColor = badgeBg,
                        contentColor = badgeFg,
                    )
                }
                if (reason != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        reason,
                        style = type.bodySmall,
                        color = colors.danger,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (removable) {
                    AnmicanIconButton(
                        onClick = {
                            renameText = name
                            dialog = RecordDialog.Rename
                        },
                        enabled = enabled,
                        size = 34.dp,
                        contentColor = colors.textSecondary,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_edit),
                            contentDescription = stringResource(R.string.rename),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    AnmicanIconButton(
                        onClick = { dialog = RecordDialog.Delete },
                        enabled = enabled,
                        size = 34.dp,
                        contentColor = if (enabled) colors.danger else colors.textTertiary,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.delete),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                AnmicanIconButton(
                    onClick = onTest,
                    enabled = enabled && probeState !is ProbeState.Missing,
                    size = 34.dp,
                    contentColor = colors.accent,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_probe),
                        contentDescription = stringResource(R.string.check),
                        modifier = Modifier.size(18.dp),
                    )
                }
                AnmicanIconButton(
                    onClick = { dialog = RecordDialog.Detail },
                    size = 34.dp,
                    contentColor = colors.textSecondary,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_info),
                        contentDescription = stringResource(R.string.details),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }

    if (dialog == RecordDialog.Rename) {
        SceneAlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.edit_name)) },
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
                    enabled = renameText.isNotBlank() && renameText.length <= 160 && enabled,
                    onClick = {
                        onRename(renameText)
                        dismiss()
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                AnmicanTextButton(onClick = dismiss, contentColor = colors.textSecondary) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
    if (dialog == RecordDialog.Delete) {
        SceneAlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.delete_component)) },
            text = { Text(stringResource(R.string.delete_component_warning)) },
            confirmButton = {
                AnmicanButton(
                    enabled = enabled,
                    containerColor = colors.danger,
                    contentColor = colors.onDanger,
                    onClick = {
                        onRemove()
                        dismiss()
                    },
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                AnmicanTextButton(onClick = dismiss, contentColor = colors.textSecondary) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
    if (dialog == RecordDialog.Detail) {
        SceneAlertDialog(
            onDismissRequest = dismiss,
            title = { Text(name) },
            text = {
                Text(
                    reason ?: probeReport?.invoke() ?: status,
                    Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                AnmicanButton(onClick = dismiss, primary = false) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}

@Composable
internal fun ComponentRecordCard(
    name: String,
    status: String,
    reason: String?,
    selected: Boolean,
    enabled: Boolean,
    showUnavailable: Boolean,
    onSelect: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    val bg by animateColorAsState(
        if (selected) colors.surfaceSelected else colors.surface,
        tween(160),
        label = "recordCardBg",
    )
    val borderColor by animateColorAsState(
        if (selected) colors.accent.copy(alpha = 0.35f) else colors.border,
        tween(160),
        label = "recordCardBorder",
    )
    AnmicanTactileCard(
        onClick = onSelect,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        color = bg,
        border = BorderStroke(if (selected) 1.dp else 0.75.dp, borderColor),
        weight = PressWeight.Card,
        contentPadding = PaddingValues(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
    ) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .widthIn(min = 200.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RadioButton(selected = selected, onClick = null, enabled = enabled)
                Column(Modifier.weight(1f)) {
                    Text(name, style = type.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    AnmicanBadge(
                        text = status,
                        containerColor = if (reason == null) colors.surfaceSunken else colors.dangerSoft,
                        contentColor = if (reason == null) colors.textSecondary else colors.danger,
                    )
                    if (reason != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            reason,
                            style = type.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (showUnavailable) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.selection_unavailable),
                            style = type.bodySmall,
                            color = colors.danger,
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                content = actions,
            )
        }
    }
}
