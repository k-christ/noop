package com.noop.ui

import androidx.compose.ui.graphics.RectangleShape

import com.noop.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

// MARK: - Industrial Monochrome component system
//
// Flat surfaces, zero radius, one-pixel hairlines, no shadows, no gradients, no glows. Every screen
// composes from these primitives so the visual language stays consistent and cheap to draw.

// MARK: - Card surface + NoopCard

fun Modifier.frostedCardSurface(): Modifier = composed {
    // Flat raised surface + one-pixel hairline, zero radius.
    this.drawBehind {
        drawRect(color = Palette.surfaceRaised)
        drawRect(
            color = Palette.hairline,
            style = Stroke(width = Metrics.divider.toPx()),
        )
    }
}

@Composable
fun NoopCard(
    modifier: Modifier = Modifier,
    padding: Dp = Metrics.cardPadding,
    @Suppress("UNUSED_PARAMETER") tint: Color? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .frostedCardSurface()
            .padding(padding),
    ) {
        content()
    }
}

// MARK: - Notes

@Composable
fun DataPendingNote(title: String, body: String, modifier: Modifier = Modifier) {
    NoopCard(modifier = modifier, padding = Metrics.space16) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Metrics.space12),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                Icons.Filled.AutoGraph,
                contentDescription = null,
                tint = Palette.accent,
                modifier = Modifier.size(Metrics.iconSmall),
            )
            Column(verticalArrangement = Arrangement.spacedBy(Metrics.space6)) {
                Text(title, style = NoopType.headline, color = Palette.textPrimary)
                Text(body, style = NoopType.subhead, color = Palette.textSecondary)
            }
        }
    }
}

@Composable
fun SyncingHistoryNote(chunks: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Metrics.space8),
    ) {
        StatePill("Syncing strap history…", tone = StrandTone.Accent, pulsing = true)
        if (chunks > 0) {
            Text(
                uiString(R.string.l10n_components_chunks_chunks_pulled_cec186cf, chunks),
                style = NoopType.footnote,
                color = Palette.textSecondary,
            )
        }
    }
}

// MARK: - Labels

@Composable
fun Overline(text: String, modifier: Modifier = Modifier, color: Color = Palette.textSecondary) {
    Text(
        text = text.uppercase(),
        style = NoopType.overline,
        color = color,
        modifier = modifier,
    )
}

@Composable
fun SectionHeader(
    title: String,
    overline: String? = null,
    trailing: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (overline != null || trailing != null) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                if (overline != null) Overline(overline, modifier = Modifier.weight(1f))
                if (trailing != null) {
                    Text(trailing, style = NoopType.footnote, color = Palette.textSecondary)
                }
            }
        }
        Text(title, style = NoopType.title2, color = Palette.textPrimary)
    }
}

// MARK: - Status tone + dot

enum class StrandTone {
    Neutral, Accent, Positive, Warning, Critical;

    val color: Color
        get() = when (this) {
            Neutral -> Palette.textSecondary
            Accent -> Palette.accent
            Positive -> Palette.statusPositive
            Warning -> Palette.accent
            Critical -> Palette.statusCritical
        }
}

@Composable
fun ConnectionDot(
    tone: StrandTone = StrandTone.Positive,
    pulsing: Boolean = false,
    size: Dp = 9.dp,
    modifier: Modifier = Modifier,
) {
    // No infinite pulse: motion is limited to short fades/transitions.
    Box(
        modifier = modifier
            .size(size)
            .background(tone.color),
    )
}

// MARK: - Navigation rows

/**
 * One tappable row in a navigation list: accent glyph, label, trailing chevron. The shared row behind
 * the More page, the Health hub and the Settings index, so the three cannot drift into three subtly
 * different tap targets.
 */
@Composable
fun NavigationRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Palette.accent,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Metrics.space16, vertical = Metrics.space14),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Metrics.space14))
        Text(
            label,
            style = NoopType.body,
            color = Palette.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = Palette.textTertiary,
            modifier = Modifier.size(Metrics.iconSmall),
        )
    }
}

// MARK: - Chips

