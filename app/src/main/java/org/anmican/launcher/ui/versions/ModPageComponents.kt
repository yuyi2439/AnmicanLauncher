/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.versions

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.anmican.launcher.R
import org.anmican.launcher.ui.PageHeader
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.theme.AnmicanTheme
import org.anmican.launcher.version.mods.Mcmod
import org.anmican.launcher.version.mods.McmodEntry
import org.anmican.launcher.version.mods.ModrinthProject
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator

@Composable
internal fun rememberMcmodEntry(project: ModrinthProject): McmodEntry? {
    val entry by produceState<McmodEntry?>(Mcmod.cached(project.id), project) {
        value = Mcmod.cached(project.id)
        value = Mcmod.find(project)
    }
    return entry
}

@Composable
internal fun ModWebsiteLinks(project: ModrinthProject, entry: McmodEntry?) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val openFailed = stringResource(R.string.mod_cannot_open_webpage)

    fun open(url: String) {
        try {
            uriHandler.openUri(url)
        } catch (_: IllegalArgumentException) {
            Toast.makeText(context, openFailed, Toast.LENGTH_SHORT).show()
        }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AnmicanButton(
            onClick = { open(project.url) },
            primary = false,
            minHeight = 34.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) { Text(stringResource(R.string.mod_open_modrinth), style = MaterialTheme.typography.labelLarge) }
        AnmicanButton(
            onClick = { open(entry?.url ?: Mcmod.searchUrl(project.title)) },
            primary = false,
            minHeight = 34.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                stringResource(if (entry == null) R.string.mod_search_mcmod else R.string.mod_open_mcmod),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
internal fun ModPageHeader(title: String, actions: @Composable RowScope.() -> Unit = {}) {
    PageHeader(back = true, minWidth = 160) {
        Text(
            title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = AnmicanTheme.colors.textPrimary,
            maxLines = 1,
        )
        actions()
    }
}

@Composable
internal fun ModPageStatus(busy: String?, error: String?) {
    val colors = AnmicanTheme.colors
    if (busy != null) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(busy, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
    if (error != null) {
        Text(error, color = colors.danger, style = MaterialTheme.typography.bodyMedium)
    }
}
