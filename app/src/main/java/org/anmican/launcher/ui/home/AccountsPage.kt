/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.anmican.launcher.R
import org.anmican.launcher.account.AccountCatalog
import org.anmican.launcher.account.AccountType
import org.anmican.launcher.ui.PageHeader
import org.anmican.launcher.ui.SceneAlertDialog
import org.anmican.launcher.ui.components.AnmicanBadge
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.components.AnmicanCard
import org.anmican.launcher.ui.components.AnmicanIconButton
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.components.AnmicanTactileCard
import org.anmican.launcher.ui.components.AnmicanTextButton
import org.anmican.launcher.ui.components.PressWeight
import org.anmican.launcher.ui.theme.AnmicanTheme
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.TextField
import org.anmican.launcher.ui.components.SquircleShape

@get:Composable
internal val AccountType.label: String
    get() = when (this) {
        AccountType.OFFLINE -> stringResource(R.string.offline_account)
        AccountType.MICROSOFT -> stringResource(R.string.microsoft_account)
    }

@Composable
internal fun AccountsPage(
    accounts: AccountCatalog,
    busy: Boolean,
    signingIn: Boolean,
    verifying: Boolean,
    onSelect: (String) -> Unit,
    onSaveOffline: (String?, String, () -> Unit) -> Unit,
    onRemove: (String, () -> Unit) -> Unit,
    onMicrosoft: (String?) -> Unit,
    onCancelSignIn: () -> Unit,
) {
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    var choosingType by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var removingId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PageHeader(true, 128) { roomy ->
            Text(
                stringResource(R.string.accounts),
                Modifier.weight(1f, fill = false),
                style = type.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (roomy) {
                AnmicanButton(
                    onClick = { choosingType = true },
                    enabled = !busy,
                    minHeight = 36.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(stringResource(R.string.add_account), style = type.labelLarge)
                }
            } else {
                AnmicanIconButton(
                    onClick = { choosingType = true },
                    enabled = !busy,
                    tonal = true,
                    size = 36.dp,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.add_account),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        AnimatedVisibility(visible = signingIn) {
            AnmicanCard(
                color = colors.accentSoft,
                border = BorderStroke(0.75.dp, colors.accent.copy(alpha = 0.25f)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        size = 18.dp,
                        strokeWidth = 2.dp,
                        colors = ProgressIndicatorDefaults.progressIndicatorColors(
                            foregroundColor = colors.accent,
                            backgroundColor = colors.accent.copy(alpha = 0.2f),
                        ),
                    )
                    val message = if (verifying) {
                        stringResource(R.string.authorized_verifying_minecraft_account)
                    } else {
                        stringResource(R.string.complete_microsoft_authorization_in_your_browser)
                    }
                    Text(
                        message,
                        Modifier.weight(1f),
                        style = type.bodyMedium,
                        color = colors.onAccentSoft,
                    )
                    AnmicanTextButton(onClick = onCancelSignIn, contentColor = colors.onAccentSoft) {
                        Text(stringResource(R.string.cancel_sign_in))
                    }
                }
            }
        }

        if (accounts.entries.isEmpty()) {
            AnmicanCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(20.dp),
            ) {
                Text(
                    stringResource(R.string.no_accounts_hint),
                    style = type.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            items(accounts.entries, key = { it.id }) { account ->
                val selected = account.id == accounts.selectedId
                val bg by animateColorAsState(
                    if (selected) colors.surfaceSelected else colors.surface,
                    tween(180),
                    label = "accountCardBg",
                )
                val borderColor by animateColorAsState(
                    if (selected) colors.accent.copy(alpha = 0.35f) else colors.border,
                    tween(180),
                    label = "accountCardBorder",
                )
                AnmicanTactileCard(
                    onClick = { onSelect(account.id) },
                    enabled = !busy,
                    color = bg,
                    border = BorderStroke(if (selected) 1.dp else 0.75.dp, borderColor),
                    weight = PressWeight.Card,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            Modifier
                                .weight(1f)
                                .widthIn(min = 200.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlayerAvatar(account, 36.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        account.name,
                                        style = type.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    AnmicanBadge(
                                        text = account.type.label,
                                        containerColor = if (account.type == AccountType.MICROSOFT) {
                                            colors.successSoft
                                        } else {
                                            colors.surfaceSunken
                                        },
                                        contentColor = if (account.type == AccountType.MICROSOFT) {
                                            colors.success
                                        } else {
                                            colors.textSecondary
                                        },
                                    )
                                }
                            }
                            RadioButton(selected = selected, onClick = null, enabled = !busy)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (account.type == AccountType.OFFLINE) {
                                AnmicanTextButton(
                                    enabled = !busy,
                                    contentColor = colors.textSecondary,
                                    onClick = {
                                        editingId = account.id
                                        name = account.name
                                        editing = true
                                    },
                                ) { Text(stringResource(R.string.rename)) }
                            } else {
                                AnmicanTextButton(
                                    enabled = !busy,
                                    contentColor = colors.accent,
                                    onClick = { onMicrosoft(account.id) },
                                ) { Text(stringResource(R.string.sign_in_again)) }
                            }
                            AnmicanTextButton(
                                enabled = !busy,
                                contentColor = colors.danger,
                                onClick = { removingId = account.id },
                            ) { Text(stringResource(R.string.remove)) }
                        }
                    }
                }
            }
        }
    }

    if (choosingType) {
        SceneAlertDialog(
            onDismissRequest = { choosingType = false },
            title = { Text(stringResource(R.string.add_account)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnmicanTactileCard(
                        onClick = {
                            choosingType = false
                            onMicrosoft(null)
                        },
                        enabled = !busy,
                        shape = AnmicanShapes.Control,
                        color = colors.background,
                        weight = PressWeight.Card,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(SquircleShape(10.dp))
                                    .background(colors.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_person),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = colors.accent,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.sign_in_with_microsoft),
                                    style = type.titleSmall,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    stringResource(R.string.microsoft_account),
                                    style = type.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                            Icon(
                                painterResource(R.drawable.ic_next),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = colors.textTertiary,
                            )
                        }
                    }
                    AnmicanTactileCard(
                        onClick = {
                            choosingType = false
                            editingId = null
                            name = ""
                            editing = true
                        },
                        shape = AnmicanShapes.Control,
                        color = colors.background,
                        weight = PressWeight.Card,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(SquircleShape(10.dp))
                                    .background(colors.surfaceSunken),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_edit),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = colors.textSecondary,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.create_offline_account),
                                    style = type.titleSmall,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    stringResource(R.string.offline_account),
                                    style = type.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                            Icon(
                                painterResource(R.drawable.ic_next),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = colors.textTertiary,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                AnmicanTextButton(
                    onClick = { choosingType = false },
                    contentColor = colors.textSecondary,
                ) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (editing) {
        val error = accounts.offlineNameError(editingId, name)
        val showError = error != null && name.isNotEmpty()
        val canSave = !busy && error == null
        val save = { if (canSave) onSaveOffline(editingId, name) { editing = false } }
        SceneAlertDialog(
            onDismissRequest = { if (!busy) editing = false },
            title = {
                Text(
                    if (editingId == null) stringResource(R.string.create_offline_account)
                    else stringResource(R.string.change_player_name)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextField(
                        value = name,
                        onValueChange = { name = it },
                        label = stringResource(R.string.player_name),
                        enabled = !busy,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { save() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (showError) {
                        Text(
                            stringResource(checkNotNull(error)),
                            style = type.bodySmall,
                            color = colors.danger,
                        )
                    }
                }
            },
            confirmButton = {
                AnmicanButton(onClick = save, enabled = canSave) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                AnmicanTextButton(
                    onClick = { editing = false },
                    enabled = !busy,
                    contentColor = colors.textSecondary,
                ) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    val removing = accounts.entries.firstOrNull { it.id == removingId }
    if (removing != null) {
        SceneAlertDialog(
            onDismissRequest = { if (!busy) removingId = null },
            title = { Text(stringResource(R.string.remove_account)) },
            text = { Text(stringResource(R.string.confirm_account_removal, removing.name)) },
            confirmButton = {
                AnmicanButton(
                    enabled = !busy,
                    containerColor = colors.danger,
                    contentColor = colors.onDanger,
                    onClick = { onRemove(removing.id) { removingId = null } },
                ) { Text(stringResource(R.string.remove)) }
            },
            dismissButton = {
                AnmicanTextButton(
                    onClick = { removingId = null },
                    enabled = !busy,
                    contentColor = colors.textSecondary,
                ) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
