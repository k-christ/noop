package com.noop.ui

import com.noop.data.WorkoutRow
import org.junit.Assert.assertEquals
import org.junit.Test

/** Pure source-union parity tests for the auto-workout candidate path. */
class AutoWorkoutNudgeSourceTest {

    private fun row(
        source: String,
        start: Long,
        end: Long = start + 100L,
        sport: String = "Running",
        avgHr: Int? = null,
        maxHr: Int? = null,
    ) = WorkoutRow(
        deviceId = source,
        startTs = start,
        endTs = end,
        sport = sport,
        source = source,
        avgHr = avgHr,
        maxHr = maxHr,
    )

    @Test fun shadowPoliciesIncludePublishedBaselineAndAlternatives() {
        assertEquals(listOf(10.0, 12.0, 15.0), autoDetectShadowPolicies())
    }

    @Test fun savedRowsIncludeTheStrapAndComputedSources() {
        val rows = mergeAutoDetectSavedRows(
            whoopRows = listOf(row("whoop-active", 100L)),
            computedRows = listOf(row("whoop-archived-noop", 300L, sport = "detected")),
        )

        assertEquals(listOf(100L, 300L), rows.map { it.startTs })
    }

    @Test fun shadowLabelsComeFromTheCrossSourceDeduplicatedRealSet() {
        val strap = row("manual", 100L, 200L, avgHr = 145, maxHr = 170)
        val legacyDetected = row("whoop-archived-noop", 300L, 400L, sport = "detected")
        val saved = mergeAutoDetectSavedRows(
            whoopRows = listOf(strap),
            computedRows = listOf(legacyDetected),
        )

        assertEquals(listOf(strap, legacyDetected), saved)
        assertEquals(listOf(100L to 200L), autoDetectLabelledSpans(saved))
    }
}
