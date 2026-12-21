package com.noop.ui

import com.noop.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// MARK: - Instrument primitives
//
// Square, flat, hard-edged replacements for the old liquid surfaces. No circles, no slosh, no glow:
// everything is a segmented meter, a flat trace, or a short opacity fade.

/**
 * A square hero meter panel. [value] is 0..1 (null = empty). For large sizes it paints a flat inset
 * panel with a tick-marked segmented bar along its bottom edge, leaving the centre clear for a hero
 * number overlaid by the caller. For compact sizes (< 72dp) it paints a small bottom-up fill block.
 */
@Composable
fun HeroMeter(
    value: Double?,
    tint: Color,
    animated: Boolean = true,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
) {
    val reduce = rememberReduceMotion()
    val target = (value ?: 0.0).coerceIn(0.0, 1.0).toFloat()
    val animatedFraction by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reduce) tween(0) else tween(durationMillis = 180, easing = Motion.easeOut),
        label = uiString(R.string.animation_label),
    )
    val frac = if (animated && !reduce) animatedFraction else target
    val interaction = remember { MutableInteractionSource() }
    val tapMod = if (onTap != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onTap,
        )
    } else Modifier

    Canvas(modifier = modifier.then(tapMod).clearAndSetSemantics {}) {
        val w = size.width
        val h = size.height
        val hair = 1.dp.toPx()
        val small = minOf(w, h) < 72.dp.toPx()

        drawRect(color = Palette.surfaceInset)
        drawRect(color = Palette.hairline, style = Stroke(width = hair))

        if (small) {
            val filled = h * frac
            drawRect(
                color = tint,
                topLeft = androidx.compose.ui.geometry.Offset(1.dp.toPx(), h - filled),
                size = androidx.compose.ui.geometry.Size(w - 2.dp.toPx(), (filled - 1.dp.toPx()).coerceAtLeast(0f)),
            )
            return@Canvas
        }

        // Tick marks along the top edge at quarter points.
        val tickLen = 6.dp.toPx()
        for (i in 0..4) {
            val x = (i / 4f) * (w - hair)
            drawRect(
                color = Palette.hairlineStrong,
                topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
                size = androidx.compose.ui.geometry.Size(hair, tickLen),
            )
        }

        // Bottom segmented meter with ticks.
        val barH = minOf(14.dp.toPx(), h * 0.12f)
        val pad = 14.dp.toPx()
        val barW = (w - pad * 2f).coerceAtLeast(1f)
        val barTop = h - pad - barH
        val gap = 2.dp.toPx()
        val segments = 24
        val segW = ((barW - gap * (segments - 1)) / segments).coerceAtLeast(1f)
        val filledSegments = (frac * segments).toInt()
        for (i in 0 until segments) {
            val x = pad + i * (segW + gap)
            drawRect(
                color = Palette.surfaceOverlay,
                topLeft = androidx.compose.ui.geometry.Offset(x, barTop),
                size = androidx.compose.ui.geometry.Size(segW, barH),
            )
            if (i < filledSegments) {
                drawRect(
                    color = tint,
                    topLeft = androidx.compose.ui.geometry.Offset(x, barTop),
                    size = androidx.compose.ui.geometry.Size(segW, barH),
                )
            }
        }
        // Tick marks above the bar at quarter points.
        for (i in 0..4) {
            val x = pad + (i / 4f) * (barW - hair)
            drawRect(
                color = Palette.hairlineStrong,
                topLeft = androidx.compose.ui.geometry.Offset(x, barTop - 5.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(hair, 5.dp.toPx()),
            )
        }
    }
}

/** A flat square segmented bar filled to [frac] (0..1). */
@Composable
fun MeterBar(
    frac: Double,
    tint: Color,
    height: Dp = 14.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val reduce = rememberReduceMotion()
    val target = frac.coerceIn(0.0, 1.0).toFloat()
    val animatedFraction by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reduce) tween(0) else tween(durationMillis = 180, easing = Motion.easeOut),
        label = uiString(R.string.animation_label),
    )
    val shown = if (animated && !reduce) animatedFraction else target
    Canvas(modifier = modifier.height(height).clearAndSetSemantics {}) {
        val w = size.width
        val h = size.height
        val gap = 2.dp.toPx()
        val segments = (w / (6.dp.toPx() + gap)).toInt().coerceAtLeast(1)
        val segW = ((w - gap * (segments - 1)) / segments).coerceAtLeast(1f)
        val filled = (shown * segments).toInt()
        for (i in 0 until segments) {
            val x = i * (segW + gap)
            drawRect(
                color = Palette.surfaceInset,
                topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
                size = androidx.compose.ui.geometry.Size(segW, h),
            )
            if (i < filled) {
                drawRect(
                    color = tint,
                    topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
                    size = androidx.compose.ui.geometry.Size(segW, h),
                )
            }
        }
    }
}

/** A flat monochrome live trace for a short series of heart-rate buckets. */
@Composable
fun LiveThread(
    bpm: List<Double>,
    tint: Color = Palette.accent,
    height: Dp = 96.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.height(height).clearAndSetSemantics {}) {
        if (bpm.size < 2) return@Canvas
        val finite = bpm.filter { it.isFinite() }
        if (finite.size < 2) return@Canvas
        val minV = finite.min()
        val maxV = finite.max()
        val pad = 4.dp.toPx()
        val w = size.width
        val h = size.height
        val span = (maxV - minV).takeIf { it > 0.0 } ?: 1.0
        val path = Path()
        var started = false
        bpm.forEachIndexed { i, raw ->
            if (!raw.isFinite()) return@forEachIndexed
            val x = pad + (i.toFloat() / (bpm.size - 1)) * (w - pad * 2f)
            val y = h - pad - ((raw - minV) / span * (h - pad * 2f)).toFloat()
            if (!started) {
                path.moveTo(x, y)
                started = true
            } else {
                path.lineTo(x, y)
            }
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Butt, join = StrokeJoin.Miter),
        )
        // Square endpoint marker on the last finite sample.
        val last = bpm.lastOrNull { it.isFinite() } ?: return@Canvas
        val lx = pad + ((bpm.indexOfLast { it.isFinite() }).toFloat() / (bpm.size - 1)) * (w - pad * 2f)
        val ly = h - pad - (((last - minV) / span) * (h - pad * 2f)).toFloat()
        drawRect(
            color = tint,
            topLeft = androidx.compose.ui.geometry.Offset(lx - 2.dp.toPx(), ly - 2.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(4.dp.toPx(), 4.dp.toPx()),
        )
    }
}

// MARK: - pressFeedback — short opacity dim on press

/** A flat press response: short fade to 72% opacity while pressed, no scale or bounce. */
fun Modifier.pressFeedback(interactionSource: InteractionSource): Modifier = composed {
    val reduced = rememberReduceMotion()
    val pressed by interactionSource.collectIsPressedAsState()
    val alpha by animateFloatAsState(
        targetValue = if (pressed) 0.72f else 1f,
        animationSpec = if (reduced) tween(0) else tween(durationMillis = 120, easing = Motion.easeOut),
        label = uiString(R.string.animation_label),
    )
    this.graphicsLayer { this.alpha = alpha }
}

/** A bare integer count-up over the app's Reduce-Motion-aware [CountUpText]. */
@Composable
fun CountUpNumber(
    value: Double,
    modifier: Modifier = Modifier,
    style: TextStyle = NoopType.number(26f),
    color: Color = Palette.textPrimary,
) {
    CountUpText(
        value = value,
        format = { "${Math.round(it)}" },
        style = style,
        color = color,
        modifier = modifier,
    )
}
