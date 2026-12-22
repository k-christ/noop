package com.noop.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalGlanceId
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.Text
import androidx.glance.unit.ColorProvider
import com.noop.R
import com.noop.ui.AccentColor
import com.noop.ui.MainActivity
import com.noop.ui.uiString
import java.text.DateFormat
import java.util.Date

/**
 * Home-screen widget: the heart rate with the last [HrTrace.WINDOW_SEC] drawn as a trace (#1957).
 *
 * Renders purely from the [WidgetSnapshotStore] snapshot — no BLE, no DB. The snapshot merges live
 * samples with the banked history published by [HrWidgetRefreshWorker]; a live value inside its stale
 * cap wins, otherwise the newest point in the trace stands in dimmed. Tapping opens the app.
 *
 * The trace is an IMAGE because Glance compiles to RemoteViews, which cannot draw. [HrTrace] decides
 * where the ink goes and [HrTraceRenderer] puts it on a Bitmap; the labels around it stay Glance `Text`
 * so they remain crisp, themed and readable to TalkBack.
 *
 * Honest-blank throughout: no reading means the localized empty state and no chart, never a flat line
 * at zero. A trace with a single point draws a dot rather than nothing, because a widget placed this
 * minute has exactly one.
 */
class HrGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = runCatching { WidgetSnapshotStore.load(context) }.getOrDefault(WidgetSnapshot())
        val dark = WidgetTheme.isDark(context)
        val accent = WidgetTheme.accent(context)
        provideContent { HrWidgetContent(snap, dark, accent) }
    }

    /** Same defence as its siblings: swap Glance's built-in error layout for ours, themed from tokens. */
    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable,
    ) {
        showWidgetCompositionError(context, appWidgetId)
    }
}

private fun hrSurfaceColor(dark: Boolean) = widgetSurfaceColor(dark)
private fun hrTextPrimary(dark: Boolean) = widgetTextPrimary(dark)
private fun hrTextSecondary(dark: Boolean) = widgetTextSecondary(dark)

/** Card horizontal padding, both sides. The chart and the axis under it must subtract the SAME figure
 *  or the labels drift out of line with the trace they annotate. */
private const val HR_CARD_PADDING_DP = 28f

/** The bpm scale column plus its gap. Same reasoning: one number, read by both. */
private const val HR_SCALE_WIDTH_DP = 28f
private const val HR_SCALE_COLUMN_DP = HR_SCALE_WIDTH_DP + 6f

/**
 * The height the trace BITMAP is drawn at. The chart box takes the card's leftover height by weight,
 * so its real height is not knowable here. Chosen generously so the common case downscales; a compact
 * card uses a smaller budget because its trace slot is shorter and RemoteViews payload matters.
 */
private const val HR_CHART_TARGET_DP = 92f
private const val HR_CHART_COMPACT_TARGET_DP = 64f

/** The chart width for a given widget width — the one place that arithmetic happens. */
private fun hrChartWidthDp(widthDp: Float, showScale: Boolean): Float =
    (widthDp - HR_CARD_PADDING_DP - if (showScale) HR_SCALE_COLUMN_DP else 0f).coerceAtLeast(24f)

/** The trace tint: the user's accent preset, resolved for this widget process by [WidgetTheme]. */
private fun hrAccent(dark: Boolean, accent: AccentColor) = widgetAccentColor(dark, accent)

