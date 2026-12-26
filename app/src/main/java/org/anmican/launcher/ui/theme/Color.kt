/*
 * Copyright (c) 2026 Anmican
 *
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.anmican.launcher.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import top.yukonga.miuix.kmp.theme.Colors as MiuixColors
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

/**
 * Semantic design tokens shared across AnmicanLauncher's experimental Miuix UI.
 * Combines Mineral Slate neutrals with restrained Material You accent harmonization.
 */
@Immutable
data class AnmicanColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val surfaceSunken: Color,
    val surfaceSelected: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val onAccentSoft: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerSoft: Color,
    val railSurface: Color,
    val indicatorSurface: Color,
    val scrim: Color,
    val pressOverlay: Color,
    val focusRing: Color,
)

internal val LightAnmicanPalette = AnmicanColors(
    isDark = false,
    background = Color(0xFFF2F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFFAFBFD),
    surfaceSunken = Color(0xFFE7ECF3),
    surfaceSelected = Color(0xFFE8F0FC),
    border = Color(0xFF0F172A).copy(alpha = 0.075f),
    borderStrong = Color(0xFF0F172A).copy(alpha = 0.14f),
    textPrimary = Color(0xFF141C26),
    textSecondary = Color(0xFF526071),
    textTertiary = Color(0xFF7D8B9C),
    accent = Color(0xFF2563EB),
    onAccent = Color.White,
    accentSoft = Color(0xFFE0ECFF),
    onAccentSoft = Color(0xFF17419E),
    success = Color(0xFF1D7A4B),
    successSoft = Color(0xFFDFF3E8),
    warning = Color(0xFF9A6213),
    warningSoft = Color(0xFFFAEFD8),
    danger = Color(0xFFD13C36),
    onDanger = Color.White,
    dangerSoft = Color(0xFFFCE8E7),
    railSurface = Color(0xFFFDFEFF).copy(alpha = 0.90f),
    indicatorSurface = Color(0xFFE2EBF9),
    scrim = Color(0xFF090E16).copy(alpha = 0.36f),
    pressOverlay = Color(0xFF141C26).copy(alpha = 0.055f),
    focusRing = Color(0xFF2563EB).copy(alpha = 0.65f),
)

internal val DarkAnmicanPalette = AnmicanColors(
    isDark = true,
    background = Color(0xFF0D1219),
    surface = Color(0xFF151D28),
    surfaceRaised = Color(0xFF1A2431),
    surfaceSunken = Color(0xFF1E2938),
    surfaceSelected = Color(0xFF1E304A),
    border = Color(0xFFFFFFFF).copy(alpha = 0.075f),
    borderStrong = Color(0xFFFFFFFF).copy(alpha = 0.14f),
    textPrimary = Color(0xFFE8EEF6),
    textSecondary = Color(0xFFA2B0C2),
    textTertiary = Color(0xFF6F7E93),
    accent = Color(0xFF7AB4FF),
    onAccent = Color(0xFF0A2444),
    accentSoft = Color(0xFF1D3554),
    onAccentSoft = Color(0xFFD4E6FF),
    success = Color(0xFF6ED49C),
    successSoft = Color(0xFF163326),
    warning = Color(0xFFE5B96F),
    warningSoft = Color(0xFF332915),
    danger = Color(0xFFF0807A),
    onDanger = Color(0xFF3D0C0B),
    dangerSoft = Color(0xFF381C1C),
    railSurface = Color(0xFF141C27).copy(alpha = 0.92f),
    indicatorSurface = Color(0xFF223652),
    scrim = Color(0xFF000000).copy(alpha = 0.52f),
    pressOverlay = Color(0xFFFFFFFF).copy(alpha = 0.065f),
    focusRing = Color(0xFF7AB4FF).copy(alpha = 0.72f),
)

