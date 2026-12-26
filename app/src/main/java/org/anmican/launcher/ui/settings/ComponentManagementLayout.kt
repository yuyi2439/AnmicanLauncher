/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.anmican.launcher.R
import org.anmican.launcher.ui.components.AnmicanCard
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.theme.AnmicanTheme
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator

@Composable
internal fun ComponentManagementLayout(
    busy: Boolean,
    progress: String?,
    message: String?,
    content: LazyListScope.() -> Unit,
) {
    val colors = AnmicanTheme.colors
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (busy || message != null) {
            item(key = "component-status") {
                AnmicanCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = AnmicanShapes.Control,
                    color = colors.accentSoft.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (busy) {
                            LinearProgressIndicator(Modifier.fillMaxWidth(), height = 4.dp)
                            Text(
                                progress ?: stringResource(R.string.loading_records),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onAccentSoft,
                            )
                        }
                        message?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
        content()
    }
}
