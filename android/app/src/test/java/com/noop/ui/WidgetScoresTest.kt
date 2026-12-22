package com.noop.ui

import com.noop.data.DailyMetric
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Per-metric widget score resolution.
 *
 * The widget used to read all three cells from one recovery-gated anchor row. On a WHOOP 5/MG that
 * banks sleep and heart rate without ever producing a recovery score, that anchor was null and Rest
 * and Effort were blanked even though Today resolved them independently. These tests pin each metric
 * to its own freshest source, including the freshness cap on Rest and the future-day / pre-04:00
 * guards already carried by [widgetAnchorRow].
 */
class WidgetScoresTest {

    private fun day(
        key: String,
        recovery: Double? = null,
        sleepMin: Double? = null,
        efficiency: Double? = null,
        deepMin: Double? = null,
        remMin: Double? = null,
        strain: Double? = null,
    ) = DailyMetric(
        deviceId = "my-whoop",
        day = key,
        recovery = recovery,
        totalSleepMin = sleepMin,
        efficiency = efficiency,
        deepMin = deepMin,
        remMin = remMin,
        strain = strain,
    )

    /** A scored night: 8 h asleep at 90% efficiency with 20% deep and 25% REM = 91 Rest. */
    private fun scoredNight(key: String, strain: Double? = null, recovery: Double? = null) = day(
        key = key,
        recovery = recovery,
        sleepMin = 480.0,
        efficiency = 0.9,
        deepMin = 96.0,
        remMin = 120.0,
        strain = strain,
    )

    @Test
    fun missingRecovery_doesNotBlankRestOrEffort() {
        val days = listOf(scoredNight("2026-12-22", strain = 42.0, recovery = null))

        val scores = widgetScores(days, logicalKey = "2026-12-22", localKey = "2026-12-22")

        assertNull(scores.recoveryPct)
        assertNull(scores.recoveryDay)
        assertEquals(91, scores.restPct)
        assertEquals("2026-12-22", scores.restDay)
        assertEquals(42, scores.effortPct)
        assertEquals("2026-12-22", scores.effortDay)
    }

    @Test
    fun eachMetric_resolvesFromItsOwnFreshestRow() {
        val days = listOf(
            day("2026-12-20", recovery = 73.0),
            scoredNight("2026-12-21", strain = 30.0),
            day("2026-12-22"),
        )

        val scores = widgetScores(days, logicalKey = "2026-12-22", localKey = "2026-12-22")

        assertEquals(73, scores.recoveryPct)
        assertEquals("2026-12-20", scores.recoveryDay)
        assertEquals(91, scores.restPct)
        assertEquals("2026-12-21", scores.restDay)
        assertEquals(30, scores.effortPct)
        assertEquals("2026-12-21", scores.effortDay)
    }

    @Test
    fun staleRestCarry_isDropped_whileRecoveryAndEffortStillCarry() {
        val days = listOf(
            scoredNight("2026-12-01", strain = 30.0, recovery = 80.0),
            day("2026-12-22"),
        )

        val scores = widgetScores(days, logicalKey = "2026-12-22", localKey = "2026-12-22")

        assertNull(scores.restPct)
        assertNull(scores.restDay)
        assertEquals(80, scores.recoveryPct)
        assertEquals(30, scores.effortPct)
    }

    @Test
    fun pre0400CarveOut_usesLocalBankedRowForRestAndEffort() {
        val days = listOf(
            day("2026-06-17", recovery = 71.0),
            scoredNight("2026-06-18", strain = 24.0),
        )

        val scores = widgetScores(days, logicalKey = "2026-06-17", localKey = "2026-06-18")

        assertEquals(71, scores.recoveryPct)
        assertEquals("2026-06-17", scores.recoveryDay)
        assertEquals(91, scores.restPct)
        assertEquals("2026-06-18", scores.restDay)
        assertEquals(24, scores.effortPct)
        assertEquals("2026-06-18", scores.effortDay)
    }

    @Test
    fun futureDatedRows_neverSurfaceInAnyCell() {
        val days = listOf(
            scoredNight("2026-06-18", strain = 60.0, recovery = 50.0),
            day("2026-06-19"),
            day("2026-07-12", recovery = 99.0, strain = 99.0, sleepMin = 480.0, efficiency = 0.9,
                deepMin = 96.0, remMin = 120.0),
        )

        val scores = widgetScores(days, logicalKey = "2026-06-19", localKey = "2026-06-19")

        assertEquals(50, scores.recoveryPct)
        assertEquals("2026-06-18", scores.recoveryDay)
        assertEquals(91, scores.restPct)
        assertEquals(60, scores.effortPct)
    }

    @Test
    fun futureOnlyBesidesToday_returnsNoScores() {
        val days = listOf(
            day("2026-06-19"),
            scoredNight("2026-07-12", strain = 99.0, recovery = 99.0),
        )

        val scores = widgetScores(days, logicalKey = "2026-06-19", localKey = "2026-06-19")

        assertNull(scores.recoveryPct)
        assertNull(scores.restPct)
        assertNull(scores.effortPct)
        assertNull(scores.recoveryDay)
        assertNull(scores.restDay)
        assertNull(scores.effortDay)
    }

    @Test
    fun emptyHistory_returnsNoScores() {
        val scores = widgetScores(emptyList(), logicalKey = "2026-06-19", localKey = "2026-06-19")

        assertEquals(WidgetScores(), scores)
    }
}