@Composable
fun StatePill(
    title: String,
    tone: StrandTone = StrandTone.Neutral,
    showsDot: Boolean = true,
    pulsing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shape = RectangleShape
    Row(
        modifier = modifier
            .background(Palette.surfaceInset)
            .border(Metrics.divider, tone.color.copy(alpha = 0.55f), shape)
            .padding(horizontal = Metrics.space8, vertical = Metrics.space4)
            .semantics { contentDescription = title },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Metrics.space6),
    ) {
        if (showsDot) ConnectionDot(tone = tone, pulsing = pulsing, size = Metrics.space6)
        Text(
            title,
            style = NoopType.overline.copy(letterSpacing = 0.4.sp),
            color = tone.color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SourceBadge(text: String, tint: Color = Palette.accent, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = Metrics.sourceBadgeHeight)
            .background(Palette.surfaceInset)
            .border(Metrics.divider, tint.copy(alpha = 0.55f))
            .padding(horizontal = Metrics.space8),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.uppercase(),
            style = NoopType.overline.copy(fontSize = 10.sp, letterSpacing = 0.5.sp),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TrendChip(text: String, color: Color = Palette.textTertiary, modifier: Modifier = Modifier) {
    val t = text.trim()
    val symbol = when {
        t.startsWith("+") || t.startsWith("▲") || t.lowercase().startsWith("up") -> "▲"
        t.startsWith("-") || t.startsWith("−") || t.startsWith("▼") || t.lowercase().startsWith("down") -> "▼"
        else -> null
    }
    Row(
        modifier = modifier
            .background(Palette.surfaceInset)
            .border(Metrics.divider, Palette.hairline)
            .padding(horizontal = Metrics.space6, vertical = Metrics.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Metrics.space2),
    ) {
        if (symbol != null) {
            Text(
                symbol,
                style = NoopType.captionNumber.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = color,
            )
        }
        Text(text, style = NoopType.captionNumber, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// MARK: - Auto-size value

@Composable
internal fun AutoSizeValue(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minScale: Float = 0.6f,
    textAlign: TextAlign = TextAlign.Start,
) {
    var scale by remember(text, style) { mutableStateOf(1f) }
    Text(
        text = text,
        color = color,
        style = style,
        fontSize = style.fontSize * scale,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        modifier = modifier,
        onTextLayout = { result ->
            val ellipsized = result.lineCount > 0 && result.isLineEllipsized(0)
            if (shouldShrinkValue(result.didOverflowWidth, ellipsized, scale, minScale)) {
                scale = maxOf(minScale, scale - 0.08f)
            }
        },
    )
}

internal fun shouldShrinkValue(
    didOverflowWidth: Boolean,
    lineEllipsized: Boolean,
    scale: Float,
    minScale: Float,
): Boolean = (didOverflowWidth || lineEllipsized) && scale > minScale

// MARK: - StatTile

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    accent: Color = Palette.textPrimary,
    delta: String? = null,
    deltaColor: Color = Palette.textTertiary,
    tint: Color? = null,
    compactDelta: Boolean = false,
) {
    NoopCard(modifier = modifier.height(Metrics.tileHeight), padding = Metrics.space14) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = Metrics.space4, height = Metrics.space12)
                        .background(accent),
                )
                Spacer(Modifier.width(Metrics.space6))
                Overline(label)
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AutoSizeValue(
                    value,
                    style = NoopType.tileValue,
                    color = Palette.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (delta != null) {
                    Spacer(Modifier.width(Metrics.space8))
                    TrendChip(
                        text = delta,
                        color = deltaColor,
                        modifier = if (compactDelta) Modifier.weight(1f, fill = false) else Modifier,
                    )
                }
            }
            if (caption != null) {
                Text(
                    caption,
                    style = NoopType.footnote,
                    color = Palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = Metrics.space2),
                )
            }
        }
    }
}

// MARK: - InsightCard

@Composable
fun InsightCard(
    category: String,
    status: String,
    detail: String,
    modifier: Modifier = Modifier,
    statusColor: Color = Palette.accent,
    tint: Color? = null,
) {
    NoopCard(modifier = modifier, padding = Metrics.space16) {
        Column(verticalArrangement = Arrangement.spacedBy(Metrics.space8)) {
            Overline(category)
            Text(status, style = NoopType.title1, color = statusColor)
            Text(detail, style = NoopType.subhead, color = Palette.textSecondary)
        }
    }
}

// MARK: - SegmentedPillControl (hard-edged segmented control)

