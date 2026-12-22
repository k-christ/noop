package com.noop.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.Text
import androidx.glance.unit.ColorProvider
import com.noop.R
import com.noop.analytics.ClockFormat
import com.noop.ui.AccentColor
import com.noop.ui.ClockPrefs
import com.noop.ui.MainActivity
import com.noop.ui.uiString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Home-screen score widget (target 4x2): today's three top scores (Rest · Charge · Effort, Charge
 * centred), with heart rate and strap battery below and a status line. Renders purely from the
 * [WidgetSnapshotStore] SharedPreferences snapshot — no BLE, no DB — so it costs nothing and survives
 * process death. Tapping anywhere opens the app. Each score is honest-null ("—") until poop has scored
 * it; it never fabricates a number.
 *
 * The compact 3x1 widget is the scores-only sibling; this standard card keeps the live HR/battery and
 * connection detail. Layout decisions come from [WidgetLayout] so a resized card drops decoration
 * before it lets labels collide.
 */
class NoopGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // A corrupt pref must degrade to the empty-state widget, not throw mid-provide.
        val snap = runCatching { WidgetSnapshotStore.load(context) }.getOrDefault(WidgetSnapshot())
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
        showWidgetCompositionError(context, appWidgetId)
    }
}

@Composable
private fun WidgetContent(snap: WidgetSnapshot, dark: Boolean, accent: AccentColor) {
    val size = LocalSize.current
    val layout = WidgetLayout.standardScore(size.width.value, size.height.value)
    val textPrimary = widgetTextPrimary(dark)
    val textSecondary = widgetTextSecondary(dark)
    val accentColor = widgetAccent(dark, accent)
    WidgetFrame(
        dark,
        modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>()),
        horizontalPaddingDp = 12,
        verticalPaddingDp = 8,
    ) {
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
                WidgetScoreCell(
                    label = uiString(R.string.l10n_noop_glance_widget_rest_cbaaa181),
                    pct = snap.restPct,
                    dark = dark,
                    accent = accentColor,
                    valueSize = layout.restValueSizeSp.sp,
                    labelSize = layout.labelSizeSp.sp,
                    segments = 10,
                    showMeter = layout.showMeters,
                    modifier = GlanceModifier.defaultWeight(),
                )
                WidgetScoreCell(
                    label = uiString(R.string.l10n_noop_glance_widget_charge_49a8cb83),
                    pct = snap.recoveryPct,
                    dark = dark,
                    accent = accentColor,
                    valueSize = layout.chargeValueSizeSp.sp,
                    labelSize = layout.labelSizeSp.sp,
                    segments = 10,
                    showMeter = layout.showMeters,
                    modifier = GlanceModifier.defaultWeight(),
                )
                WidgetScoreCell(
                    label = uiString(R.string.l10n_noop_glance_widget_effort_660752e7),
                    pct = snap.effortPct,
                    dark = dark,
                    accent = accentColor,
                    valueSize = layout.restValueSizeSp.sp,
                    labelSize = layout.labelSizeSp.sp,
                    segments = 10,
                    showMeter = layout.showMeters,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
        } else {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                WidgetEmptyMessage(
                    text = uiString(R.string.widget_no_scores_yet),
                    dark = dark,
                    size = 13.sp,
                )
            }
        }
        if (layout.showActivityRow) {
            Spacer(modifier = GlanceModifier.height(6.dp))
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
            Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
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
                    maxLines = 1,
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
                    maxLines = 1,
                    modifier = GlanceModifier.semantics { contentDescription = batteryDescription },
                )
            }
        }
        if (layout.showStatus) {
            if (layout.showActivityRow) Spacer(modifier = GlanceModifier.height(1.dp))
            Text(
                text = when {
                    snap.connected -> uiString(R.string.recording_chip_title_connected)
                    snap.updatedAtMs > 0L ->
                        SimpleDateFormat(   // #1821: the reader's chosen clock
                            ClockFormat.hourMinutePattern(ClockPrefs.uses24Hour(LocalContext.current)),
                            Locale.getDefault(),
                        ).format(Date(snap.updatedAtMs))
                    else -> uiString(R.string.widget_open_to_connect)
                },
                style = WidgetType.mono(11.sp, textSecondary),
                maxLines = 1,
            )
        }
    }
}
