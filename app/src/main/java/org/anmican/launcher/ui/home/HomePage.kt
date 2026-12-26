/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.anmican.launcher.R
import org.anmican.launcher.account.AccountCatalog
import org.anmican.launcher.ui.GuideTip
import org.anmican.launcher.ui.LaunchActionButton
import org.anmican.launcher.ui.LaunchFixAction
import org.anmican.launcher.ui.LaunchGateState
import org.anmican.launcher.ui.LauncherUiState
import org.anmican.launcher.ui.LocalGuide
import org.anmican.launcher.ui.LocalLaunchPresentation
import org.anmican.launcher.ui.LocalNavigator
import org.anmican.launcher.ui.LocalSceneInteractive
import org.anmican.launcher.ui.Skeleton
import org.anmican.launcher.ui.components.AnmicanButton
import org.anmican.launcher.ui.components.AnmicanCard
import org.anmican.launcher.ui.components.AnmicanShapes
import org.anmican.launcher.ui.components.AnmicanTactileCard
import org.anmican.launcher.ui.components.PressWeight
import org.anmican.launcher.ui.guideCover
import org.anmican.launcher.ui.theme.AnmicanTheme
import org.anmican.launcher.ui.versions.ImportPackButton
import org.anmican.launcher.ui.versions.VersionRoute
import org.anmican.launcher.ui.components.SquircleShape