/** Softly blends dynamic Material You accents toward Mineral Slate to avoid neon oversaturation. */
internal fun harmonizeDynamicPalette(dynamic: ColorScheme, dark: Boolean): AnmicanColors {
    val base = if (dark) DarkAnmicanPalette else LightAnmicanPalette
    val mix = if (dark) 0.52f else 0.48f
    val accent = lerp(base.accent, dynamic.primary, mix)
    val accentSoft = lerp(base.accentSoft, dynamic.primaryContainer, 0.45f)
    val bgTint = lerp(base.background, dynamic.background, 0.22f)
    val surfaceTint = lerp(base.surface, dynamic.surfaceContainerLow, 0.16f)
    val sunkenTint = lerp(base.surfaceSunken, dynamic.surfaceContainerHigh, 0.25f)
    return base.copy(
        background = bgTint,
        surface = surfaceTint,
        surfaceRaised = lerp(surfaceTint, Color.White, if (dark) 0.03f else 0.4f),
        surfaceSunken = sunkenTint,
        surfaceSelected = lerp(base.surfaceSelected, dynamic.secondaryContainer, 0.35f),
        accent = accent,
        onAccent = if (dark) lerp(base.onAccent, dynamic.onPrimary, 0.5f) else Color.White,
        accentSoft = accentSoft,
        onAccentSoft = lerp(base.onAccentSoft, dynamic.onPrimaryContainer, 0.5f),
        railSurface = surfaceTint.copy(alpha = if (dark) 0.92f else 0.90f),
        indicatorSurface = accentSoft,
        focusRing = accent.copy(alpha = if (dark) 0.72f else 0.65f),
    )
}

internal fun AnmicanColors.toMaterialColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSoft,
        onPrimaryContainer = onAccentSoft,
        secondary = textSecondary,
        onSecondary = background,
        secondaryContainer = surfaceSelected,
        onSecondaryContainer = textPrimary,
        tertiary = warning,
        background = background,
        onBackground = textPrimary,
        surface = background,
        onSurface = textPrimary,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceRaised,
        surfaceContainerHigh = surfaceSunken,
        surfaceContainerHighest = surfaceSunken,
        onSurfaceVariant = textSecondary,
        outline = borderStrong,
        outlineVariant = border,
        error = danger,
        onError = onDanger,
        errorContainer = dangerSoft,
        onErrorContainer = danger,
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSoft,
        onPrimaryContainer = onAccentSoft,
        secondary = textSecondary,
        onSecondary = Color.White,
        secondaryContainer = surfaceSelected,
        onSecondaryContainer = textPrimary,
        tertiary = warning,
        background = background,
        onBackground = textPrimary,
        surface = background,
        onSurface = textPrimary,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceRaised,
        surfaceContainerHigh = surfaceSunken,
        surfaceContainerHighest = surfaceSunken,
        onSurfaceVariant = textSecondary,
        outline = borderStrong,
        outlineVariant = border,
        error = danger,
        onError = onDanger,
        errorContainer = dangerSoft,
        onErrorContainer = danger,
    )
}

