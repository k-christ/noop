package com.noop

import android.app.Application
import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import android.util.Log
import com.noop.ble.SourceCoordinator
import com.noop.ble.SourceIdentity
import com.noop.ble.WhoopBleClient
import com.noop.ble.WhoopModel
import com.noop.data.DeviceRegistry
import com.noop.data.WhoopDatabase
import com.noop.data.WhoopRepository
import com.noop.ui.NoopPrefs
import com.noop.ui.AppLanguagePrefs
import kotlinx.coroutines.runBlocking

/**
 * Application entry point.
 *
 * NOOP is a fully on-device WHOOP companion: it connects to the strap over BLE and persists
 * everything locally via Room.
 *
 * The data layer ([WhoopRepository]) and the BLE client ([WhoopBleClient]) are owned **here**, at the
 * process level, rather than by the Activity-scoped AppViewModel. That is what lets a connection keep
 * streaming when the app is backgrounded or closed: [com.noop.ble.WhoopConnectionService] holds the
 * process up with a foreground notification, and both it and the UI share this one BLE client. The
 * macOS app gets the same outcome for free — its `AppModel` is an app-level `@StateObject` kept alive
 * by the menu-bar extra.
 */
class NoopApplication : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLanguagePrefs.wrap(base))
        // UI resource lookup is intentionally available before onCreate: data-driven presentation
        // helpers (release notes, metric catalogs) can resolve a resource without becoming
        // @Composable or retaining an Activity. The Application is process-scoped, so this does not
        // leak a screen/context; configuration changes replace its Resources in place.
        instance = this
    }

    override fun onCreate() {
        super.onCreate()
        // Install before any app-owned startup work so even an early failure is preserved for the
        // recovery screen on the next launch.
        CrashCapture.install(this)
        // #1008: pin the pre-change Overnight-only default for existing installs before anything
        // reads it. Idempotent; a no-op on fresh installs and on every launch after the first.
        com.noop.ui.NoopPrefs.migrateContinuousHrvOvernightDefault(this)
        // #2185: a stress widget placed by an older version fired its `onEnabled` long before the
        // scheduler existed, so the receiver hook alone would never reach it. Enqueued with KEEP, so
        // this is a no-op once a schedule exists, and the worker retires itself when no widget is
        // placed — which is what stops this costing anything for an install that has never had one.
        com.noop.widget.StressWidgetRefresh.ensureScheduled(this)
        // The score widgets have the same periodic-refresh need, without the stress curve's scoring
        // cost: a quiet database read and a snapshot push, retiring itself when neither score widget
        // is placed. Scheduled here so a widget placed by an older build is picked up on next launch.
        com.noop.widget.ScoreWidgetRefresh.ensureScheduled(this)
        // The heart-rate widget reads banked rows on the same cadence so it no longer depends on a
        // live BLE link having been alive since the widget was placed.
        com.noop.widget.HrWidgetRefresh.ensureScheduled(this)
        // #2556: the stale-battery warning needs a wake that does NOT depend on the BLE link, because the
        // case it exists for is a strap that stopped talking. Scheduled here rather than beside a widget
        // so it does not inherit that widget's lifecycle. KEEP, so this is a no-op once scheduled.
        com.noop.notif.StaleBatteryWorker.ensureScheduled(this)
        // Widgets compose from saved colours and Glance does not recompose them on a system Dark/Light
        // flip. Watch configuration changes while this process is alive and catch up on any change that
        // happened while it was dead; the periodic widget workers are the durable backstop.
        com.noop.widget.WidgetAppearanceMonitor.install(this)
        com.noop.widget.WidgetSnapshotStore.requestRefreshIfAppearanceChanged(this)
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        com.noop.widget.WidgetSnapshotStore.requestRefreshIfAppearanceChanged(this)
    }

    /** Process-wide Room-backed store. One instance shared by the UI and the background service. */
    val repository: WhoopRepository by lazy {
        WhoopRepository(WhoopDatabase.get(this))
    }

    /** Process-wide device registry over the same Room DB — the single source of the active device id. */
    val deviceRegistry: DeviceRegistry by lazy { DeviceRegistry(WhoopDatabase.get(this)) }

    /**
     * Active device id, resolved once at startup from the registry and falling back to the legacy
     * "my-whoop" if the registry has none yet. Read with a guarded blocking call — a one-off indexed
     * `LIMIT 1` query at composition time. Any failure (e.g. an early read before migration) is swallowed
     * and falls back, so startup can never be broken by this.
     *
     * #1303: NOT a `by lazy`. Serial adoption re-points the ACTIVE device mid-process, and a lazy is
     * frozen for the life of the process — so every consumer below kept the pre-adoption id until the next
     * cold start, and the engine went on deriving days under it. Field-confirmed on a 5/MG: the registry
     * read `whoop-<serial>` while the diagnostics export, and the scoring pass, still used the old
     * address-based id, splitting the computed history across both until the phone was restarted. Adoption
     * now calls [onActiveDeviceAdopted] and the handle follows within the process.
     */
    @Volatile
    var activeDeviceId: String = ""
        get() {
            if (field.isEmpty()) {
                field = runCatching { runBlocking { deviceRegistry.activeDeviceId() } }
                    .onFailure { Log.w("NoopApplication", "activeDeviceId resolve failed; using fallback", it) }
                    .getOrNull() ?: WhoopBleClient.DEFAULT_DEVICE_ID
            }
            return field
        }
        private set

    /**
     * Point this process at the id a strap just adopted (#1303).
     *
     * Only the handle moves: the registry write and the row migration have already happened inside
     * `adoptSerialIdentity`, and the BLE client is re-pointed by its own caller. Kept narrow and
     * idempotent so a reconnect that re-adopts the same id costs nothing.
     */
    fun onActiveDeviceAdopted(newId: String) {
        if (newId.isNotEmpty() && newId != activeDeviceId) activeDeviceId = newId
    }

    /** Process-wide BLE client. Owns the GATT connection and outlives any single Activity/ViewModel. */
    val ble: WhoopBleClient by lazy {
        WhoopBleClient(
            applicationContext,
            repository = repository,
            deviceId = activeDeviceId,
        ).apply {
            // Apply the persisted "Debug logging" preference at the composition root so the low-level
            // client never has to read the UI/prefs layer. Default OFF — see WhoopBleClient.debugLogcat.
            debugLogcat = NoopPrefs.debugLogging(applicationContext)
        }
    }

    /**
     * Multi-WHOOP coordinator: keeps the active WHOOP row pointed at the right physical strap and
     * coordinates connect/disconnect churn on a WHOOP→WHOOP switch. Wired to the existing [ble] entry
     * points via closures — it never touches [WhoopBleClient] internals.
     *
     * Multi-WHOOP identity adoption: AppViewModel's init collects [WhoopBleClient.connectedPeripheralAddress]
     * (distinctUntilChanged) into [SourceCoordinator.connectedPeripheralChanged]. Kept beside the other
     * `ble`-flow collectors there (this Application owns no CoroutineScope of its own).
     */
    val sourceCoordinator: SourceCoordinator by lazy {
        SourceCoordinator(
            registry = deviceRegistry,
            // #74: reconnect on the PERSISTED family, not the WhoopModel.WHOOP4 default - otherwise a
            // 5/MG WHOOP->WHOOP switch rescans the wrong service and misses the 5/MG direct-bond fast
            // path (status=133 on an OS-bonded strap). Same-strap switches adopt in place (no reconnect)
            // via the coordinator, so this only fires for a genuinely different WHOOP.
            startWhoop = { ble.connect(persistedWhoopModel()) },
            stopWhoop = { ble.disconnect() },
            // Multi-WHOOP (MW-2/MW-3): pin the connection to the active WHOOP's persisted address and
            // re-attribute live samples to it on a WHOOP→WHOOP switch. Both inert on the single-WHOOP
            // path — the coordinator only invokes them for a non-legacy WHOOP / a non-null peripheralId.
            setWhoopPreferredAddress = { addr -> ble.preferredAddress = addr },
            setWhoopActiveDeviceId = { id -> ble.setActiveDeviceId(id) },
            initialActiveDeviceId = activeDeviceId,
        )
    }

    /** The WHOOP family last seen advertising, persisted by [WhoopBleClient.persistSelectedModel] under
     *  "noop.selectedWhoopModel" in the shared noop_prefs store. Defaults to [WhoopModel.WHOOP4] when
     *  unset or unparseable (the historical connect() default), so a fresh install is unchanged. Used to
     *  reconnect on the right service after a WHOOP->WHOOP switch (#74). */
    private fun persistedWhoopModel(): WhoopModel = persistedWhoopModelOrNull() ?: WhoopModel.WHOOP4

    /**
     * The persisted family, or null when nothing has been recorded yet.
     *
     * Split from [persistedWhoopModel] because the default it applies, WHOOP4, is indistinguishable
     * from a genuine recorded WHOOP4, and a caller choosing between this and some other source needs to
     * know which it got. `AppViewModel` needs exactly that: a recorded family should beat the remembered
     * pair, while an install that predates this pref must keep falling back to it rather than being
     * silently reset to WHOOP4.
     */
    internal fun persistedWhoopModelOrNull(): WhoopModel? =
        NoopPrefs.of(this).getString("noop.selectedWhoopModel", null)
            ?.let { runCatching { WhoopModel.valueOf(it) }.getOrNull() }

    companion object {
        @Volatile private var instance: NoopApplication? = null

        /** Resolve app-owned UI copy from composable and non-composable presentation helpers alike. */
        fun localizedString(@StringRes id: Int, vararg formatArgs: Any): String {
            val app = checkNotNull(instance) { "NoopApplication is not attached" }
            return if (formatArgs.isEmpty()) app.getString(id) else app.getString(id, *formatArgs)
        }

        /** Quantity-aware twin of [localizedString]: resolves a `<plurals>` for [count] under the active
         *  locale's own plural rules. Same Application-resources path, so it stays locale-aware off the
         *  composition. */
        fun localizedPlural(@PluralsRes id: Int, count: Int, vararg formatArgs: Any): String {
            val app = checkNotNull(instance) { "NoopApplication is not attached" }
            return app.resources.getQuantityString(id, count, *formatArgs)
        }
    }
}
