package com.noop.testcentre

import com.noop.ui.WidgetScores
import com.noop.widget.WidgetSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The diagnostics line that lets an exported log separate "the push never arrived" from "the
 * database has nothing to show" for the home-screen score widgets.
 */
class WidgetSnapshotLineTest {

    @Test
    fun `stored snapshot and resolved scores are both reported with their days`() {
        val line = AndroidDiagnostics.widgetSnapshotLine(
            stored = WidgetSnapshot(
                recoveryPct = null,
                restPct = 91,
                effortPct = 42,
                batteryPct = 64,
                updatedAtMs = 1_700_000_000_000L,
            ),
            resolved = WidgetScores(
                recoveryPct = null,
                restPct = 91,
                effortPct = 42,
                restDay = "2026-12-22",
                effortDay = "2026-12-22",
            ),
            updatedAgo = "4m ago",
            placed2x2 = 1,
            placedCompact = 0,
        )

        assertTrue(line.startsWith("Widget snapshot: stored recovery=none rest=91% effort=42% battery=64%"))
        assertTrue(line.contains("updated=4m ago"))
        assertTrue(line.contains("resolved recovery=none rest=91% (2026-12-22) effort=42% (2026-12-22)"))
        assertTrue(line.contains("placed 2x2=1 compact=0 (1 total)"))
    }

    @Test
    fun `empty stored snapshot with populated resolved scores points at the push`() {
        val line = AndroidDiagnostics.widgetSnapshotLine(
            stored = WidgetSnapshot(),
            resolved = WidgetScores(recoveryPct = 70, recoveryDay = "2026-12-21"),
            updatedAgo = null,
            placed2x2 = 0,
            placedCompact = 1,
        )

        assertTrue(line.contains("stored recovery=none rest=none effort=none battery=none updated=never"))
        assertTrue(line.contains("resolved recovery=70% (2026-12-21) rest=none effort=none"))
        assertTrue(line.contains("placed 2x2=0 compact=1 (1 total)"))
    }

    @Test
    fun `failed resolution and host lookup are stated as unknown rather than empty`() {
        val line = AndroidDiagnostics.widgetSnapshotLine(
            stored = WidgetSnapshot(),
            resolved = null,
            updatedAgo = null,
            placed2x2 = null,
            placedCompact = 0,
        )

        assertTrue(line.contains("resolved unavailable"))
        assertTrue(line.contains("placed unknown"))
    }

    @Test
    fun `line uses no em-dash`() {
        val line = AndroidDiagnostics.widgetSnapshotLine(
            stored = WidgetSnapshot(),
            resolved = null,
            updatedAgo = null,
            placed2x2 = null,
            placedCompact = null,
        )

        assertFalse(line.contains("—"))
        assertEquals("Widget snapshot:", line.substringBefore(":") + ":")
    }
}
