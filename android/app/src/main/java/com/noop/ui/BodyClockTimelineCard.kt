package com.noop.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.noop.R
import com.noop.analytics.CircadianEngine
import kotlin.math.roundToInt

// MARK: - 24 h body-clock timeline (#1680)
//
// A horizontal 24-hour axis with two square lanes: the upper lane is where the body clock wanted the
// night, the lower lane is where it happened. Overlap is the whole message — the card exists so "was
// last night's timing right" is answerable at a glance.
//
// VOCABULARY. The caption measures sleepWindowOffsetHours — the distance between the two windows DRAWN —
// and NOT offsetVsScheduleMinutes, which compares the clock to the wearer's habitual schedule and is what
// the Health card already reports.

internal const val BODY_CLOCK_CANVAS_HEIGHT_DP = 76f
internal const val BODY_CLOCK_REF_LANE_TOP_DP = 6f
internal const val BODY_CLOCK_REF_LANE_HEIGHT_DP = 12f
internal const val BODY_CLOCK_ACTUAL_LANE_TOP_DP = 36f
internal const val BODY_CLOCK_ACTUAL_LANE_HEIGHT_DP = 20f
internal const val BODY_CLOCK_AXIS_BOTTOM_DP = 62f

/**
 * The timeline card. [actualBedHour] / [actualWakeHour] are the night's own clock hours (0..<24,
 * fractional), taken from the scored session by the caller.
 */
@Composable
fun BodyClockTimelineCard(
    estimate: CircadianEngine.PhaseEstimate,
    actualBedHour: Double,
    actualWakeHour: Double,
) {
    val hue = Palette.accent
    val durationHours = ((actualWakeHour - actualBedHour) % 24.0).let { if (it <= 0.0) it + 24.0 else it }
    // null exactly when the night's length is non-positive or a full day — the same input that would
    // draw a full-width bar with no ideal window beside it. Mirrors the Swift twin.
    val ideal = CircadianEngine.idealSleepWindow(estimate.tempMinHour, durationHours) ?: return
    val offsetHours = CircadianEngine.sleepWindowOffsetHours(estimate.tempMinHour, actualWakeHour)
    val alignment = alignmentText(offsetHours)
    val bedPainter = rememberVectorPainter(Icons.Filled.Bedtime)
    val timelineLabel = uiString(R.string.l10n_body_clock_dial_card_body_clock_dial_03cdbc31)

    NoopCard {
        Column(verticalArrangement = Arrangement.spacedBy(Metrics.gap)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Overline(uiString(R.string.l10n_body_clock_dial_card_body_clock_b0b9b988))
                Text(
                    uiString(R.string.l10n_body_clock_dial_card_last_night_against_your_clock_9183a37c),
                    style = NoopType.footnote,
                    color = Palette.textTertiary,
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BODY_CLOCK_CANVAS_HEIGHT_DP.dp)
                    .semantics { contentDescription = timelineLabel },
            ) {
                val w = size.width
                val hair = 1.dp.toPx()
                val refTop = BODY_CLOCK_REF_LANE_TOP_DP.dp.toPx()
                val refH = BODY_CLOCK_REF_LANE_HEIGHT_DP.dp.toPx()
                val actualTop = BODY_CLOCK_ACTUAL_LANE_TOP_DP.dp.toPx()
                val actualH = BODY_CLOCK_ACTUAL_LANE_HEIGHT_DP.dp.toPx()
                val axisBottom = BODY_CLOCK_AXIS_BOTTOM_DP.dp.toPx()

                fun xOf(hour: Double): Float = (hour / 24.0 * w).toFloat().coerceIn(0f, w)

                // Six-hour vertical rule + tick rail; midnight is the stronger anchor mark.
                var tick = 0.0
                while (tick <= 24.0) {
                    val x = (tick / 24.0 * w).toFloat().coerceIn(0f, w - hair)
                    val isMidnight = tick == 0.0 || tick == 24.0
                    drawRect(
                        color = if (isMidnight) Palette.hairlineStrong else Palette.hairline,
                        topLeft = Offset(x, 0f),
                        size = Size(hair, axisBottom + 6.dp.toPx()),
                    )
                    drawRect(
                        color = if (isMidnight) Palette.textSecondary else Palette.textTertiary.copy(alpha = 0.55f),
                        topLeft = Offset(x, axisBottom - (if (isMidnight) 6.dp.toPx() else 3.dp.toPx())),
                        size = Size(hair, if (isMidnight) 6.dp.toPx() else 3.dp.toPx()),
                    )
                    tick += 6.0
                }

                // Reference ("your clock") lane, then the actual night lane.
                drawRect(color = Palette.surfaceInset, topLeft = Offset(0f, refTop), size = Size(w, refH))
                drawRect(color = Palette.hairline, topLeft = Offset(0f, refTop), size = Size(w, refH), style = Stroke(hair))
                drawRect(color = Palette.surfaceInset, topLeft = Offset(0f, actualTop), size = Size(w, actualH))
                drawRect(color = Palette.hairline, topLeft = Offset(0f, actualTop), size = Size(w, actualH), style = Stroke(hair))

                clockWindowSegments(ideal.bedHour, ideal.wakeHour).forEach { (from, to) ->
                    val left = xOf(from)
                    val right = xOf(to)
                    drawRect(
                        color = Palette.hairlineStrong,
                        topLeft = Offset(left, refTop),
                        size = Size((right - left).coerceAtLeast(1f), refH),
                    )
                }
                clockWindowSegments(actualBedHour, actualWakeHour).forEach { (from, to) ->
                    val left = xOf(from)
                    val right = xOf(to)
                    drawRect(
                        color = hue,
                        topLeft = Offset(left, actualTop),
                        size = Size((right - left).coerceAtLeast(1f), actualH),
                    )
                }

                // Sleep-onset marker: a square tick on the actual lane plus the bed glyph above it.
                val onsetX = xOf(actualBedHour)
                drawRect(
                    color = Palette.onAccent,
                    topLeft = Offset((onsetX - hair).coerceIn(0f, w - hair), actualTop),
                    size = Size(hair * 2f, actualH),
                )
                val glyph = 12.dp.toPx()
                val glyphLeft = (onsetX - glyph / 2f).coerceIn(0f, (w - glyph).coerceAtLeast(0f))
                val glyphTop = actualTop - glyph - 4.dp.toPx()
                translate(left = glyphLeft, top = glyphTop) {
                    with(bedPainter) {
                        draw(Size(glyph, glyph), colorFilter = ColorFilter.tint(hue))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("00", "06", "12", "18", "24").forEach { label ->
                    Text(label, style = NoopType.captionNumber, color = Palette.textTertiary)
                }
            }

            TimelineLegend(hue)

            Text(alignment, style = NoopType.title2, color = Palette.textPrimary)

            CircadianEngine.chronotype(estimate)?.let { c ->
                Text(chronotypeText(c), style = NoopType.footnote, color = Palette.textTertiary)
            }
        }
    }
}

/** Which lane is which, with swatches matching the drawn fills. */
@Composable
private fun TimelineLegend(hue: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LegendItem(hue, label = uiString(R.string.l10n_body_clock_dial_card_last_night_6eaba4dd))
        Spacer(Modifier.width(14.dp))
        LegendItem(Palette.hairlineStrong, label = uiString(R.string.l10n_body_clock_dial_card_your_clock_1b91f5ee))
    }
}

