/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.anmican.launcher.R
import org.anmican.launcher.tasks.TaskLogSource
import org.anmican.launcher.ui.components.AnmicanBadge
import org.anmican.launcher.ui.components.AnmicanCard
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.components.AnmicanTextButton
import org.anmican.launcher.ui.components.HorizontalSlidingSelector
import org.anmican.launcher.ui.theme.AnmicanTheme
import top.yukonga.miuix.kmp.basic.HorizontalDivider

@Composable
internal fun TaskLogToolbar(
    failed: Boolean,
    errors: Boolean,
    lineCount: Int,
    newestFirst: Boolean,
    copied: Boolean,
    onSelectErrors: (Boolean) -> Unit,
    onToggleOrder: () -> Unit,
    onCopyLog: () -> Unit,
    onCopyErrors: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AnmicanTheme.colors
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (failed) {
            val segments = listOf(
                stringResource(R.string.error_summary),
                "${stringResource(R.string.full_log)} ($lineCount)",
            )
            HorizontalSlidingSelector(
                items = segments,
                selectedIndex = if (errors) 0 else 1,
                onSelect = { idx, _ -> onSelectErrors(idx == 0) },
                itemHeight = 30.dp,
            ) { label, _ ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.task_logs_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    stringResource(R.string.log_line_count, lineCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!errors) {
                AnmicanTextButton(onClick = onToggleOrder, contentColor = colors.textSecondary) {
                    Text(
                        stringResource(if (newestFirst) R.string.newest_first else R.string.oldest_first),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                AnmicanTextButton(enabled = lineCount > 0, onClick = onCopyLog) {
                    Text(
                        stringResource(if (copied) R.string.copied_to_clipboard else R.string.copy_log),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                AnmicanTextButton(onClick = onCopyErrors) {
                    Text(
                        stringResource(if (copied) R.string.copied_to_clipboard else R.string.copy_error_summary),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
internal fun TaskLogBody(
    log: TaskLogSource,
    showErrors: Boolean,
    displayedLines: List<String>,
    expandedReason: String?,
    onToggleReason: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AnmicanTheme.colors
    if (showErrors) {
        if (log.failures.isEmpty()) {
            Box(modifier) {
                TaskEmptyDetail(stringResource(R.string.no_error_details))
            }
        } else {
            LazyColumn(
                modifier,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(log.failures.entries.toList(), key = { it.key }) { (reason, records) ->
                    ErrorGroupCard(
                        reason = reason,
                        records = records,
                        expanded = expandedReason == reason,
                        onToggle = { onToggleReason(reason) },
                    )
                }
            }
        }
    } else {
        AnmicanCard(
            modifier = modifier,
            shape = AnmicanShapes.Control,
            color = colors.background,
        ) {
            if (displayedLines.isEmpty()) {
                TaskEmptyDetail(stringResource(R.string.no_log_entries))
            } else {
                SelectionContainer {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(displayedLines) { line ->
                            LogLine(line)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TaskEmptyDetail(text: String) {
    Box(
        Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = AnmicanTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun ErrorGroupCard(
    reason: String,
    records: List<String>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = AnmicanTheme.colors
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "errorGroupChevron",
    )
    AnmicanCard(
        modifier = Modifier.fillMaxWidth(),
        shape = AnmicanShapes.Control,
        color = colors.background,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_warning),
                    contentDescription = null,
                    tint = colors.danger,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    reason,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                AnmicanBadge(
                    text = stringResource(R.string.error_group_count, records.size),
                    containerColor = colors.dangerSoft,
                    contentColor = colors.danger,
                )
                Icon(
                    painterResource(R.drawable.ic_down),
                    contentDescription = stringResource(if (expanded) R.string.collapse else R.string.expand),
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronRotation),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 460f)) + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = colors.border)
                    AnmicanCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        shape = AnmicanShapes.Small,
                        color = colors.surface,
                        contentPadding = PaddingValues(10.dp),
                    ) {
                        SelectionContainer {
                            Column(
                                Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                records.forEachIndexed { index, record ->
                                    if (index > 0) {
                                        HorizontalDivider(color = colors.border)
                                    }
                                    Text(
                                        record,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp,
                                        ),
                                        color = colors.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogLine(line: String) {
    val colors = AnmicanTheme.colors
    val color = when {
        line.contains("✗") ||
            line.contains("失败") ||
            line.contains("failed", ignoreCase = true) ||
            line.contains("HTTP 4") ||
            line.contains("HTTP 5") ||
            line.contains("Exception") -> colors.danger
        line.startsWith("[") -> colors.accent
        else -> colors.textPrimary
    }
    Text(
        line,
        style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
        ),
        color = color,
    )
}
