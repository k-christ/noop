package com.noop.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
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
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlin.math.roundToInt

// Shared widget chrome.
//
// Glance is a small subset of Compose (no border modifier, no theme), so the app's look is rebuilt from
// the same ingredients: a hairline frame drawn as a background, a mono/sans type scale, and segmented
// meters made from weighted boxes. Kept here so the four widgets cannot drift into four dialects.

/** The widget type roles, matching the app's: mono for labels and numbers, sans for prose. */
internal object WidgetType {
    fun overline(color: ColorProvider) = TextStyle(
        color = color,
        fontSize = 10.sp,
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
 * The widget surface with the app's one-pixel hairline frame: an outer hairline box, a one-dp inset,
 * then the surface and the standard content padding. Glance has no border modifier, so the frame is
 * two nested backgrounds.
 */
@Composable
internal fun WidgetFrame(
    dark: Boolean,
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = GlanceModifier.fillMaxSize().background(widgetHairline(dark)).then(modifier),
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize().background(widgetSurface(dark)).padding(1.dp),
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize().padding(horizontal = 13.dp, vertical = 11.dp),
                content = content,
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
