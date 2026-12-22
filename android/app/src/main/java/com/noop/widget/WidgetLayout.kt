package com.noop.widget

/**
 * Responsive widget layout decisions, pure so JVM tests can pin them without a launcher.
 *
 * Glance reports the placed card through `LocalSize`, but that size is not knowable in tests and can
 * arrive unspecified on some hosts. The rule here is conservative: an unknown (`<= 0`) dimension shows
 * the full layout, while a genuinely small card drops optional decoration (scale, axis, chip, footer)
 * before it lets the text collide. Every widget keeps its core reading at every size.
 */
internal object WidgetLayout {

    /** Below either threshold a chart card is treated as compact: headline + trace, no scale/axis/chip. */
    const val CHART_COMPACT_WIDTH_DP = 220f
    const val CHART_COMPACT_HEIGHT_DP = 100f

    /** Below either threshold even the footer is dropped so the chart keeps the remaining height. */
    const val CHART_VERY_COMPACT_WIDTH_DP = 170f
    const val CHART_VERY_COMPACT_HEIGHT_DP = 78f

    private fun known(widthDp: Float, heightDp: Float): Boolean =
        widthDp.isFinite() && heightDp.isFinite() && widthDp > 0f && heightDp > 0f

    data class ChartLayout(
        val compact: Boolean,
        val showHeaderIcon: Boolean,
        val showStatChip: Boolean,
        val showScale: Boolean,
        val showTimeAxis: Boolean,
        val showFooter: Boolean,
        val valueSizeSp: Float,
    )

    fun chart(widthDp: Float, heightDp: Float): ChartLayout {
        val known = known(widthDp, heightDp)
        val compact = known && (widthDp < CHART_COMPACT_WIDTH_DP || heightDp < CHART_COMPACT_HEIGHT_DP)
        val veryCompact = known &&
            (widthDp < CHART_VERY_COMPACT_WIDTH_DP || heightDp < CHART_VERY_COMPACT_HEIGHT_DP)
        return ChartLayout(
            compact = compact,
            showHeaderIcon = !veryCompact,
            showStatChip = !compact,
            showScale = !compact,
            showTimeAxis = !compact,
            showFooter = !veryCompact,
            valueSizeSp = if (compact) 24f else 30f,
        )
    }

    data class ScoreLayout(
        val showActivityRow: Boolean,
        val showStatus: Boolean,
        val showMeters: Boolean,
        val restValueSizeSp: Float,
        val chargeValueSizeSp: Float,
        val labelSizeSp: Float,
    )

    /** Standard 4x2 score card. The HR/battery line and status survive resizing until the card is
     *  genuinely cramped; the scores themselves never go away. */
    fun standardScore(widthDp: Float, heightDp: Float): ScoreLayout {
        val known = known(widthDp, heightDp)
        val compact = known && (widthDp < 220f || heightDp < 105f)
        return ScoreLayout(
            showActivityRow = !known || (widthDp >= 170f && heightDp >= 86f),
            showStatus = !known || heightDp >= 96f,
            showMeters = !known || (widthDp >= 150f && heightDp >= 66f),
            restValueSizeSp = if (compact) 20f else 24f,
            chargeValueSizeSp = if (compact) 24f else 30f,
            labelSizeSp = if (compact) 9f else 10f,
        )
    }

    data class CompactScoreLayout(
        val showMeters: Boolean,
        val valueSizeSp: Float,
        val labelSizeSp: Float,
    )

    /** Compact 3x1 card: only the three scores, sized so a short label fits on one line per column. */
    fun compactScore(widthDp: Float, heightDp: Float): CompactScoreLayout {
        val known = known(widthDp, heightDp)
        val narrow = known && widthDp < 190f
        return CompactScoreLayout(
            showMeters = !known || heightDp >= 50f,
            valueSizeSp = if (narrow) 16f else 18f,
            labelSizeSp = if (narrow) 8f else 9f,
        )
    }
}
