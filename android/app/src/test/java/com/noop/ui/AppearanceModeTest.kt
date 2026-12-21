package com.noop.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pins the appearance preference's storage contract. The widget process reads the SAME pref key and
 * values directly (it cannot see the in-app snapshot state), so a renamed storage value would silently
 * leave widgets on the wrong theme while the app itself looked fine.
 */
class AppearanceModeTest {

    @Test
    fun `every mode round-trips through its stored value`() {
        AppearanceMode.entries.forEach { mode ->
            assertEquals(mode, AppearanceMode.fromStorage(mode.storageValue))
        }
    }

    @Test
    fun `system is a first-class stored mode`() {
        assertEquals(AppearanceMode.SYSTEM, AppearanceMode.fromStorage("system"))
    }

    /** Dark is the app's default, so a missing or unreadable pref must not quietly become System. */
    @Test
    fun `absent or unknown storage falls back to dark`() {
        assertEquals(AppearanceMode.DARK, AppearanceMode.fromStorage(null))
        assertEquals(AppearanceMode.DARK, AppearanceMode.fromStorage(""))
        assertEquals(AppearanceMode.DARK, AppearanceMode.fromStorage("solarized"))
    }
}