@Composable
private fun HrWidgetContent(snap: WidgetSnapshot, dark: Boolean, accent: AccentColor) {
    val size = LocalSize.current
    val layout = WidgetLayout.chart(size.width.value, size.height.value)
    val stats = HrTrace.stats(snap.hrSeries)
    val displayHr = snap.heartRate ?: snap.hrSeries.lastOrNull()?.bpm
    val stale = when {
        snap.heartRate != null -> snap.heartRateStale
        displayHr != null -> true
        else -> false
    }
    val hrLabel = uiString(R.string.l10n_noop_glance_widget_heart_rate_410aa15c)

    WidgetFrame(
        dark,
        modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>()),
        horizontalPaddingDp = 13,
        verticalPaddingDp = 9,
    ) {
        WidgetHeader(
            label = hrLabel,
            dark = dark,
            accent = ColorProvider(hrAccent(dark, accent)),
            iconRes = R.drawable.ic_stat_heart,
            showIcon = layout.showHeaderIcon,
        )
        Spacer(GlanceModifier.height(5.dp))

        if (displayHr == null && snap.hrSeries.isEmpty()) {
            WidgetEmptyMessage(
                text = uiString(R.string.widget_no_hr_yet),
                dark = dark,
                size = 13.sp,
            )
        } else {
            // Built OUT here, not inside the semantics lambda: #571 recorded that the i18n audit cannot
            // see copy assigned inside one, so a literal written there would ship English to every locale.
            val liveSuffix =
                if (stale) "" else " " + uiString(R.string.l10n_today_screen_sync_chip_live_98aadb37)
            val hrSpoken = displayHr
                ?.let {
                    "$hrLabel " + uiString(
                        R.string.l10n_today_screen_value_bpm_complete_ab58df4e,
                        it.toString(),
                        liveSuffix,
                    )
                }
                ?: hrLabel

            Row(verticalAlignment = Alignment.Vertical.Bottom) {
                Text(
                    text = displayHr?.toString() ?: "—",
                    style = WidgetType.number(
                        layout.valueSizeSp.sp,
                        if (stale) hrTextSecondary(dark) else hrTextPrimary(dark),
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.semantics { contentDescription = hrSpoken },
                )
                if (displayHr != null) {
                    Spacer(GlanceModifier.width(4.dp))
                    Text(
                        text = uiString(R.string.today_unit_bpm),
                        style = WidgetType.mono(12.sp, hrTextSecondary(dark)),
                        maxLines = 1,
                    )
                }
                if (layout.showStatChip && stats != null) {
                    Spacer(GlanceModifier.width(10.dp))
                    WidgetStatChip(
                        text = uiString(
                            R.string.l10n_hr_glance_widget_min_lo_max_hi_ef900e49,
                            stats.min,
                            stats.max,
                        ),
                        dark = dark,
                    )
                }
            }
        }

        // No series, no chart row at all. A fresh install or a quiet strap shows the shorter card rather
        // than a blank rectangle; an upgraded install with one live point draws its single dot.
        if (snap.hrSeries.isNotEmpty()) {
            val scaleShown = layout.showScale && stats != null && stats.max > stats.min
            Spacer(GlanceModifier.height(if (layout.compact) 4.dp else 6.dp))
            HrTraceImage(
                snap, dark, accent, widthDp = size.width.value, stats = stats,
                layout = layout, showScale = scaleShown,
                modifier = GlanceModifier.defaultWeight(),
            )
            if (layout.showTimeAxis) {
                HrTimeAxis(snap, dark, hasScale = scaleShown)
            }
        }

        if ((layout.showFooter || snap.heartRateStale) && snap.hrUpdatedAtMs > 0L) {
            Spacer(GlanceModifier.height(3.dp))
            val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(snap.hrUpdatedAtMs))
            WidgetUpdatedLine(
                text = uiString(R.string.l10n_hr_glance_widget_updated_time_1b5feedb, time),
                dark = dark,
            )
        }
    }
}

/**
 * The trace, plus the bpm scale down its right edge when the card has room for it.
 *
 * Bitmap construction is wrapped: an OOM or a hostile size must leave the widget without a chart, not
 * without a widget. `size.width` is the WIDGET's width, so the chart is sized from what the launcher
 * actually gave us rather than from a guess.
 */
