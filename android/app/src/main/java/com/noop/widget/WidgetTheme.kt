package com.noop.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import com.noop.ui.AccentColor
import com.noop.ui.AppearanceMode

/**
 * Whether a widget should draw dark, resolved the way every widget in this package resolves it.
 *
 * This lived as four byte-identical copies, one per widget. It is extracted because a FIFTH reader
 * arrived that must not disagree with them: [RenderedGate] decides whether a push is worth sending, and
 * the appearance is an input the widgets read at composition rather than one the snapshot carries. A
 * gate that resolved the theme even slightly differently would decline a push the widgets needed, and
 * the widget would sit in the wrong colours until something unrelated moved.
 *
 * The in-app choice wins: Light and Dark are literal, and System follows the device's current night
 * mode. The app defaults to Dark, so an unset or unknown pref resolves to Dark rather than silently
 * behaving like System; a failure still degrades to dark, the historical default.
 */
internal object WidgetTheme {

    private const val PREF_FILE = "noop_prefs"
    private const val KEY_APPEARANCE = "theme.appearance"
    private const val KEY_ACCENT = "accent.color"

    /** Pure resolution, kept separate from Android's configuration so JVM tests can pin every mode. */
    internal fun resolveDark(stored: String?, systemDark: Boolean): Boolean =
        when (AppearanceMode.fromStorage(stored)) {
            AppearanceMode.LIGHT -> false
            AppearanceMode.DARK -> true
            AppearanceMode.SYSTEM -> systemDark
        }

    fun isDark(context: Context): Boolean = runCatching {
        resolveDark(
            stored = prefs(context).getString(KEY_APPEARANCE, null),
            systemDark = isSystemDark(context),
        )
    }.getOrDefault(true)

    private fun isSystemDark(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    /** The user's accent preset, read from the same prefs the app writes. Widgets compose in their own
     *  process, so they cannot see the in-app snapshot state and read the stored value instead. */
    fun accent(context: Context): AccentColor = runCatching {
        AccentColor.fromStorage(prefs(context).getString(KEY_ACCENT, null))
    }.getOrDefault(AccentColor.ORANGE)

    /**
     * Whether the rendered appearance [lastDark]/[lastAccent] is stale against the current settings.
     * Missing (`null`) means the widget has never recorded a render, which admits a refresh once.
     */
    internal fun appearanceChanged(
        lastDark: Boolean?,
        lastAccent: String?,
        dark: Boolean,
        accent: AccentColor,
    ): Boolean = lastDark != dark || lastAccent != accent.storageValue

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
}

/**
 * Watches system configuration changes that the widget itself cannot receive.
 *
 * A widget is a RemoteViews snapshot composed on demand: Glance does not recompose it when the device
 * toggles Dark/Light mode, and `ACTION_CONFIGURATION_CHANGED` cannot be declared as a manifest filter.
 * Registering dynamically while the process is alive closes the immediate case (the app or a widget
 * update has our process running); the periodic refresh workers call
 * [WidgetSnapshotStore.refreshIfAppearanceChanged] as the durable backstop after process death.
 *
 * Every configuration change reaches the same comparison, so rotating the phone or changing font scale
 * does not redraw four widgets for an unchanged palette. The receiver is process-scoped by design.
 */
internal object WidgetAppearanceMonitor {

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            WidgetSnapshotStore.requestRefreshIfAppearanceChanged(context)
        }
    }

    @Volatile private var installed = false

    fun install(context: Context) {
        if (installed) return
        val app = context.applicationContext
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_CONFIGURATION_CHANGED)
        }
        runCatching {
            // The application context lives for the process lifetime, matching the receiver's scope.
            app.registerReceiver(receiver, filter)
            installed = true
        }
    }
}
