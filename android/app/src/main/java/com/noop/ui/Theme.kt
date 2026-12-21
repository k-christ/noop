package com.noop.ui

import androidx.compose.ui.graphics.RectangleShape

import android.app.Activity
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.noop.R

// MARK: - Palette — industrial monochrome
//
// Neutral surfaces and text, one user-selectable accent, and two status colours. The legacy token
// names below remain as compatibility getters while screens migrate to the new semantic roles:
// every old rainbow ramp resolves to an accent/neutral step, never to a second hue.

object Palette {

    internal var active by mutableStateOf(DarkTokens)

    /** True when the light scheme is active. */
    val isLight: Boolean get() = active === LightTokens
    val isDark: Boolean get() = !isLight

    // Surfaces.
    val surfaceBase get() = active.surfaceBase
    val surfaceRaised get() = active.surfaceRaised
    val surfaceOverlay get() = active.surfaceOverlay
    val surfaceInset get() = active.surfaceInset
    val hairline get() = active.hairline
    val hairlineStrong get() = active.hairlineStrong

    // Text.
    val textPrimary get() = active.textPrimary
    val textSecondary get() = active.textSecondary
    val textTertiary get() = active.textTertiary

    // Legacy hero roles now resolve to ordinary neutral surfaces.
    val heroFill get() = active.surfaceRaised
    val heroBorder get() = active.hairline
    val onDarkSecondary = Color(0xFFA3A3A3)

    // Accent — one preset at a time. `accent` is the readable text/icon tone; `accentFill` is the
    // solid fill for primary actions and active indicators; `onAccent` sits on that fill.
    val accentFill get() = AccentPrefs.color.fill
    val onAccent: Color = Color(0xFF0A0A0A)
    val accent get() = AccentPrefs.color.let { if (isLight) it.lightText else it.darkText }
    val accentHover get() = if (isLight) AccentPrefs.color.lightText else AccentPrefs.color.fill
    val accentMuted get() = accentFill.copy(alpha = 0.14f)
    val focusRing get() = accent
    const val disabledOpacity = 0.45f

    // Legacy glow token is no longer used for any visual effect.
    val glowAmbient get() = active.surfaceBase

    // Recovery / Charge ramp: neutral → accent.
    val recovery000 get() = active.textTertiary
    val recovery030 get() = active.textSecondary
    val recovery055 get() = active.textSecondary
    val recovery078 get() = accent
    val recovery100 get() = accent

    val recoveryStops: List<Pair<Float, Color>>
        get() = listOf(0.00f to recovery000, 0.55f to recovery055, 1.00f to recovery100)

    // Strain / Effort ramp: neutral → accent.
    val strain000 get() = active.textTertiary
    val strain033 get() = active.textSecondary
    val strain066 get() = active.textSecondary
    val strain100 get() = accent

    val strainStops: List<Pair<Float, Color>>
        get() = listOf(0.00f to strain000, 0.50f to strain055, 1.00f to strain100)

    private val strain055 get() = active.textSecondary

    // Sleep stages: four neutral/accent steps, ordered by depth.
    val sleepAwake get() = active.textTertiary
    val sleepLight get() = active.textSecondary
    val sleepDeep get() = active.textPrimary
    val sleepREM get() = accent

    // HR zones: neutral steps with the top zone in the accent.
    val zone1 get() = active.textTertiary
    val zone2 get() = active.textSecondary
    val zone3 get() = active.textSecondary
    val zone4 get() = accentFill.copy(alpha = 0.72f)
    val zone5 get() = accent

    val hrZones: List<Color> get() = listOf(zone1, zone1, zone2, zone3, zone4, zone5)

    // Status — positive/critical are the only extra hues. Warning is represented by the accent.
    val statusPositive get() = active.statusPositive
    val statusWarning get() = accent
    val statusCritical get() = active.statusCritical

    // Per-metric accents all resolve to the single accent.
    val metricCyan get() = accent
    val metricPurple get() = accent
    val metricAmber get() = accent
    val metricRose get() = accent

    // Domain colour worlds differ by label, not by hue.
    val chargeColor get() = accent
    val chargeDeep get() = active.textSecondary
    val chargeBright get() = accent
    val chargeGlow get() = accent

    val effortColor get() = accent
    val effortDeep get() = active.textSecondary
    val effortBright get() = accent
    val effortGlow get() = accent

    val restColor get() = accent
    val restDeep get() = active.textSecondary
    val restBright get() = accent
    val restGlow get() = accent
    val restLine get() = accent

    val stressColor get() = accent
    val stressDeep get() = active.textSecondary
    val stressBright get() = accent
    val stressGlow get() = accent


    // Legacy scenic/card/gold/titanium roles mapped onto neutral surfaces and the accent.
    val scenicCenter get() = active.surfaceBase
    val scenicEdge get() = active.surfaceBase
    val scenicStar get() = active.textSecondary
    val cardFillTop get() = active.surfaceRaised
    val cardFillBottom get() = active.surfaceRaised

    val gold get() = accent
    val goldLight get() = accentFill
    val goldDeep get() = accent
    val goldDeepText: Color = onAccent
    val signalYellow get() = accent

