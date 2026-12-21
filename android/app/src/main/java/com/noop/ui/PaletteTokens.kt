package com.noop.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

// MARK: - PaletteTokens — the small monochrome token set behind `Palette`
//
// One set of roles, swapped per Light/Dark scheme. `Palette.active` is snapshot state, so every
// `Palette.*` read re-resolves when the theme flips. The visual language is deliberately narrow:
// neutral surfaces, neutral text, one user-selectable accent, and exactly two status colours
// (positive and critical). Legacy data-access names on `Palette` are mapped onto these roles.

data class PaletteTokens(
    val isDark: Boolean,
    val surfaceBase: Color,
    val surfaceRaised: Color,
    val surfaceOverlay: Color,
    val surfaceInset: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val statusPositive: Color,
    val statusCritical: Color,
) {
    // Compatibility aliases for call sites not yet migrated to the semantic token names.
    val statusWarning: Color get() = accent
    val metricCyan: Color get() = accent
    val metricPurple: Color get() = accent
    val metricAmber: Color get() = accent
    val metricRose: Color get() = accent
    val gold: Color get() = accent
}

val DarkTokens = PaletteTokens(
    isDark = true,
    surfaceBase = Color(0xFF0A0A0A),
    surfaceRaised = Color(0xFF111111),
    surfaceOverlay = Color(0xFF171717),
    surfaceInset = Color(0xFF0F0F0F),
    hairline = Color(0xFF262626),
    hairlineStrong = Color(0xFF404040),
    textPrimary = Color(0xFFF5F5F5),
    textSecondary = Color(0xFFA3A3A3),
    textTertiary = Color(0xFF737373),
    accent = AccentColor.ORANGE.fill,
    statusPositive = Color(0xFF3FA873),
    statusCritical = Color(0xFFE05252),
)

val LightTokens = PaletteTokens(
    isDark = false,
    surfaceBase = Color(0xFFFAFAF9),
    surfaceRaised = Color(0xFFFFFFFF),
    surfaceOverlay = Color(0xFFF4F4F2),
    surfaceInset = Color(0xFFEFEFEC),
    hairline = Color(0xFFD4D4D4),
    hairlineStrong = Color(0xFFA3A3A3),
    textPrimary = Color(0xFF0A0A0A),
    textSecondary = Color(0xFF525252),
    textTertiary = Color(0xFF737373),
    accent = AccentColor.ORANGE.fill,
    statusPositive = Color(0xFF1F7A4D),
    statusCritical = Color(0xFFB42318),
)

// MARK: - Accent presets

/** A chrome accent preset. One accent at a time; data series and status colours are not derived from it. */
enum class AccentColor(
    val storageValue: String,
    val label: String,
    val fill: Color,
    val darkText: Color,
    val lightText: Color,
) {
    ORANGE("orange", "Orange", Color(0xFFFF4A1C), Color(0xFFFF6A3D), Color(0xFFC8380C)),
    COBALT("cobalt", "Cobalt", Color(0xFF4D8DFF), Color(0xFF7AA8FF), Color(0xFF1D5FD6)),
    TEAL("teal", "Teal", Color(0xFF14B8A6), Color(0xFF3DD6C6), Color(0xFF0F7A6F)),
    VIOLET("violet", "Violet", Color(0xFFA78BFA), Color(0xFFC4B5FD), Color(0xFF6D4AE0));

    companion object {
        fun fromStorage(raw: String?): AccentColor =
            entries.firstOrNull { it.storageValue == raw } ?: ORANGE
    }
}

/** Accent preference, persisted in `noop_prefs` and mirrored in snapshot state so the picker is live. */
object AccentPrefs {
    private const val FILE = "noop_prefs"
    private const val KEY_COLOR = "accent.color"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var color by mutableStateOf(AccentColor.ORANGE)
        private set

    fun load(ctx: Context) {
        color = AccentColor.fromStorage(prefs(ctx).getString(KEY_COLOR, AccentColor.ORANGE.storageValue))
    }

    fun setColor(ctx: Context, value: AccentColor) {
        color = value
        prefs(ctx).edit().putString(KEY_COLOR, value.storageValue).apply()
    }
}

// MARK: - Appearance preference (Light / Dark)

enum class AppearanceMode(val storageValue: String, val label: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromStorage(raw: String?): AppearanceMode =
            entries.firstOrNull { it.storageValue == raw } ?: DARK
    }
}

/** Theme preference, persisted in `noop_prefs` and mirrored in snapshot state so the toggle is live. */
object AppearancePrefs {
    private const val FILE = "noop_prefs"
    private const val KEY = "theme.appearance"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var mode by mutableStateOf(AppearanceMode.DARK)
        private set

    fun load(ctx: Context) {
        mode = AppearanceMode.fromStorage(prefs(ctx).getString(KEY, AppearanceMode.DARK.storageValue))
    }

    fun set(ctx: Context, value: AppearanceMode) {
        mode = value
        prefs(ctx).edit().putString(KEY, value.storageValue).apply()
    }
}
