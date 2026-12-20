package com.noop.ui

/** Battery readout helpers for the active WHOOP strap. */
object LiveConsoleReadout {
    /**
     * The charge to show for the active strap, or null to show nothing.
     * Rounds half-up so the Live Console, Devices and widgets agree.
     */
    fun batteryPercent(whoopPct: Double?): Int? =
        whoopPct?.let { Math.round(it).toInt() }
}
