package com.noop.ui

/**
 * What the Today header's battery read-out can honestly show for the active WHOOP strap. Pure, so the
 * truth table pins with no strap and no BLE.
 */
object HeaderBatteryDisplay {
    sealed class State {
        /** The strap is active with no link — say nothing about charge. A stale % is worse than no %. */
        data object Offline : State()
        /** The strap is linked, but no charge reading has landed yet. */
        data object Pending : State()
        /** A reading from the current link. */
        data class Charge(val pct: Double) : State()
    }

    fun resolve(connected: Boolean, strapPct: Double?): State {
        if (!connected) return State.Offline
        if (strapPct == null) return State.Pending
        return State.Charge(strapPct)
    }
}
