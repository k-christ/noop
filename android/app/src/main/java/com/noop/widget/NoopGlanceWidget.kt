package com.noop.widget
import com.noop.ui.uiString

import androidx.compose.ui.res.stringResource
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.noop.R
import com.noop.ui.AccentColor
import com.noop.ui.MainActivity
import java.text.DateFormat
import java.util.Date
import com.noop.analytics.ClockFormat
import com.noop.ui.ClockPrefs

/**
 * Home-screen widget: today's three top scores (Rest · Charge · Effort, Charge centred), with live HR
 * and strap battery at a glance (#516). Renders purely from the [WidgetSnapshotStore] SharedPreferences
 * snapshot — no BLE, no DB — so it costs nothing and survives process death. Tapping anywhere opens the
 * app. Each score is honest-null ("—") until NOOP has scored it; it never fabricates a number.
 *
 * Colours mirror the industrial monochrome palette (neutral surface / text tiers) through
 * [WidgetPalette], because Glance composes outside our Compose theme.
 */
class NoopGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // A corrupt pref must degrade to the empty-state widget, not throw mid-provide.
        val snap = runCatching { WidgetSnapshotStore.load(context) }.getOrDefault(WidgetSnapshot())
        // Follow the app's Light/Dark/System theme (read straight from noop_prefs; the widget runs in a
        // separate process so it can't see the in-app snapshot state). System resolves off the device's
        // night-mode config. Any failure degrades to dark (the historical default).
        val dark = WidgetTheme.isDark(context)
        val accent = WidgetTheme.accent(context)
        provideContent { WidgetContent(snap, dark, accent) }
    }

    /** Defence-in-depth, NOT a crash fix: Glance 1.1.0's default already contains composition errors
     *  (it renders its built-in error layout; verified in bytecode while investigating #82 — which we
     *  could not reproduce). This override only swaps that generic layout for our own friendlier one.
     *  The widget heals on the next successful push. */
    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable,
    ) {
        runCatching {
            val rv = android.widget.RemoteViews(context.packageName, R.layout.noop_widget_error)
            android.appwidget.AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
        }
    }
}