@Composable
internal fun HomePage(
    catalog: AccountCatalog?,
    state: LauncherUiState,
    launchGate: LaunchGateState,
    onLaunch: () -> Unit,
    onSelectVersion: (String) -> Unit,
) {
    val navigator = LocalNavigator.current
    val guide = LocalGuide.current
    val context = LocalContext.current
    val launch = LocalLaunchPresentation.current
    val interactive = LocalSceneInteractive.current
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography
    val versions = state.installedVersions
    val id = launch?.instance?.id ?: state.launchVersionId
    val version = launch?.instance ?: versions.firstOrNull { it.id == id }
    var showReadiness by rememberSaveable { mutableStateOf(false) }

    val pick = { navigator.open(VersionRoute.Overview) }
    val install = { navigator.open(VersionRoute.Install) }

    if (state.installedVersionsReady && versions.isEmpty() && launch == null) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = 44.dp, end = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnmicanCard(
                    modifier = Modifier.weight(1.45f),
                    shape = AnmicanShapes.Cover,
                    contentPadding = PaddingValues(26.dp),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(SquircleShape(14.dp))
                                .background(colors.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_play_arrow),
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Text(
                            stringResource(R.string.welcome_game),
                            style = type.headlineMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            stringResource(R.string.first_install_hint),
                            style = type.bodyMedium,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AnmicanButton(
                                onClick = install,
                                enabled = !state.scanningInstalled,
                                minHeight = 42.dp,
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_add),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(stringResource(R.string.install_game), style = type.labelLarge)
                            }
                            ImportPackButton(
                                directory = state.versionDirectory,
                                snapshotReady = state.installedVersionsReady,
                                enabled = !state.scanningInstalled,
                            )
                        }
                    }
                }
                AccountButton(
                    catalog = catalog,
                    modifier = Modifier.weight(1f),
                    compact = false,
                ) { navigator.open(HomeRoute.Accounts) }
            }
        }
        return
    }

    val runFixAction: (LaunchFixAction) -> Unit = { action ->
        when (action) {
            is LaunchFixAction.Navigate -> navigator.open(action.destination)
            LaunchFixAction.SelectVersion -> pick()
            LaunchFixAction.OpenTasks -> navigator.openTasks()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val tight = maxHeight < 300.dp
        val scale = LocalDensity.current.fontScale
        val panelWidth = (maxWidth * .30f).coerceIn(220.dp, 276.dp)
        val wide = maxWidth >= panelWidth + 220.dp * scale.coerceAtLeast(1f)
        val gap = if (tight) 6.dp else 10.dp
        val choices = launch?.swipeVersions ?: remember(versions) { swipeChoices(versions) }
        val ids = remember(choices) { choices.map { it.id } }
        val selected = ids.indexOf(id)
        val hasPager = (state.instanceSelectionReady || launch != null) &&
            selected >= 0 && choices.size > 1
        val swipe = hasPager && interactive && launch == null && !state.busy && !state.scanningInstalled
        val pager =
            key(ids) { rememberPagerState(initialPage = selected.coerceAtLeast(0)) { choices.size } }
        val select by rememberUpdatedState(onSelectVersion)
        LaunchedEffect(pager, selected, swipe) {
            if (!swipe) return@LaunchedEffect
            if (pager.settledPage != selected) pager.scrollToPage(selected)
            snapshotFlow { pager.settledPage }.collect { index ->
                if (index != selected) {
                    guide.complete(context, GuideTip.SWIPE)
                    select(ids[index])
                }
            }
        }

        val cover: @Composable (Modifier) -> Unit = { modifier ->
            InstanceCover(
                version = version,
                modifier = modifier.guideCover(
                    ready = version != null && interactive && launch == null && !state.busy && state.instanceSelectionReady,
                    swipe = swipe,
                ),
                onClick = {
                    if (!state.busy && launch == null) {
                        guide.complete(context, GuideTip.COVER)
                        pick()
                    }
                },
                onLongClick = if (!state.busy && launch == null) {
                    { target ->
                        guide.complete(context, GuideTip.COVER)
                        navigator.open(VersionRoute.LaunchSettings(target.id))
                    }
                } else null,
                onQuickSettings = if (!state.busy && launch == null) {
                    { target ->
                        guide.complete(context, GuideTip.COVER)
                        navigator.open(VersionRoute.LaunchSettings(target.id))
                    }
                } else null,
                instanceSelectionReady = state.instanceSelectionReady || launch != null,
                choices = choices,
                pager = pager.takeIf { hasPager },
                swipeEnabled = swipe,
            )
        }

        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (wide) cover(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            // 右侧刻意只保留账号与启动按钮，环境就绪时保持留白；
            // 仅在启动被阻塞（!launchGate.canLaunch）时通过底部按钮打开 LaunchReadinessDialog。
            Column(
                (if (wide) Modifier.width(panelWidth) else Modifier.fillMaxWidth())
                    .fillMaxHeight()
                    .padding(top = 46.dp),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(
                        gap,
                        if (wide) Alignment.Bottom else Alignment.CenterVertically,
                    ),
                ) {
                    if (!wide) cover(
                        Modifier
                            .fillMaxWidth()
                            .height(142.dp * scale.coerceAtLeast(1f)),
                    )
                    AccountButton(
                        catalog = catalog,
                        modifier = Modifier.fillMaxWidth(),
                        compact = tight,
                    ) { navigator.open(HomeRoute.Accounts) }
                }

                val buttonModifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (tight) 46.dp else 56.dp)
                val blockers = launchGate.blockers
                val pagePending = hasPager && isPagerLaunchPending(
                    pager.isScrollInProgress,
                    pager.settledPage,
                    selected,
                    id,
                    launchGate.targetInstanceId,
                )
                val canLaunch = interactive && launch == null && !state.busy &&
                    launchGate.canLaunch && id == launchGate.targetInstanceId && !pagePending

                if (launchGate.canLaunch || pagePending || launch != null) {
                    LaunchActionButton(
                        onClick = {
                            if (canLaunch && (!hasPager || !isPagerLaunchPending(
                                    pager.isScrollInProgress,
                                    pager.settledPage,
                                    selected,
                                    id,
                                    launchGate.targetInstanceId,
                                ))
                            ) onLaunch()
                        },
                        enabled = canLaunch,
                        curtain = false,
                        modifier = buttonModifier,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_play_arrow),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(20.dp),
                        )
                        Text(stringResource(R.string.launch), style = type.titleMedium)
                    }
                } else {
                    val primary = launchGate.primaryBlocker
                    val label = when {
                        primary == null -> stringResource(R.string.preparing)
                        blockers.size > 1 -> stringResource(
                            R.string.launch_blocker_more_count,
                            primary.status.summary,
                            blockers.size,
                        )
                        else -> primary.status.summary
                    }
                    AnmicanButton(
                        onClick = { showReadiness = true },
                        enabled = launchGate.items.isNotEmpty(),
                        primary = false,
                        shape = SquircleShape(16.dp),
                        containerColor = colors.surfaceSunken,
                        contentColor = colors.textSecondary,
                        minHeight = if (tight) 46.dp else 56.dp,
                        modifier = buttonModifier,
                    ) {
                        Text(
                            text = label,
                            style = type.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    if (showReadiness && launchGate.items.isNotEmpty()) {
        LaunchReadinessDialog(
            items = launchGate.orderedItems,
            onAction = runFixAction,
            onDismiss = { showReadiness = false },
        )
    }
}

internal fun isPagerLaunchPending(
    scrolling: Boolean,
    settledPage: Int,
    selectedPage: Int,
    selectedId: String?,
    gateId: String?,
): Boolean = scrolling || settledPage != selectedPage || selectedId != gateId

@Composable
internal fun AccountButton(
    catalog: AccountCatalog?,
    modifier: Modifier,
    compact: Boolean,
    onAccounts: () -> Unit,
) {
    val accountLabel = stringResource(R.string.accounts)
    val account = catalog?.selected
    val colors = AnmicanTheme.colors
    val type = MaterialTheme.typography

    AnmicanTactileCard(
        onClick = onAccounts,
        modifier = modifier.semantics { contentDescription = accountLabel },
        shape = SquircleShape(16.dp),
        weight = PressWeight.Card,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) 34.dp else 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (catalog == null) {
                Skeleton(Modifier.size(32.dp), SquircleShape(9.dp))
            } else if (account != null) {
                PlayerAvatar(account, 32.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(SquircleShape(9.dp))
                        .background(colors.surfaceSunken),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_person),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colors.textSecondary,
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                if (catalog == null) {
                    Skeleton(Modifier.fillMaxWidth(.55f).height(14.dp))
                } else {
                    Text(
                        account?.name ?: stringResource(R.string.select_account),
                        style = type.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (account != null) Text(
                        account.type.label,
                        style = type.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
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

internal fun swipeChoices(instances: List<org.anmican.launcher.version.GameInstance>) =
    instances.filter { it.launchable }
