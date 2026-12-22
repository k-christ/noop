package com.noop.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxWidth
import com.noop.R
import com.noop.ui.AccentColor
import com.noop.ui.MainActivity
import com.noop.ui.uiString

/**
 * Compact home-screen score widget (target 3x1): Rest, Charge and Effort only, sized so the three
 * one-line labels fit without wrapping. Live heart rate and strap battery belong to the standard 4x2
 * card and the heart-rate widget, not squeezed into a one-row card.
 */
class NoopCompactGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = runCatching { WidgetSnapshotStore.load(context) }.getOrDefault(WidgetSnapshot())
        val dark = WidgetTheme.isDark(context)
        val accent = WidgetTheme.accent(context)
        provideContent { CompactWidgetContent(snap, dark, accent) }
    }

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
private fun CompactWidgetContent(snap: WidgetSnapshot, dark: Boolean, accent: AccentColor) {
    val size = LocalSize.current
    val layout = WidgetLayout.compactScore(size.width.value, size.height.value)
    val accentColor = widgetAccent(dark, accent)
    WidgetFrame(
        dark,
        modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>()),
        horizontalPaddingDp = 10,
        verticalPaddingDp = 5,
    ) {
        val hasAnyScore = snap.restPct != null || snap.recoveryPct != null || snap.effortPct != null
        if (hasAnyScore) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.Bottom,
            ) {
                WidgetScoreCell(
                    label = uiString(R.string.l10n_noop_compact_glance_widget_rest_cbaaa181),
                    pct = snap.restPct,
                    dark = dark,
                    accent = accentColor,
                    valueSize = layout.valueSizeSp.sp,
                    labelSize = layout.labelSizeSp.sp,
                    segments = 8,
                    meterHeight = 2.dp,
                    showMeter = layout.showMeters,
                    modifier = GlanceModifier.defaultWeight(),
                )
                WidgetScoreCell(
                    label = uiString(R.string.l10n_noop_compact_glance_widget_charge_49a8cb83),
                    pct = snap.recoveryPct,
                    dark = dark,
                    accent = accentColor,
                    valueSize = layout.valueSizeSp.sp,
                    labelSize = layout.labelSizeSp.sp,
                    segments = 8,
                    meterHeight = 2.dp,
                    showMeter = layout.showMeters,
                    modifier = GlanceModifier.defaultWeight(),
                )
                WidgetScoreCell(
                    label = uiString(R.string.l10n_noop_compact_glance_widget_effort_660752e7),
                    pct = snap.effortPct,
                    dark = dark,
                    accent = accentColor,
                    valueSize = layout.valueSizeSp.sp,
                    labelSize = layout.labelSizeSp.sp,
                    segments = 8,
                    meterHeight = 2.dp,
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
                    size = 12.sp,
                )
            }
        }
    }
}