internal fun AnmicanColors.toMiuixColors(): MiuixColors = if (isDark) {
    miuixDarkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryVariant = accent,
        onPrimaryVariant = accentSoft,
        error = danger,
        onError = onDanger,
        errorContainer = dangerSoft,
        onErrorContainer = danger,
        disabledPrimary = accent.copy(alpha = 0.35f),
        disabledOnPrimary = onAccent.copy(alpha = 0.65f),
        disabledPrimaryButton = surfaceSunken,
        disabledOnPrimaryButton = textTertiary,
        disabledPrimarySlider = surfaceSunken,
        primaryContainer = accentSoft,
        onPrimaryContainer = onAccentSoft,
        secondary = Color(0xFF334054),
        onSecondary = Color.White,
        secondaryVariant = surfaceSunken,
        onSecondaryVariant = textPrimary,
        disabledSecondary = Color(0xFF253040),
        disabledOnSecondary = Color(0xFF8B98AC),
        disabledSecondaryVariant = surfaceSunken.copy(alpha = 0.6f),
        disabledOnSecondaryVariant = textTertiary,
        secondaryContainer = surfaceSelected,
        onSecondaryContainer = textPrimary,
        secondaryContainerVariant = surfaceSunken,
        onSecondaryContainerVariant = textSecondary,
        tertiaryContainer = accentSoft,
        onTertiaryContainer = accent,
        tertiaryContainerVariant = accentSoft,
        background = background,
        onBackground = textPrimary,
        onBackgroundVariant = textSecondary,
        surface = background,
        onSurface = textPrimary,
        surfaceVariant = surface,
        onSurfaceSecondary = textSecondary,
        onSurfaceVariantSummary = textSecondary,
        onSurfaceVariantActions = textTertiary,
        disabledOnSurface = textTertiary,
        surfaceContainer = surface,
        onSurfaceContainer = textPrimary,
        onSurfaceContainerVariant = textSecondary,
        surfaceContainerHigh = surfaceSunken,
        onSurfaceContainerHigh = textSecondary,
        surfaceContainerHighest = surfaceSunken,
        onSurfaceContainerHighest = textPrimary,
        outline = borderStrong,
        dividerLine = border,
        windowDimming = scrim,
        sliderKeyPoint = textTertiary.copy(alpha = 0.45f),
        sliderKeyPointForeground = accent,
        sliderBackground = surfaceSunken,
    )
} else {
    miuixLightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryVariant = accent,
        onPrimaryVariant = accentSoft,
        error = danger,
        onError = onDanger,
        errorContainer = dangerSoft,
        onErrorContainer = danger,
        disabledPrimary = accent.copy(alpha = 0.35f),
        disabledOnPrimary = Color.White.copy(alpha = 0.85f),
        disabledPrimaryButton = surfaceSunken,
        disabledOnPrimaryButton = textTertiary,
        disabledPrimarySlider = surfaceSunken,
        primaryContainer = accentSoft,
        onPrimaryContainer = onAccentSoft,
        secondary = Color(0xFFD4DCE8),
        onSecondary = Color.White,
        secondaryVariant = surfaceSunken,
        onSecondaryVariant = textPrimary,
        disabledSecondary = Color(0xFFE3E8F0),
        disabledOnSecondary = Color.White.copy(alpha = 0.78f),
        disabledSecondaryVariant = surfaceSunken.copy(alpha = 0.7f),
        disabledOnSecondaryVariant = textTertiary,
        secondaryContainer = surfaceSelected,
        onSecondaryContainer = textPrimary,
        secondaryContainerVariant = surfaceSunken,
        onSecondaryContainerVariant = textSecondary,
        tertiaryContainer = accentSoft,
        onTertiaryContainer = accent,
        tertiaryContainerVariant = accentSoft,
        background = background,
        onBackground = textPrimary,
        onBackgroundVariant = textSecondary,
        surface = background,
        onSurface = textPrimary,
        surfaceVariant = surface,
        onSurfaceSecondary = textSecondary,
        onSurfaceVariantSummary = textSecondary,
        onSurfaceVariantActions = textTertiary,
        disabledOnSurface = textTertiary,
        surfaceContainer = surface,
        onSurfaceContainer = textPrimary,
        onSurfaceContainerVariant = textSecondary,
        surfaceContainerHigh = surfaceSunken,
        onSurfaceContainerHigh = textSecondary,
        surfaceContainerHighest = surfaceSunken,
        onSurfaceContainerHighest = textPrimary,
        outline = borderStrong,
        dividerLine = border,
        windowDimming = scrim,
        sliderKeyPoint = textTertiary.copy(alpha = 0.45f),
        sliderKeyPointForeground = accent,
        sliderBackground = surfaceSunken,
    )
}

internal val LightColorScheme = LightAnmicanPalette.toMaterialColorScheme()
internal val DarkColorScheme = DarkAnmicanPalette.toMaterialColorScheme()

internal val LightSuccessColor = LightAnmicanPalette.success
internal val DarkSuccessColor = DarkAnmicanPalette.success

internal val LocalSuccessColor = staticCompositionLocalOf { LightSuccessColor }
internal val LocalAnmicanColors = staticCompositionLocalOf { LightAnmicanPalette }

/** Modrinth 品牌主色与前景色，用于区分 Modrinth 第三方下载入口，不随应用主题色替换。 */
internal val ModrinthBrandGreen = Color(0xFF1BD96A)
internal val ModrinthBrandOnGreen = Color(0xFF072A18)

internal val ColorScheme.success: Color
    @Composable get() = LocalSuccessColor.current

internal object AnmicanTheme {
    val colors: AnmicanColors
        @Composable @ReadOnlyComposable
        get() = LocalAnmicanColors.current
}