@Composable
private fun LegendItem(colour: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 18.dp, height = 4.dp)
                .background(colour),
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = NoopType.footnote, color = Palette.textTertiary)
    }
}

/** A unix second as a fractional LOCAL clock hour. */
internal fun localClockHour(ts: Long): Double {
    val c = java.util.Calendar.getInstance()
    c.timeInMillis = ts * 1000L
    return c.get(java.util.Calendar.HOUR_OF_DAY) + c.get(java.util.Calendar.MINUTE) / 60.0
}

/**
 * Split a clock window into one or two segments on a linear 0..24 axis. Windows that cross midnight
 * return a head segment to 24 and a tail segment from 0. A full 24-hour window returns `[0, 24]`.
 */
internal fun clockWindowSegments(from: Double, to: Double): List<Pair<Double, Double>> {
    val start = ((from % 24.0) + 24.0) % 24.0
    val duration = ((to - from) % 24.0).let { if (it <= 1e-9) it + 24.0 else it }
    if (duration >= 24.0 - 1e-9) return listOf(0.0 to 24.0)
    val end = start + duration
    return if (end <= 24.0) {
        listOf(start to end)
    } else {
        listOf(start to 24.0, 0.0 to (end - 24.0))
    }
}

/**
 * Rounded to five minutes: the underlying phase is an activity fit, so a to-the-minute caption would imply
 * a precision the estimate does not carry.
 */
@Composable
private fun alignmentText(offsetHours: Double): String {
    val minutes = (offsetHours * 60 / 5).roundToInt() * 5
    if (kotlin.math.abs(minutes) < 30) return uiString(R.string.l10n_body_clock_dial_card_in_sync_with_your_body_clock_4b5181c8)
    val absMinutes = kotlin.math.abs(minutes)
    val amount = if (absMinutes >= 60) String.format(java.util.Locale.getDefault(), "%.1f h", absMinutes / 60.0) else "$absMinutes min"
    return if (minutes > 0) uiString(R.string.l10n_body_clock_dial_card_1_s_later_than_your_body_50b7d966, amount) else uiString(R.string.l10n_body_clock_dial_card_1_s_earlier_than_your_body_68877f50, amount)
}

@Composable
private fun chronotypeText(c: CircadianEngine.Chronotype): String = when (c) {
    CircadianEngine.Chronotype.MORNING -> uiString(R.string.l10n_body_clock_dial_card_morning_type_289dd7bf)
    CircadianEngine.Chronotype.INTERMEDIATE -> uiString(R.string.l10n_body_clock_dial_card_intermediate_type_a7b6b74c)
    CircadianEngine.Chronotype.EVENING -> uiString(R.string.l10n_body_clock_dial_card_evening_type_3e1ce111)
}