@Composable
private fun HrTraceImage(
    snap: WidgetSnapshot,
    dark: Boolean,
    accent: AccentColor,
    widthDp: Float,
    stats: HrTrace.Stats?,
    layout: WidgetLayout.ChartLayout,
    showScale: Boolean,
    modifier: GlanceModifier,
) {
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
    // Identifies THIS placed widget, so the redundant-draw memo below cannot confuse two of them.
    val glanceInstance = LocalGlanceId.current.toString()
    // Leave room for the scale column only when it is actually drawn.
    val chartWidthDp = hrChartWidthDp(widthDp, showScale)
    // ONE box for both the geometry and the bitmap, so the trace cannot be drawn to coordinates the
    // bitmap has no room for.
    val targetDp = if (layout.compact) HR_CHART_COMPACT_TARGET_DP else HR_CHART_TARGET_DP
    val hPx = (targetDp * density).toInt().coerceAtLeast(1)
    val wPx = HrTrace.widestAtHeight((chartWidthDp * density).toInt(), hPx)

    // Measured, because "the widget drains the battery" was not decidable from an export: this is the
    // only widget that ships a BITMAP rather than a few KB of text, and nothing counted what that cost.
    val startedNs = System.nanoTime()
    val bmp = runCatching {
        HrTraceRenderer.render(
            points = HrTrace.points(snap.hrSeries, wPx.toFloat(), hPx.toFloat()),
            widthPx = wPx,
            heightPx = hPx,
            lineColor = hrAccent(dark, accent).toArgb(),
            fillTopColor = hrAccent(dark, accent).copy(alpha = 0.14f).compositeOver(hrSurfaceColor(dark)).toArgb(),
            backgroundColor = hrSurfaceColor(dark).toArgb(),
            strokePx = 2f * density,
        )
    }.getOrNull()
    if (bmp != null) {
        WidgetTelemetry.noteRender(
            bytes = wPx * hPx * HrTrace.BYTES_PER_PIXEL,
            elapsedMs = (System.nanoTime() - startedNs) / 1_000_000,
        )
        if (HrTraceSeen.repeat(glanceInstance, snap.hrSeries, wPx, hPx, dark)) {
            WidgetTelemetry.noteRedundantRender()
        }
    }

    Row(modifier = modifier.fillMaxWidth()) {
        Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight()) {
            if (bmp != null) {
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = null,
                    modifier = GlanceModifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds,
                )
            }
        }
        // A scale of one repeated number says nothing the headline has not: with no range there is
        // nothing to scale against, and 78/78/78 beside a flat line is three labels of noise.
        if (showScale && stats != null) {
            Spacer(GlanceModifier.width(6.dp))
            Column(
                modifier = GlanceModifier.width(HR_SCALE_WIDTH_DP.dp).fillMaxHeight(),
                horizontalAlignment = Alignment.Horizontal.End,
            ) {
                val ticks = HrTrace.bpmTicks(stats)
                val spoken = ticks.map { uiString(R.string.l10n_today_screen_value_bpm_8f3a90c3, it.toString()) }
                ticks.forEachIndexed { i, tick ->
                    Text(
                        text = tick.toString(),
                        style = WidgetType.mono(10.sp, hrTextSecondary(dark)),
                        maxLines = 1,
                        modifier = GlanceModifier.semantics { contentDescription = spoken[i] },
                    )
                    if (i < ticks.size - 1) Spacer(GlanceModifier.defaultWeight())
                }
            }
        }
    }
}

/**
 * The time labels under the trace: first, middle and last of the DATA (see [HrTrace.timeTicks]).
 * Spread with weighted spacers so the middle label sits over the middle of the chart whatever width
 * the launcher gave the widget. Formatted through the locale's short time format.
 */
@Composable
private fun HrTimeAxis(snap: WidgetSnapshot, dark: Boolean, hasScale: Boolean) {
    val ticks = HrTrace.timeTicks(snap.hrSeries)
    // Under a minute of history names one instant, and one label pinned to the left edge reads as a
    // stray rather than an axis — so the axis only appears once there is a span to label.
    if (ticks.size < 2) return
    val fmt = DateFormat.getTimeInstance(DateFormat.SHORT)
    Spacer(GlanceModifier.height(2.dp))
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        ticks.forEachIndexed { i, ts ->
            Text(
                text = fmt.format(Date(ts * 1000)),
                style = WidgetType.mono(9.sp, hrTextSecondary(dark)),
                maxLines = 1,
            )
            if (i < ticks.size - 1) Spacer(GlanceModifier.defaultWeight())
        }
        if (hasScale) Spacer(GlanceModifier.width(HR_SCALE_COLUMN_DP.dp))
    }
}
