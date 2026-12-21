package com.noop.widget

import com.noop.ui.AccentColor
import com.noop.ui.DarkTokens
import com.noop.ui.LightTokens
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Widgets compose outside `NoopTheme`, so `WidgetPalette` resolves the app's `PaletteTokens`
 * directly instead of reading `Palette.active`. This pins that mirror: a token renamed or recoloured in
 * the app must not leave the widgets on yesterday's palette, which would only be visible on a home
 * screen, in a separate process, long after the change.
 */
class WidgetPaletteParityTest {

    @Test
    fun `every neutral mirrors the app tokens in both schemes`() {
        assertEquals(DarkTokens.surfaceBase, widgetSurfaceColor(true))
        assertEquals(LightTokens.surfaceBase, widgetSurfaceColor(false))
        assertEquals(DarkTokens.surfaceRaised, widgetSurfaceRaisedColor(true))
        assertEquals(LightTokens.surfaceRaised, widgetSurfaceRaisedColor(false))
        assertEquals(DarkTokens.surfaceInset, widgetSurfaceInsetColor(true))
        assertEquals(LightTokens.surfaceInset, widgetSurfaceInsetColor(false))
        assertEquals(DarkTokens.hairline, widgetHairlineColor(true))
        assertEquals(LightTokens.hairline, widgetHairlineColor(false))
        assertEquals(DarkTokens.textPrimary, widgetTextPrimaryColor(true))
        assertEquals(LightTokens.textPrimary, widgetTextPrimaryColor(false))
        assertEquals(DarkTokens.textSecondary, widgetTextSecondaryColor(true))
        assertEquals(LightTokens.textSecondary, widgetTextSecondaryColor(false))
        assertEquals(DarkTokens.textTertiary, widgetTextTertiaryColor(true))
        assertEquals(LightTokens.textTertiary, widgetTextTertiaryColor(false))
        assertEquals(DarkTokens.statusPositive, widgetPositiveColor(true))
        assertEquals(LightTokens.statusPositive, widgetPositiveColor(false))
        assertEquals(DarkTokens.statusCritical, widgetCriticalColor(true))
        assertEquals(LightTokens.statusCritical, widgetCriticalColor(false))
    }

    @Test
    fun `every accent preset resolves to its readable tone per scheme`() {
        AccentColor.entries.forEach { accent ->
            assertEquals(accent.darkText, widgetAccentColor(true, accent))
            assertEquals(accent.lightText, widgetAccentColor(false, accent))
        }
    }
}
