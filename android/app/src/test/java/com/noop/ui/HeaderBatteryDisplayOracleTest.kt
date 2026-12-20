package com.noop.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pins [HeaderBatteryDisplay.resolve] for the active WHOOP strap. */
class HeaderBatteryDisplayOracleTest {

    @Test fun `offline always resolves offline regardless of stale charge`() {
        assertEquals(HeaderBatteryDisplay.State.Offline, HeaderBatteryDisplay.resolve(connected = false, strapPct = null))
        assertEquals(HeaderBatteryDisplay.State.Offline, HeaderBatteryDisplay.resolve(connected = false, strapPct = 72.4))
    }

    @Test fun `connected with no reading is pending`() {
        assertEquals(HeaderBatteryDisplay.State.Pending, HeaderBatteryDisplay.resolve(connected = true, strapPct = null))
    }

    @Test fun `connected with a reading resolves to its charge`() {
        assertEquals(HeaderBatteryDisplay.State.Charge(0.0), HeaderBatteryDisplay.resolve(connected = true, strapPct = 0.0))
        assertEquals(HeaderBatteryDisplay.State.Charge(72.4), HeaderBatteryDisplay.resolve(connected = true, strapPct = 72.4))
        assertEquals(HeaderBatteryDisplay.State.Charge(100.0), HeaderBatteryDisplay.resolve(connected = true, strapPct = 100.0))
    }
}