@Composable
fun <T> SegmentedPillControl(
    items: List<T>,
    selection: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    adaptsToAvailableWidth: Boolean = false,
    enabled: (T) -> Boolean = { true },
    accessibilityLabel: String? = null,
) {
    val scrollsForLargeText = adaptsToAvailableWidth && LocalDensity.current.fontScale > 1f
    val usesEqualWidth = adaptsToAvailableWidth && !scrollsForLargeText
    val rangeScrollState = rememberScrollState()
    Row(
        modifier = modifier
            .selectableGroup()
            .then(if (accessibilityLabel != null) Modifier.semantics { contentDescription = accessibilityLabel } else Modifier)
            .then(if (scrollsForLargeText) Modifier.horizontalScroll(rangeScrollState) else Modifier)
            .then(if (usesEqualWidth) Modifier.fillMaxWidth() else Modifier)
            .height(36.dp)
            .background(Palette.surfaceInset)
            .border(Metrics.divider, Palette.hairline)
            .padding(Metrics.space4),
        horizontalArrangement = Arrangement.spacedBy(Metrics.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val selected = item == selection
            val itemEnabled = enabled(item)
            Box(
                modifier = Modifier
                    .then(if (usesEqualWidth) Modifier.weight(1f) else Modifier)
                    .fillMaxHeight()
                    .then(if (selected) Modifier.background(Palette.accentFill) else Modifier)
                    .selectable(
                        selected = selected,
                        enabled = itemEnabled,
                        role = Role.Tab,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(item) },
                    )
                    .padding(horizontal = if (usesEqualWidth) Metrics.space4 else Metrics.space12),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(item),
                    style = NoopType.captionNumber,
                    maxLines = if (adaptsToAvailableWidth) 1 else Int.MAX_VALUE,
                    overflow = if (adaptsToAvailableWidth) TextOverflow.Ellipsis else TextOverflow.Clip,
                    color = when {
                        selected -> Palette.onAccent
                        !itemEnabled -> Palette.textTertiary.copy(alpha = 0.45f)
                        else -> Palette.textSecondary
                    },
                )
            }
        }
    }
}

// MARK: - Square segmented meter (the hero score read-out)

/**
 * A hard-edged segmented meter with tick marks. Used for hero scores instead of circular gauges:
 * one track, filled segments in [tint], and a tick rule above the bar. [targetRange] optionally
 * highlights an optimal band in neutral ink.
 */
@Composable
fun SquareSegmentedMeter(
    fraction: Float,
    tint: Color,
    modifier: Modifier = Modifier,
    segments: Int = 20,
    height: Dp = Metrics.space12,
    targetRange: ClosedFloatingPointRange<Float>? = null,
    showsTicks: Boolean = true,
) {
    val frac = fraction.coerceIn(0f, 1f)
    val n = segments.coerceAtLeast(1)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height + if (showsTicks) Metrics.space6 else 0.dp)
            .clearAndSetSemantics {},
    ) {
        val tickH = if (showsTicks) Metrics.space6.toPx() else 0f
        val gap = 2.dp.toPx()
        val top = tickH
        val barH = size.height - tickH
        val w = size.width
        val segW = (w - gap * (n - 1)) / n

        // Track segments.
        for (i in 0 until n) {
            val x = i * (segW + gap)
            drawRect(
                color = Palette.surfaceInset,
                topLeft = Offset(x, top),
                size = Size(segW, barH),
            )
        }
        // Filled portion, snapped to full segments for a crisp instrument read.
        val filled = (frac * n).toInt()
        for (i in 0 until filled.coerceAtMost(n)) {
            val x = i * (segW + gap)
            drawRect(
                color = tint,
                topLeft = Offset(x, top),
                size = Size(segW, barH),
            )
        }
        // Target band marker under the bar.
        if (targetRange != null) {
            val start = targetRange.start.coerceIn(0f, 1f)
            val end = targetRange.endInclusive.coerceIn(0f, 1f)
            drawRect(
                color = Palette.hairlineStrong,
                topLeft = Offset(start * w, top + barH - 2.dp.toPx()),
                size = Size(((end - start) * w).coerceAtLeast(1f), 2.dp.toPx()),
            )
        }
        // Tick marks above the bar at quarter points and every fifth segment.
        if (showsTicks) {
            val tickCount = 4
            for (t in 0..tickCount) {
                val x = (t.toFloat() / tickCount) * (w - 1.dp.toPx())
                drawRect(
                    color = Palette.hairlineStrong,
                    topLeft = Offset(x, 0f),
                    size = Size(1.dp.toPx(), tickH - 1.dp.toPx()),
                )
            }
        }
    }
}

// MARK: - Score instrument (the square replacement for circular gauges)

/**
 * A hard-edged score instrument: an optional overline wordmark, a large tabular number, an optional
 * state/caption line, and a tick-marked square segmented meter. Below 72dp it collapses to a compact
 * square fill block for inline rows.
 */
