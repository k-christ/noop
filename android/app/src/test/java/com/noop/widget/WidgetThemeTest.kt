package com.noop.widget

import com.noop.ui.AccentColor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the widget appearance resolution. The widget reads the app's Light/Dark/System pref directly
 * in its own composition, so this is the one place that decides whether a stored value follows the
 * device or the app, and whether a missing pref keeps the historical Dark default.
 */
class WidgetThemeTest {

    @Test fun lightAndDarkFollowTheStoredSetting() {
        assertFalse(WidgetTheme.resolveDark("light", systemDark = true))
        assertTrue(WidgetTheme.resolveDark("dark", systemDark = false))
    }

    @Test fun systemFollowsTheDeviceNightMode() {
        assertTrue(WidgetTheme.resolveDark("system", systemDark = true))
        assertFalse(WidgetTheme.resolveDark("system", systemDark = false))
    }

    @Test fun unsetOrUnknownDefaultsToDarkRatherThanSystem() {
        assertTrue(WidgetTheme.resolveDark(null, systemDark = false))
        assertTrue(WidgetTheme.resolveDark("garbage", systemDark = false))
    }

    @Test fun aChangedResolvedAppearanceIsStale() {
        assertTrue(WidgetTheme.appearanceChanged(null, null, dark = false, accent = AccentColor.ORANGE))
        assertFalse(
            WidgetTheme.appearanceChanged(true, "orange", dark = true, accent = AccentColor.ORANGE),
        )
        assertTrue(
            WidgetTheme.appearanceChanged(true, "orange", dark = false, accent = AccentColor.ORANGE),
        )
        assertTrue(
            WidgetTheme.appearanceChanged(true, "orange", dark = true, accent = AccentColor.TEAL),
        )
    }
}
