package com.noop.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.noop.R
import kotlin.math.roundToInt

// Shared widget chrome.
//
// Glance is a small subset of Compose (no border modifier, no theme), so the app's look is rebuilt from
// the same ingredients: a hairline frame drawn as a background, a mono/sans type scale, and segmented
// meters made from weighted boxes. Kept here so the four widgets cannot drift into four dialects.

/** The widget type roles, matching the app's: mono for labels and numbers, sans for prose. */
internal object WidgetType {
    fun overline(color: ColorProvider, size: TextUnit = 10.sp) = TextStyle(
        color = color,
        fontSize = size,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace,
    )

    fun number(size: TextUnit, color: ColorProvider) = TextStyle(
        color = color,
        fontSize = size,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
    )

    fun mono(size: TextUnit, color: ColorProvider) = TextStyle(
        color = color,
        fontSize = size,
        fontFamily = FontFamily.Monospace,
    )

    fun body(size: TextUnit, color: ColorProvider) = TextStyle(color = color, fontSize = size)
}

/**
 * Replace Glance's built-in failure layout with our localized fallback, painted from the same tokens
 * the widgets use. Shared by all four widgets so a composition error cannot leave a permanently black
 * card behind when the app is in Light mode.
 */
internal fun showWidgetCompositionError(context: Context, appWidgetId: Int) {
    runCatching {
        val dark = WidgetTheme.isDark(context)
        val rv = RemoteViews(context.packageName, R.layout.noop_widget_error)
        rv.setInt(
            R.id.widget_error_root,
            "setBackgroundColor",
            widgetSurfaceColor(dark).toArgb(),
        )
        rv.setInt(
            R.id.widget_error_root,
            "setTextColor",
            widgetTextSecondaryColor(dark).toArgb(),
        )
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
    }
}

/**
 * The widget surface with the app's one-pixel hairline frame: an outer hairline box, a one-dp inset,
 * then the surface and the content padding. Glance has no border modifier, so the frame is two nested
 * backgrounds. Padding is a parameter because the compact 3x1 card needs the taller vertical footing of
 * a one-row card rather than the chart widgets' breathing room.
 */
@Composable
internal fun WidgetFrame(
    dark: Boolean,
    modifier: GlanceModifier = GlanceModifier,
    horizontalPaddingDp: Int = 13,
    verticalPaddingDp: Int = 11,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = GlanceModifier.fillMaxSize().background(widgetHairline(dark)).then(modifier),
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize().background(widgetSurface(dark)).padding(1.dp),
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize().padding(
                    horizontal = horizontalPaddingDp.dp,
                    vertical = verticalPaddingDp.dp,
                ),
                content = content,
            )
        }
    }
}

/** Shared widget overline header; the heart-rate card passes its heart glyph, stress has none. */
@Composable
internal fun WidgetHeader(
    label: String,
    dark: Boolean,
    accent: ColorProvider,
    iconRes: Int? = null,
    showIcon: Boolean = true,
) {
    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
        if (iconRes != null && showIcon) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = null,
                modifier = GlanceModifier.width(14.dp).height(14.dp),
                colorFilter = ColorFilter.tint(accent),
            )
            Spacer(GlanceModifier.width(6.dp))
        }
        Text(
            text = label,
            style = WidgetType.overline(widgetTextPrimary(dark)),
            maxLines = 1,
        )
    }
}

/** Framed summary chip used beside the HR and stress headlines. */
@Composable
internal fun WidgetStatChip(text: String, dark: Boolean) {
    Box(modifier = GlanceModifier.background(widgetHairline(dark))) {
        Text(
            text = text,
            style = WidgetType.mono(11.sp, widgetTextPrimary(dark)),
            maxLines = 1,
            modifier = GlanceModifier
                .background(widgetSurfaceRaised(dark))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/** Centered time/mean footer shared by the chart widgets. */
@Composable
internal fun WidgetUpdatedLine(text: String, dark: Boolean) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
    ) {
        Text(
            text = text,
            style = WidgetType.mono(10.sp, widgetTextSecondary(dark)),
            maxLines = 1,
        )
    }
}

/** Honest empty-state line shared by the HR and stress cards when there is no reading yet. */
@Composable
internal fun WidgetEmptyMessage(
    text: String,
    dark: Boolean,
    size: TextUnit = 13.sp,
) {
    Text(
        text = text,
        style = WidgetType.mono(size, widgetTextSecondary(dark)),
        maxLines = 2,
    )
}

/**
 * One score column: a one-line overline label, a big tabular number and an optional square segmented
 * meter. A null score reads as "—" over an empty track, so an unscored cell is honest rather than a
 * broken zero. Labels are pinned to one line so localized long words cannot wrap into the number.
 */
@Composable
internal fun WidgetScoreCell(
    label: String,
    pct: Int?,
    dark: Boolean,
    accent: ColorProvider,
    valueSize: TextUnit,
    labelSize: TextUnit = 10.sp,
    segments: Int = 10,
    meterHeight: Dp = 3.dp,
    showMeter: Boolean = true,
    modifier: GlanceModifier = GlanceModifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = WidgetType.overline(widgetTextSecondary(dark), labelSize),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = pct?.toString() ?: "—",
            style = WidgetType.number(valueSize, widgetTextPrimary(dark)),
            maxLines = 1,
        )
        if (showMeter) {
            Spacer(modifier = GlanceModifier.height(3.dp))
            ScoreMeter(
                fraction = pct?.let { it / 100f },
                dark = dark,
                accent = accent,
                segments = segments,
                height = meterHeight,
            )
        }
    }
}

/**
 * A square segmented meter: [segments] equal blocks with one-dp gaps, the first [fraction] of them in
 * [accent] and the rest in the inset track. A null fraction fills nothing (the honest empty state).
 */
@Composable
internal fun ScoreMeter(
    fraction: Float?,
    dark: Boolean,
    accent: ColorProvider,
    segments: Int = 10,
    height: Dp = 3.dp,
    modifier: GlanceModifier = GlanceModifier,
) {
    val filled = fraction?.let { (it.coerceIn(0f, 1f) * segments).roundToInt() } ?: 0
    Row(
        modifier = modifier.fillMaxWidth().height(height),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        repeat(segments) { i ->
            Box(
                GlanceModifier
                    .defaultWeight()
                    .height(height)
                    .background(if (i < filled) accent else widgetSurfaceInset(dark)),
            ) {}
            if (i < segments - 1) Spacer(GlanceModifier.width(1.dp))
        }
    }
}