@Composable
private fun WidgetContent(snap: WidgetSnapshot, dark: Boolean, accent: AccentColor) {
    val textPrimary = widgetTextPrimary(dark)
    val textSecondary = widgetTextSecondary(dark)
    val accentColor = widgetAccent(dark, accent)
    WidgetFrame(dark) {
        // The three top scores in one row, Charge centred + enlarged (the app's hero order Rest · Charge ·
        // Effort). Each cell is honest-null until that score exists — never a fabricated number. (#516)
        // When none of the three has a value, say so once instead of drawing three bare dashes: a row of
        // "—" looked like a broken widget, not an honest "nothing scored yet".
        val hasAnyScore = snap.restPct != null || snap.recoveryPct != null || snap.effortPct != null
        if (hasAnyScore) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.Bottom,
            ) {
                ScoreCell(
                    label = uiString(R.string.l10n_noop_glance_widget_rest_cbaaa181),
                    pct = snap.restPct,
                    valueSize = 22.sp,
                    dark = dark,
                    accent = accentColor,
                    modifier = GlanceModifier.defaultWeight(),
                )
                ScoreCell(
                    label = uiString(R.string.l10n_noop_glance_widget_charge_49a8cb83),
                    pct = snap.recoveryPct,
                    valueSize = 28.sp,
                    dark = dark,
                    accent = accentColor,
                    modifier = GlanceModifier.defaultWeight(),
                )
                ScoreCell(
                    label = uiString(R.string.l10n_noop_glance_widget_effort_660752e7),
                    pct = snap.effortPct,
                    valueSize = 22.sp,
                    dark = dark,
                    accent = accentColor,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
        } else {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = uiString(R.string.widget_no_scores_yet),
                    style = WidgetType.mono(13.sp, textSecondary),
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        // The heart and battery are decorative vector masks; the number beside each carries the
        // spoken label (name + unit, plus "live" when the reading is fresh), so TalkBack never gets a
        // bare number. (#1799)
        //
        // Built here rather than inside the semantics lambda. uiString would resolve there too - it is a
        // plain function over the Application resources, not a composable - but #571 recorded that the
        // i18n audit cannot see copy assigned inside a semantics {} lambda, so a literal written there
        // would pass CI and ship English to every locale. Keeping the lookup outside puts it where the
        // audit can see it.
        val hrLabel = uiString(R.string.l10n_noop_glance_widget_heart_rate_410aa15c)
        val batteryLabel = uiString(R.string.l10n_noop_glance_widget_strap_battery_a6c7f09c)
        // The stale/live distinction is drawn ONLY by dimming the text below, which is a colour-only
        // channel: TalkBack, and anyone who cannot perceive the dim, was told a carried-over reading was
        // current. Marked on the LIVE side rather than the stale one, so a stale value simply carries no
        // claim instead of needing a word for it - and because "live" already exists in all seven
        // locales as the Today sync chip, so this adds no new copy to translate.
        val liveSuffix =
            if (snap.heartRateStale) "" else " " + uiString(R.string.l10n_today_screen_sync_chip_live_98aadb37)
        val hrDescription = snap.heartRate
            ?.let { "$hrLabel ${uiString(R.string.l10n_today_screen_value_bpm_8f3a90c3, it)}$liveSuffix" }
            ?: hrLabel
        val batteryDescription = snap.batteryPct
            ?.let { "$batteryLabel ${uiString(R.string.l10n_today_screen_pct_ee63e247, it)}" }
            ?: batteryLabel
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Glyphs are real vector masks, not emoji: the heart and battery tint with the text
            // and TalkBack gets the labelled description beside them.
            Image(
                provider = ImageProvider(R.drawable.ic_stat_heart),
                contentDescription = null,
                modifier = GlanceModifier.width(12.dp).height(12.dp),
                // Dim a carried-over reading so a stale HR can't masquerade as a live one.
                colorFilter = ColorFilter.tint(if (snap.heartRateStale) textSecondary else textPrimary),
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
                text = snap.heartRate?.toString() ?: "-",
                style = WidgetType.mono(13.sp, if (snap.heartRateStale) textSecondary else textPrimary),
                modifier = GlanceModifier.semantics { contentDescription = hrDescription },
            )
            Spacer(modifier = GlanceModifier.width(10.dp))
            Image(
                provider = ImageProvider(R.drawable.ic_widget_strap_battery),
                contentDescription = null,
                modifier = GlanceModifier.width(12.dp).height(12.dp),
                colorFilter = ColorFilter.tint(textPrimary),
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
                text = snap.batteryPct?.let { "$it%" } ?: "-",
                style = WidgetType.mono(13.sp, textPrimary),
                modifier = GlanceModifier.semantics { contentDescription = batteryDescription },
            )
        }
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = when {
                snap.connected -> uiString(R.string.recording_chip_title_connected)
                snap.updatedAtMs > 0L ->
                    java.text.SimpleDateFormat(   // #1821: the reader's chosen clock
                        ClockFormat.hourMinutePattern(ClockPrefs.uses24Hour(androidx.glance.LocalContext.current)),
                        java.util.Locale.getDefault(),
                    ).format(Date(snap.updatedAtMs))
                else -> uiString(R.string.widget_open_to_connect)
            },
            style = WidgetType.mono(11.sp, textSecondary),
        )
    }
}

/** One score column: an overline label, a big tabular number and a square segmented meter. A null score
 *  reads as "—" over an empty track, so an unscored cell is honest rather than a broken zero. */
@Composable
private fun ScoreCell(
    label: String,
    pct: Int?,
    valueSize: TextUnit,
    dark: Boolean,
    accent: ColorProvider,
    modifier: GlanceModifier = GlanceModifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = WidgetType.overline(widgetTextSecondary(dark)),
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = pct?.toString() ?: "—",
            style = WidgetType.number(valueSize, widgetTextPrimary(dark)),
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        ScoreMeter(
            fraction = pct?.let { it / 100f },
            dark = dark,
            accent = accent,
            segments = 10,
        )
    }
}
