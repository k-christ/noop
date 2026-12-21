package com.noop.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider

// Local mirror of the app's industrial-monochrome palette. Glance renders outside the Compose theme,
// so widgets carry their own copy of the same role tokens rather than reading Palette.

internal fun widgetSurfaceColor(dark: Boolean): Color =
    if (dark) Color(0xFF0A0A0A) else Color(0xFFFAFAF9)

internal fun widgetSurfaceRaisedColor(dark: Boolean): Color =
    if (dark) Color(0xFF111111) else Color(0xFFFFFFFF)

internal fun widgetHairlineColor(dark: Boolean): Color =
    if (dark) Color(0xFF262626) else Color(0xFFD4D4D4)

internal fun widgetTextPrimaryColor(dark: Boolean): Color =
    if (dark) Color(0xFFF5F5F5) else Color(0xFF0A0A0A)

internal fun widgetTextSecondaryColor(dark: Boolean): Color =
    if (dark) Color(0xFFA3A3A3) else Color(0xFF525252)

internal fun widgetTextTertiaryColor(dark: Boolean): Color =
    if (dark) Color(0xFF737373) else Color(0xFF737373)

internal fun widgetAccentColor(dark: Boolean): Color =
    if (dark) Color(0xFFFF6A3D) else Color(0xFFC8380C)

internal fun widgetAccentFillColor(dark: Boolean): Color =
    Color(0xFFFF4A1C)

internal fun widgetPositiveColor(dark: Boolean): Color =
    if (dark) Color(0xFF3FA873) else Color(0xFF1F7A4D)

internal fun widgetCriticalColor(dark: Boolean): Color =
    if (dark) Color(0xFFE05252) else Color(0xFFB42318)

internal fun widgetSurface(dark: Boolean) = ColorProvider(widgetSurfaceColor(dark))
internal fun widgetTextPrimary(dark: Boolean) = ColorProvider(widgetTextPrimaryColor(dark))
internal fun widgetTextSecondary(dark: Boolean) = ColorProvider(widgetTextSecondaryColor(dark))
internal fun widgetTextTertiary(dark: Boolean) = ColorProvider(widgetTextTertiaryColor(dark))
internal fun widgetAccent(dark: Boolean) = ColorProvider(widgetAccentColor(dark))