@Composable
fun ScoreInstrument(
    fraction: Double,
    tint: Color,
    modifier: Modifier = Modifier,
    width: Dp = 200.dp,
    numberText: String? = null,
    captionText: String? = null,
    stateText: String? = null,
    supporting: String? = null,
    wordmark: String? = null,
    targetRange: ClosedFloatingPointRange<Float>? = null,
) {
    val frac = fraction.toFloat().coerceIn(0f, 1f)
    if (width < 72.dp) {
        Box(
            modifier = modifier.size(width).clearAndSetSemantics {},
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = Palette.surfaceInset)
                drawRect(
                    color = tint,
                    topLeft = Offset(0f, size.height * (1f - frac)),
                    size = Size(size.width, size.height * frac),
                )
                drawRect(
                    color = Palette.hairline,
                    style = Stroke(width = Metrics.divider.toPx()),
                )
            }
        }
        return
    }
    Column(
        modifier = modifier.width(width),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Metrics.space4),
    ) {
        if (wordmark != null) {
            Text(
                text = wordmark.uppercase(),
                style = NoopType.overline,
                color = Palette.accent,
            )
        }
        val numberStyle = NoopType.display((width.value * 0.34f).coerceIn(20f, 46f))
        if (numberText != null) {
            Text(
                text = numberText,
                style = numberStyle,
                color = Palette.textPrimary,
                maxLines = 1,
            )
        } else {
            // Reserve the number line so empty instruments keep the same height and baseline as
            // populated ones, and the overlays/meters never jump when data arrives.
            Text(
                text = "—",
                style = numberStyle,
                color = Color.Transparent,
                maxLines = 1,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        if (captionText != null) {
            Text(
                text = captionText,
                style = NoopType.footnote,
                color = Palette.textTertiary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (stateText != null) {
            Text(
                text = stateText,
                style = NoopType.overline,
                color = tint,
                textAlign = TextAlign.Center,
            )
        }
        SquareSegmentedMeter(
            fraction = frac,
            tint = tint,
            targetRange = targetRange,
            modifier = Modifier.fillMaxWidth(),
        )
        if (supporting != null) {
            Text(
                text = supporting,
                style = NoopType.footnote,
                color = Palette.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// MARK: - Screen scaffolds

@Composable
fun ScreenScaffold(
    title: String?,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    topPadding: Dp = Metrics.space24,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Palette.surfaceBase)
            .verticalScroll(rememberScrollState())
            .padding(
                start = Metrics.screenPadding,
                end = Metrics.screenPadding,
                top = topPadding,
                bottom = Metrics.space24,
            ),
        verticalArrangement = Arrangement.spacedBy(Metrics.screenRowSpacing),
    ) {
        if (title != null || subtitle != null) {
            Row(verticalAlignment = Alignment.Top) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(Metrics.space12))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Metrics.space2),
                ) {
                    if (title != null) Text(title, style = NoopType.title1, color = Palette.textPrimary)
                    if (subtitle != null) Text(subtitle, style = NoopType.subhead, color = Palette.textSecondary)
                }
                if (trailing != null) trailing()
            }
        }
        content()
    }
}

@Composable
fun LazyScreenScaffold(
    title: String?,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    topPadding: Dp = Metrics.space24,
    rowSpacing: Dp = Metrics.screenRowSpacing,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    val header: (@Composable () -> Unit)? =
        if (title != null || subtitle != null || leading != null || trailing != null) {
            {
                Row(verticalAlignment = Alignment.Top) {
                    if (leading != null) {
                        leading()
                        Spacer(Modifier.width(Metrics.space12))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Metrics.space2),
                    ) {
                        if (title != null) Text(title, style = NoopType.title1, color = Palette.textPrimary)
                        if (subtitle != null) Text(subtitle, style = NoopType.subhead, color = Palette.textSecondary)
                    }
                    if (trailing != null) trailing()
                }
            }
        } else null

    LazyColumn(
        modifier = modifier.fillMaxWidth().background(Palette.surfaceBase),
        state = listState,
        contentPadding = PaddingValues(
            start = Metrics.screenPadding,
            top = topPadding,
            end = Metrics.screenPadding,
            bottom = Metrics.space24,
        ),
        verticalArrangement = Arrangement.spacedBy(rowSpacing),
    ) {
        if (header != null) item { header() }
        content()
    }
}

// MARK: - Stepper field

@Composable
fun StepperField(
    value: String,
    accessibility: String,
    unit: String? = null,
    valueColor: Color = Palette.textPrimary,
    enabled: Boolean = true,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Metrics.space8),
        modifier = Modifier
            .semantics { contentDescription = accessibility }
            .alpha(if (enabled) 1f else Palette.disabledOpacity),
    ) {
        Text(
            value,
            style = NoopType.bodyNumber,
            color = valueColor,
            modifier = Modifier.widthIn(min = 44.dp),
        )
        if (unit != null) Text(unit, style = NoopType.caption, color = Palette.textTertiary)
        StepperButton(symbol = "−", onClick = onMinus, label = uiString(R.string.l10n_components_decrease_accessibility_df5f1511, accessibility), enabled = enabled)
        StepperButton(symbol = "+", onClick = onPlus, label = uiString(R.string.l10n_components_increase_accessibility_0949c0e9, accessibility), enabled = enabled)
    }
}

@Composable
fun StepperButton(symbol: String, onClick: () -> Unit, label: String, enabled: Boolean = true) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .background(Palette.surfaceInset)
            .border(Metrics.divider, Palette.hairline)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = NoopType.body.copy(fontWeight = FontWeight.SemiBold), color = Palette.textPrimary)
    }
}