    val titaniumTop get() = active.textPrimary
    val titaniumMid get() = active.textSecondary
    val titaniumLow get() = active.textSecondary
    val titaniumDeep get() = active.textTertiary

    val tipCore get() = active.surfaceBase

    // MARK: - Sampling helpers

    private fun lerp(a: Color, b: Color, t: Float): Color {
        val tt = t.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * tt,
            green = a.green + (b.green - a.green) * tt,
            blue = a.blue + (b.blue - a.blue) * tt,
            alpha = a.alpha + (b.alpha - a.alpha) * tt,
        )
    }

    fun sample(stops: List<Pair<Float, Color>>, position: Float): Color {
        if (stops.isEmpty()) return Color.Transparent
        if (stops.size == 1) return stops.first().second
        val t = position.coerceIn(0f, 1f)
        var lower = stops.first()
        var upper = stops.last()
        for (i in 0 until stops.size - 1) {
            val a = stops[i]
            val b = stops[i + 1]
            if (t >= a.first && t <= b.first) {
                lower = a
                upper = b
                break
            }
        }
        val span = upper.first - lower.first
        val localT = if (span > 0f) (t - lower.first) / span else 0f
        return lerp(lower.second, upper.second, localT)
    }

    fun recoveryColor(score: Double): Color = sample(recoveryStops, (score / 100.0).toFloat())

    fun strainColor(strain: Double): Color = sample(strainStops, (strain / 100.0).toFloat())

    fun effortTint(fraction: Double): Color = sample(strainStops, fraction.coerceIn(0.0, 1.0).toFloat())

    fun recoveryState(score: Double): String = when {
        score < 25 -> "DEPLETED"
        score < 50 -> "LOW"
        score < 70 -> "MODERATE"
        score < 88 -> "PRIMED"
        else -> "PEAK"
    }

    fun hrZoneColor(zone: Int): Color = hrZones[zone.coerceIn(1, 5)]

}

// MARK: - DomainTheme — named score domains over the single accent world

enum class DomainTheme {
    Charge,
    Effort,
    Rest,
    Stress;

    val color: Color
        get() = when (this) {
            Charge -> Palette.chargeColor
            Effort -> Palette.effortColor
            Rest -> Palette.restColor
            Stress -> Palette.stressColor
        }

    val deep: Color
        get() = when (this) {
            Charge -> Palette.chargeDeep
            Effort -> Palette.effortDeep
            Rest -> Palette.restDeep
            Stress -> Palette.stressDeep
        }

    val bright: Color
        get() = when (this) {
            Charge -> Palette.chargeBright
            Effort -> Palette.effortBright
            Rest -> Palette.restBright
            Stress -> Palette.stressBright
        }

    val glow: Color get() = color


    val label: String get() = name
}

// MARK: - Motion

object Motion {
    const val durationFast = 180
    const val durationStandard = 300
    const val durationSlow = 900
    const val breathPeriodMs = 3200

    val easeOut: Easing = LinearOutSlowInEasing
    val easeInOut: Easing = FastOutSlowInEasing
    val drawIn: Easing = LinearOutSlowInEasing
    val interactive: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
}

// MARK: - Shared alpha tokens

object StrandAlpha {
    const val subtleLine = 0.60f
    const val selectedFill = 0.12f
    const val selectedBorder = 0.55f
    const val chartFillStrong = 0.28f
    const val chartFillSoft = 0.04f
    const val chartMarker = 0.35f
    const val chartShadow = 0.28f
    const val chartLabel = 0.95f
    const val unselectedBar = 0.88f
    const val warningFill = 0.12f
    const val warningBorder = 0.40f
}

// MARK: - Metrics — one spacing scale, square geometry

object Metrics {
    val space2 = 2.dp
    val space4 = 4.dp
    val space6 = 6.dp
    val space8 = 8.dp
    val space10 = 10.dp
    val space12 = 12.dp
    val space14 = 14.dp
    val space16 = 16.dp
    val space18 = 18.dp
    val space20 = 20.dp
    val space24 = 24.dp
    val space32 = 32.dp
    val space48 = 48.dp
    val sourceBadgeHeight = 18.dp
    val cardRadius = 0.dp
    val cornerXs = 0.dp
    val cornerSm = 0.dp
    val cornerBadge = 0.dp
    val cornerPill = 0.dp
    val cardPadding = 16.dp
    val gap = 12.dp
    val sectionGap = 24.dp
    val screenRowSpacing = 16.dp
    val screenPadding = 24.dp
    val tileHeight = 108.dp
    val chartHeight = 220.dp
    val dialogScrollableMaxHeight = 560.dp
    val divider = 1.dp
    val compactChartHeight = chartHeight - 90.dp
    val chartAxisLabelWidth = 40.dp
    val selectorTopUp = sectionGap - screenRowSpacing
    val iconButton = 36.dp
    val iconSmall = 18.dp
    val iconTiny = 12.dp
    val selectorPadding = 10.dp
    val selectorSpacing = 8.dp
    val sparkWidthWide = 48.dp
    val sparkWidth = 58.dp
    val sparkHeight = 22.dp
    val stageStripHeight = 34.dp
    val motionStripHeight = 40.dp
    val stageRowTrackHeight = 20.dp
    val stageRowCorner = 0.dp
    val stageRowPadH = 10.dp
    val stageRowPadV = 8.dp
    val stageSegMinWidth = 2.dp
    val stageSegCorner = 0.dp
    val stageInsightHeight = 36.dp
    val trendStripHeight = 120.dp
    val sparklineHeight = 28.dp
    val segmentBarHeight = 18.dp
    val legendSwatch = 9.dp
    val legendLineWidth = 14.dp
    val legendLineHeight = 3.dp
    val progressHeight = 10.dp
    val editorListMaxHeight = 390.dp
}

