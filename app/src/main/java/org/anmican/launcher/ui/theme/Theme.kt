/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.theme

import android.os.Build
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.anmican.launcher.ui.components.AnmicanIndication
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AnmicanLauncherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val anmicanColors = remember(darkTheme, dynamicColor, context) {
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                harmonizeDynamicPalette(dynamic, darkTheme)
            }
            darkTheme -> DarkAnmicanPalette
            else -> LightAnmicanPalette
        }
    }
    val materialScheme = remember(anmicanColors) { anmicanColors.toMaterialColorScheme() }
    val miuixColors = remember(anmicanColors) { anmicanColors.toMiuixColors() }
    val indication = remember(anmicanColors.pressOverlay, anmicanColors.focusRing) {
        AnmicanIndication(
            pressColor = anmicanColors.pressOverlay,
            hoverColor = anmicanColors.pressOverlay.copy(alpha = anmicanColors.pressOverlay.alpha * 0.7f),
            focusColor = anmicanColors.focusRing,
        )
    }

    MiuixTheme(colors = miuixColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            shapes = Shapes(
                extraSmall = RoundedCornerShape(8.dp),
                small = RoundedCornerShape(10.dp),
                medium = RoundedCornerShape(14.dp),
                large = RoundedCornerShape(18.dp),
                extraLarge = RoundedCornerShape(24.dp),
            ),
            typography = Typography,
        ) {
            CompositionLocalProvider(
                LocalAnmicanColors provides anmicanColors,
                LocalSuccessColor provides anmicanColors.success,
                LocalIndication provides indication,
                content = content,
            )
        }
    }
}
