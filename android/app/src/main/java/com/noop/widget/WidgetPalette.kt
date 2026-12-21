package com.noop.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider
import com.noop.ui.AccentColor
import com.noop.ui.DarkTokens
import com.noop.ui.LightTokens
import com.noop.ui.PaletteTokens

// The widget mirror of the app's industrial-monochrome palette.
//
// Glance composes outside NoopTheme, so a widget cannot read `Palette.active`. It resolves the SAME
// PaletteTokens from the chosen appearance instead of carrying a second copy of the hex values, which is
// what kept the two palettes drifting apart. Accents come from the shared AccentColor presets.

private fun tokens(dark: Boolean): PaletteTokens = if (dark) DarkTokens else LightTokens

internal fun widgetSurfaceColor(dark: Boolean): Color = tokens(dark).surfaceBase

internal fun widgetSurfaceRaisedColor(dark: Boolean): Color = tokens(dark).surfaceRaised

internal fun widgetSurfaceInsetColor(dark: Boolean): Color = tokens(dark).surfaceInset

internal fun widgetHairlineColor(dark: Boolean): Color = tokens(dark).hairline

internal fun widgetTextPrimaryColor(dark: Boolean): Color = tokens(dark).textPrimary

internal fun widgetTextSecondaryColor(dark: Boolean): Color = tokens(dark).textSecondary

internal fun widgetTextTertiaryColor(dark: Boolean): Color = tokens(dark).textTertiary

internal fun widgetAccentColor(dark: Boolean, accent: AccentColor = AccentColor.ORANGE): Color =
    if (dark) accent.darkText else accent.lightText

internal fun widgetPositiveColor(dark: Boolean): Color = tokens(dark).statusPositive

internal fun widgetCriticalColor(dark: Boolean): Color = tokens(dark).statusCritical

internal fun widgetSurface(dark: Boolean) = ColorProvider(widgetSurfaceColor(dark))
internal fun widgetSurfaceRaised(dark: Boolean) = ColorProvider(widgetSurfaceRaisedColor(dark))
internal fun widgetSurfaceInset(dark: Boolean) = ColorProvider(widgetSurfaceInsetColor(dark))
internal fun widgetHairline(dark: Boolean) = ColorProvider(widgetHairlineColor(dark))
internal fun widgetTextPrimary(dark: Boolean) = ColorProvider(widgetTextPrimaryColor(dark))
internal fun widgetTextSecondary(dark: Boolean) = ColorProvider(widgetTextSecondaryColor(dark))
internal fun widgetTextTertiary(dark: Boolean) = ColorProvider(widgetTextTertiaryColor(dark))
internal fun widgetAccent(dark: Boolean, accent: AccentColor = AccentColor.ORANGE) =
    ColorProvider(widgetAccentColor(dark, accent))
