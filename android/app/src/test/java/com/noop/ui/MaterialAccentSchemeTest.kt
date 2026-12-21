package com.noop.ui

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class MaterialAccentSchemeTest {
    private val originalTokens = Palette.active
    private val originalAccent = AccentPrefs.color

    @After
    fun restorePreferences() {
        val context = RuntimeEnvironment.getApplication()
        AccentPrefs.setColor(context, originalAccent)
        Palette.active = originalTokens
    }

    @Test
    fun `Material controls follow every accent preset in both appearances`() {
        val context = RuntimeEnvironment.getApplication()
        for (dark in listOf(false, true)) {
            val tokens = if (dark) DarkTokens else LightTokens
            Palette.active = tokens
            for (accent in AccentColor.entries) {
                AccentPrefs.setColor(context, accent)
                val scheme = noopColorScheme(tokens, dark)
                assertEquals("primary: $accent, dark=$dark", Palette.accentFill, scheme.primary)
                assertEquals(Palette.onAccent, scheme.onPrimary)
                assertEquals(Palette.accentMuted, scheme.primaryContainer)
                assertEquals(Palette.accent, scheme.onPrimaryContainer)
                // Picking an accent must not recolor metric or warning semantics.
                assertEquals(tokens.textSecondary, scheme.secondary)
                assertEquals(tokens.statusCritical, scheme.error)
            }
        }
    }
}
