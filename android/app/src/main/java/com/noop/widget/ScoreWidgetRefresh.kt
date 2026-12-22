package com.noop.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.noop.NoopApplication
import com.noop.ui.logicalDayKeyNow
import com.noop.ui.widgetScores
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * Periodic refresh for the two score widgets (2x2 and compact), so Rest, Charge and Effort stop
 * depending on the app being open or the strap streaming.
 *
 * Both widget XMLs carry `updatePeriodMillis="0"`, so Android never rebuilds them on its own. Until
 * this existed, the only pushes came from [com.noop.ble.WhoopConnectionService] (which only runs while
 * background connection is on AND the live state collector is moving) and [com.noop.ui.AppViewModel]
 * (which only runs while the UI exists). A widget inspected the next morning, or placed while the app
 * was closed, could therefore show the empty snapshot forever even with a full database behind it.
 *
 * This worker reads banked rows only — no BLE — resolves the same [widgetScores] the producers use,
 * and writes only the three scores plus the data stamp through [WidgetSnapshotStore.pushScoresOnly],
 * leaving the stored live HR, battery and connection fields untouched. A wake that finds the same
 * scores already stored does no write and no redraw.
 */
object ScoreWidgetRefresh {

    private const val WORK = "noop.scoreWidgetRefresh"
    private const val WORK_NOW = "noop.scoreWidgetRefresh.now"
    private const val KEY_IMMEDIATE = "immediate"

    /**
     * Fifteen minutes: WorkManager's floor and the cadence the BLE service's own reconnect/rescore
     * loops already use. The score rows change at most once per daily scoring pass, so this is a
     * freshness backstop rather than a polling loop.
     */
    internal const val INTERVAL_MINUTES = 15L

    /**
     * KEEP, like [StressWidgetRefresh]: replacing on every app launch would restart the period before
     * a frequent opener ever reached a run. Called from app start and both score receivers, and the
     * worker retires itself once neither score widget is placed.
     */
    fun ensureScheduled(context: Context) {
        val request = PeriodicWorkRequestBuilder<ScoreWidgetRefreshWorker>(
            INTERVAL_MINUTES, TimeUnit.MINUTES,
        ).build()
        runCatching {
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }

    /**
     * One immediate read-and-push for a placement or update broadcast. The launcher can add a widget
     * without launching the app, and `onUpdate` may arrive after a package replace while the app process
     * is still cold; enqueuing WorkManager survives that receiver returning and does not require BLE.
     */
    fun refreshNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<ScoreWidgetRefreshWorker>()
            .setInputData(workDataOf(KEY_IMMEDIATE to true))
            .build()
        runCatching {
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(WORK_NOW, ExistingWorkPolicy.KEEP, request)
        }
    }

    /** What a periodic wake-up should do, kept pure so a JVM test can pin the retirement rule. */
    enum class Action { Retire, Refresh }

    /**
     * A settled "no score widget placed" retires the periodic work. An UNKNOWN placement (the host did
     * not answer) refreshes anyway: it is cheaper than leaving a placed widget stale, and a transient
     * lookup miss must not cancel the schedule until the next app launch.
     */
    fun action(placed: Boolean?): Action = if (placed == false) Action.Retire else Action.Refresh

    /** Stop refreshing when the last score widget is removed. */
    fun cancel(context: Context) {
        runCatching { WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK) }
    }

    internal fun isImmediate(inputData: androidx.work.Data): Boolean =
        inputData.getBoolean(KEY_IMMEDIATE, false)
}

/**
 * One score-widget refresh pass. Always returns success: the next periodic wake (or a receiver
 * broadcast) will try again, and retrying sooner than that is not worth a poisoned chain.
 */
class ScoreWidgetRefreshWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // A system Dark/Light flip cannot reach a manifest receiver; catch it on the periodic wake
        // before deciding whether this provider's own data needs work.
        runCatching { WidgetSnapshotStore.refreshIfAppearanceChanged(applicationContext) }
        val immediate = ScoreWidgetRefresh.isImmediate(inputData)
        if (!immediate) {
            val placed = WidgetSnapshotStore.scoreWidgetPlacement(applicationContext)
            if (ScoreWidgetRefresh.action(placed) == ScoreWidgetRefresh.Action.Retire) {
                ScoreWidgetRefresh.cancel(applicationContext)
                return Result.success()
            }
        }
        val app = applicationContext as? NoopApplication ?: return Result.success()
        val nowMs = System.currentTimeMillis()
        val days = runCatching {
            app.repository.recentDaysMergedFlow(app.activeDeviceId).first()
        }.getOrNull() ?: return Result.success()
        val scores = widgetScores(
            days = days,
            logicalKey = logicalDayKeyNow(),
            localKey = LocalDate.now().toString(),
        )
        runCatching {
            WidgetSnapshotStore.pushScoresOnly(
                applicationContext,
                recoveryPct = scores.recoveryPct,
                restPct = scores.restPct,
                effortPct = scores.effortPct,
                updatedAtMs = nowMs,
            )
        }
        return Result.success()
    }
}
