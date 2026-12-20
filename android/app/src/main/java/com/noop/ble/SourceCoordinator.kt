package com.noop.ble

import android.util.Log
import com.noop.data.DeviceRegistry
import com.noop.data.PairedDeviceRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps the active WHOOP row pointed at the right physical strap and coordinates WHOOP
 * connect/disconnect churn when the active registry device changes.
 *
 * The coordinator is dormant on the default single-WHOOP path: the seeded "my-whoop" row has no
 * peripheral address, so first launch only records the targeting and leaves the existing WHOOP flow
 * untouched. On a multi-WHOOP install it pins the connection to the active row's address, re-points the
 * live sample device id, adopts a newly connected strap's address on first connect, and avoids
 * dropping a live link when the user makes the already-connected strap active.
 *
 * It never imports or references [WhoopBleClient] internals: WHOOP start/stop and targeting are
 * injected closures from the composition root.
 */
class SourceCoordinator(
    private val registry: DeviceRegistry,
    /** Re-trigger WHOOP's existing scan/connect entry point (e.g. `AppViewModel.connect`). */
    private val startWhoop: () -> Unit,
    /** Pause WHOOP via its existing teardown (e.g. `AppViewModel.disconnect`). */
    private val stopWhoop: () -> Unit,
    /**
     * Pin the WHOOP connection to ONE strap by its persisted `peripheralId` (the MAC address), or null to
     * clear the pin back to "connect to the first WHOOP found". Wraps [WhoopBleClient.preferredAddress].
     */
    private val setWhoopPreferredAddress: (String?) -> Unit = {},
    /**
     * Re-point which device id live WHOOP samples store under. Wraps [WhoopBleClient.setActiveDeviceId].
     * Only invoked when the active WHOOP is not the seeded "my-whoop".
     */
    private val setWhoopActiveDeviceId: (String) -> Unit = {},
    /** Background scope for the suspend registry reads + persist. */
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    /** Diagnostic sink for the multi-WHOOP identity-adoption "different strap connected" notice. */
    private val log: (String) -> Unit = { Log.i("SourceCoordinator", it) },
    /** Initial registry id for process composition. */
    initialActiveDeviceId: String? = null,
) {

    /** The single success-only active-id publication for UI and internal identity-adoption consumers. */
    private val _activeDeviceId = MutableStateFlow(initialActiveDeviceId)
    val activeDeviceId: StateFlow<String?> = _activeDeviceId.asStateFlow()

    /** The WHOOP registry id we last pointed the connection at. */
    private var activeWhoopId: String? = null

    /** The last active id we reconciled, so a repeated [onActiveDeviceChanged] for the same id is a no-op. */
    private var lastSeenId: String? = null

    /** The address of the strap the WHOOP link is currently connected to, learned from
     *  [connectedPeripheralChanged]. Lets a WHOOP→WHOOP make-active adopt IN PLACE when the newly-activated
     *  row is the same physical strap. Cleared on disconnect (null address). */
    private var connectedWhoopAddress: String? = null

    /** Serializes reconcile so two device switches — or [start] racing [onActiveDeviceChanged] — can't
     *  interleave on the multi-threaded [scope] and leak half-applied targeting. */
    private val reconcileLock = Mutex()

    /** Reconcile once against the CURRENT active id (launch). */
    fun start() {
        scope.launch {
            val id = registry.activeDeviceId() ?: WhoopBleClient.DEFAULT_DEVICE_ID
            reconcileActiveDevice(id)
        }
    }

    /**
     * Called by the app after a registry mutation that can change the active device (Devices-screen
     * setActive). Resolves the device for [id] and reconciles targeting. Idempotent.
     */
    fun onActiveDeviceChanged(id: String) {
        scope.launch { reconcileActiveDevice(id) }
    }

    /**
     * Await the serialized switch and report its completed outcome. Callers which publish active
     * source state must use this API so they never advertise an id whose activation later failed.
     * Re-selecting the already reconciled id is a successful, idempotent completion.
     */
    suspend fun reconcileActiveDevice(id: String): Boolean =
        reconcileLock.withLock {
            reconcile(id).also { success ->
                if (success) _activeDeviceId.value = id
            }
        }

    /** Stamp the row belonging to the strap that just DISCONNECTED, resolved by the identity it adopted
     *  rather than by whatever is active now. Matched case-insensitively, like the connect guard below. */
    private suspend fun touchLastSeenForStrap(address: String) {
        val row = registry.all().firstOrNull { it.peripheralId.equals(address, ignoreCase = true) } ?: return
        registry.touchLastSeen(row.id)
    }

    /**
     * The BLE engine connected to a WHOOP strap at [address] (null on disconnect). Persist that stable
     * identity onto the currently active WHOOP row when it hasn't adopted one yet, or stamp a sighting
     * when it already matches. A different strap never overwrites a stored identity.
     */
    fun connectedPeripheralChanged(address: String?) {
        val previouslyConnectedTo = connectedWhoopAddress
        connectedWhoopAddress = address
        if (address == null) {
            if (previouslyConnectedTo != null) {
                scope.launch { runCatching { touchLastSeenForStrap(previouslyConnectedTo) } }
            }
            return
        }
        scope.launch {
            val activeId = registry.activeDeviceId() ?: return@launch
            val devices = registry.all()
            val row = devices.firstOrNull { it.id == activeId }
            if (!isWhoop(activeId, devices) || row == null) return@launch

            val existing = row.peripheralId
            when {
                existing == null -> {
                    registry.setPeripheralId(activeId, address)
                    registry.touchLastSeen(activeId)
                }
                existing.equals(address, ignoreCase = true) -> {
                    registry.touchLastSeen(activeId)
                }
                else ->
                    log(
                        "Multi-WHOOP: active device $activeId is registered to strap $existing but " +
                            "$address connected — not overwriting.",
                    )
            }
        }
    }

    private suspend fun reconcile(id: String): Boolean {
        if (id == lastSeenId) return true
        return try {
            val devices = registry.all()
            if (!isWhoop(id, devices)) {
                log("SourceCoordinator: active device '$id' is not a WHOOP; ignoring")
                false
            } else {
                switchToWhoop(id, devices)
                lastSeenId = id
                true
            }
        } catch (t: Throwable) {
            lastSeenId = null
            log("SourceCoordinator: device switch to '$id' failed: ${t.javaClass.simpleName}: ${t.message}")
            false
        }
    }

    /**
     * Apply WHOOP targeting for the now-active WHOOP [id]:
     *   • Already streaming this exact WHOOP → no-op.
     *   • First WHOOP activation of the session → set targeting only.
     *   • WHOOP → the SAME physical strap already connected → adopt in place without churn.
     *   • WHOOP → a DIFFERENT WHOOP → drop the current link, re-point, and reconnect.
     */
    private fun switchToWhoop(id: String, devices: List<PairedDeviceRow>) {
        if (activeWhoopId == id) return

        val peripheralId = devices.firstOrNull { it.id == id }?.peripheralId

        when {
            activeWhoopId == null -> {
                pointWhoop(id, peripheralId)
            }
            peripheralId != null && peripheralId.equals(connectedWhoopAddress, ignoreCase = true) -> {
                pointWhoop(id, peripheralId)
            }
            else -> {
                stopWhoop()
                pointWhoop(id, peripheralId)
                startWhoop()
            }
        }
    }

    /** Apply the WHOOP targeting for the now-active WHOOP [id]. Always sets the preferred address (null
     *  for the legacy "my-whoop" → connect to any WHOOP). Re-points the sample deviceId only for a
     *  non-legacy WHOOP — the seeded "my-whoop" keeps the bootstrap-set id. */
    private fun pointWhoop(id: String, peripheralId: String?) {
        setWhoopPreferredAddress(peripheralId)
        if (id != WhoopBleClient.DEFAULT_DEVICE_ID) {
            setWhoopActiveDeviceId(id)
        }
        activeWhoopId = id
    }

    companion object {
        /** Classify a device id as WHOOP. Unknown ids default to WHOOP so the coordinator stays dormant. */
        fun isWhoop(id: String, devices: List<PairedDeviceRow>): Boolean {
            if (id == WhoopBleClient.DEFAULT_DEVICE_ID) return true
            val device = devices.firstOrNull { it.id == id } ?: return true
            return isWhoop(device)
        }

        /** A device is WHOOP when its id is "my-whoop" or its brand is "WHOOP". Delegates to the one
         *  canonical rule in [SourceIdentity]. */
        fun isWhoop(device: PairedDeviceRow): Boolean = SourceIdentity.isWhoop(device)
    }
}
