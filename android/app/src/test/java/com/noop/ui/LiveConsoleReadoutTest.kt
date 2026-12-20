package com.noop.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pins the active WHOOP strap's battery readout rounding. */
class LiveConsoleReadoutTest {

    @Test
    fun `a null charge shows nothing`() {
        assertNull(LiveConsoleReadout.batteryPercent(null))
    }

    /**
     * ROUNDS, it does not truncate. The surfaces this seam replaced disagreed: Devices and the widget
     * rounded, the Live Console truncated. Folding them onto a truncating seam would have quietly moved
     * five readouts down by a point.
     */
    @Test
    fun `the charge is rounded, not truncated`() {
        assertEquals(72, LiveConsoleReadout.batteryPercent(72.4))
        assertEquals(73, LiveConsoleReadout.batteryPercent(72.6))
        // The exact half goes up, matching Swift's half-away-from-zero over a positive percentage.
        assertEquals(73, LiveConsoleReadout.batteryPercent(72.5))
        assertEquals(100, LiveConsoleReadout.batteryPercent(99.7))
    }
}
