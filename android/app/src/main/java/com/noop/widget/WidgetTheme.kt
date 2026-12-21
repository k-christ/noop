package com.noop.widget

import android.content.Context
import android.content.res.Configuration
import com.noop.ui.AccentColor

/**
 * Whether a widget should draw dark, resolved the way every widget in this package resolves it.
 *
 * This lived as four byte-identical copies, one per widget. It is extracted because a FIFTH reader
 * arrived that must not disagree with them: [RenderedGate] decides whether a push is worth sending, and
 * the appearance is an input the widgets read at composition rather than one the snapshot carries. A
 * gate that resolved the theme even slightly differently would decline a push the widgets needed, and
 * the widget would sit in the wrong colours until something unrelated moved.
 *
 * The in-app choice wins. The app itself is Light/Dark only and defaults to Dark, so an unset pref is
 * Dark rather than the device's night mode; "system" survives only as a legacy stored value and falls
 * back to the configuration. Defaults to dark on any failure.
 */
internal object WidgetTheme {

    fun isDark(context: Context): Boolean = runCatching {
        when (prefs(context).getString("theme.appearance", "dark")) {
            "light" -> false
            "dark" -> true
            else -> (context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
    }.getOrDefault(true)

    /** The user's accent preset, read from the same prefs the app writes. Widgets compose in their own
     *  process, so they cannot see the in-app snapshot state and read the stored value instead. */
    fun accent(context: Context): AccentColor = runCatching {
        AccentColor.fromStorage(prefs(context).getString("accent.color", null))
    }.getOrDefault(AccentColor.ORANGE)

    private fun prefs(context: Context) =
        context.getSharedPreferences("noop_prefs", Context.MODE_PRIVATE)
}