// MARK: - Typography — IBM Plex Sans + IBM Plex Mono

object NoopType {
    private val sans = FontFamily(
        Font(R.font.ibm_plex_sans_regular, FontWeight.Normal),
        Font(R.font.ibm_plex_sans_medium, FontWeight.Medium),
        Font(R.font.ibm_plex_sans_semibold, FontWeight.SemiBold),
        Font(R.font.ibm_plex_sans_bold, FontWeight.Bold),
    )
    private val monoFamily = FontFamily(
        Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
        Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
        Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
    )

    fun display(size: Float = 72f) = TextStyle(
        fontFamily = monoFamily, fontWeight = FontWeight.Bold, fontSize = size.sp,
        letterSpacing = displayTracking(size).sp, fontFeatureSettings = "tnum",
    )

    fun displayTracking(size: Float = 72f): Float = -size * 0.03f

    val title1 = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = (-0.4).sp)
    val title2 = TextStyle(fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, letterSpacing = (-0.2).sp)
    val headline = TextStyle(fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    val body = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 15.sp)
    val subhead = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 13.sp)
    val caption = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 12.sp)
    val footnote = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 11.sp)

    /** Overline: mono, medium, tracked, ALL-CAPS at use site. */
    val overline = TextStyle(
        fontFamily = monoFamily, fontWeight = FontWeight.Medium, fontSize = 10.sp,
        letterSpacing = 1.6.sp,
    )

    val mono = TextStyle(fontFamily = monoFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp)

    fun number(size: Float, weight: FontWeight = FontWeight.SemiBold) = TextStyle(
        fontFamily = monoFamily, fontWeight = weight, fontSize = size.sp, fontFeatureSettings = "tnum",
    )

    fun mono(size: Float, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = monoFamily, fontWeight = weight, fontSize = size.sp,
    )

    val bodyNumber = TextStyle(fontFamily = monoFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, fontFeatureSettings = "tnum")
    val captionNumber = TextStyle(fontFamily = monoFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, fontFeatureSettings = "tnum")
    val metricInline = number(15f)
    val chartValue = number(18f)
    val chartValueLarge = number(22f)
    val tileValue = number(24f)
    val tileValueLarge = number(26f)

    const val overlineTracking = 1.6f
}

// MARK: - Material3 bridge

internal fun noopColorScheme(t: PaletteTokens, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = Palette.accentFill,
        onPrimary = Palette.onAccent,
        primaryContainer = Palette.accentMuted,
        onPrimaryContainer = if (dark) Palette.accent else Palette.accent,
        secondary = t.textSecondary,
        onSecondary = t.surfaceBase,
        background = t.surfaceBase,
        onBackground = t.textPrimary,
        surface = t.surfaceRaised,
        onSurface = t.textPrimary,
        surfaceVariant = t.surfaceOverlay,
        onSurfaceVariant = t.textSecondary,
        outline = t.hairline,
        outlineVariant = t.hairlineStrong,
        error = t.statusCritical,
        onError = if (dark) Color(0xFF0A0A0A) else Color(0xFFFFFFFF),
    )
}

private val NoopMaterialTypography = Typography(
    displayLarge = NoopType.display(72f),
    titleLarge = NoopType.title1,
    titleMedium = NoopType.title2,
    titleSmall = NoopType.headline,
    bodyLarge = NoopType.body,
    bodyMedium = NoopType.subhead,
    bodySmall = NoopType.caption,
    labelLarge = NoopType.headline,
    labelMedium = NoopType.caption,
    labelSmall = NoopType.overline,
)

private val NoopShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp),
)

/**
 * NoopTheme — industrial monochrome, Light / Dark only. The chosen mode drives both `Palette.active`
 * and the Material scheme. The write is guarded + idempotent and happens before children compose.
 */
@Composable
fun NoopTheme(content: @Composable () -> Unit) {
    val dark = AppearancePrefs.mode == AppearanceMode.DARK
    val tokens = if (dark) DarkTokens else LightTokens
    if (Palette.active !== tokens) Palette.active = tokens

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (view.context as? Activity)?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }

    MaterialTheme(
        colorScheme = noopColorScheme(tokens, dark),
        typography = NoopMaterialTypography,
        shapes = NoopShapes,
        content = content,
    )
}
