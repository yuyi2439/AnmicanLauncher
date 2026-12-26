/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.anmican.launcher.R
import org.anmican.launcher.appString
import org.anmican.launcher.ui.LaunchCheckItem
import org.anmican.launcher.ui.LaunchCheckStatus
import org.anmican.launcher.ui.LaunchFixAction
import org.anmican.launcher.ui.SceneAlertDialog
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.components.AnmicanCard
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.components.AnmicanTextButton
import org.anmican.launcher.ui.theme.AnmicanTheme
import org.anmican.launcher.version.files.ResourceCategory
import org.anmican.launcher.version.files.ResourceProblemKind
import org.anmican.launcher.version.files.ResourceVerificationIssue
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import org.anmican.launcher.ui.components.SquircleShape

internal fun formatResourceIssueSummary(issues: List<ResourceVerificationIssue>): String {
    val singleCategory = issues.map { it.category }.distinct().singleOrNull()
    return if (singleCategory != null) {
        val kinds = issues.map { it.kind }.distinct()
        if (kinds.size == 1) {
            appString(R.string.single_issue_summary, issues.size, singleCategory.label, kinds.single().label)
        } else {
            val breakdown = ResourceProblemKind.entries.mapNotNull { kind ->
                val count = issues.count { it.kind == kind }
                if (count > 0) appString(R.string.issue_kind_count, kind.label, count) else null
            }.joinToString(appString(R.string.list_separator))
            appString(R.string.category_issue_summary, issues.size, singleCategory.label, breakdown)
        }
    } else {
        val breakdown = ResourceCategory.entries.mapNotNull { category ->
            val count = issues.count { it.category == category }
            if (count > 0) appString(R.string.issue_category_count, category.label, count) else null
        }.joinToString(appString(R.string.list_separator))
        appString(R.string.issue_summary, issues.size, breakdown)
    }
}

@Composable
internal fun LaunchReadinessDialog(
    items: List<LaunchCheckItem>,
    onAction: (LaunchFixAction) -> Unit,
    onDismiss: () -> Unit,
) {
    SceneAlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth(.94f),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.launch_readiness_title)) },
        confirmButton = {
            AnmicanButton(onClick = onDismiss, primary = false) {
                Text(stringResource(R.string.close))
            }
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { item ->
                            LaunchReadinessCard(
                                item = item,
                                modifier = Modifier.weight(1f),
                                onAction = { action ->
                                    onDismiss()
                                    onAction(action)
                                },
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun LaunchReadinessCard(
    item: LaunchCheckItem,
    onAction: (LaunchFixAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    val status = item.status
    val summaryColor = when (status) {
        is LaunchCheckStatus.Ready -> colors.success
        is LaunchCheckStatus.Blocked -> if (status.isError) colors.danger else colors.textSecondary
        is LaunchCheckStatus.Busy -> colors.textSecondary
    }
    val badgeBg = when (status) {
        is LaunchCheckStatus.Ready -> colors.successSoft
        is LaunchCheckStatus.Blocked -> if (status.isError) colors.dangerSoft else colors.accentSoft
        is LaunchCheckStatus.Busy -> colors.surfaceSunken
    }
    AnmicanCard(
        modifier = modifier,
        shape = AnmicanShapes.Control,
        color = colors.background,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(SquircleShape(10.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                when (status) {
                    is LaunchCheckStatus.Ready -> Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.success,
                    )
                    is LaunchCheckStatus.Busy -> CircularProgressIndicator(
                        size = 15.dp,
                        strokeWidth = 2.dp,
                        colors = ProgressIndicatorDefaults.progressIndicatorColors(
                            foregroundColor = colors.accent,
                            backgroundColor = colors.accent.copy(alpha = 0.2f),
                        ),
                    )
                    is LaunchCheckStatus.Blocked -> Icon(
                        painterResource(if (status.isError) R.drawable.ic_warning else R.drawable.ic_tune),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (status.isError) colors.danger else colors.accent,
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title, style = type.titleSmall, color = colors.textPrimary)
                Text(
                    text = status.summary,
                    style = type.bodySmall,
                    color = summaryColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                status.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                    Text(
                        text = detail,
                        style = type.bodySmall,
                        color = if (status is LaunchCheckStatus.Blocked && status.isError) colors.danger
                        else colors.textSecondary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val action = item.action
            if (action != null) {
                AnmicanTextButton(
                    onClick = { onAction(action) },
                    contentColor = if (item.ready) colors.textSecondary else colors.accent,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        if (item.ready) stringResource(R.string.view)
                        else item.actionLabel ?: stringResource(R.string.manage),
                        style = type.labelLarge,
                    )
                }
            }
        }
    }
}
