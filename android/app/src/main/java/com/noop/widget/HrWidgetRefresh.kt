package com.noop.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.noop.NoopApplication
import java.util.concurrent.TimeUnit

/**
 * Periodic banked-data refresh for the heart-rate widget.
 *
 * The widget used to be fed only by live BLE pushes, so a widget placed from the launcher, or looked
 * at after the app closed, showed nothing even when the database held hours of heart rate. This worker
 * reads the same unioned HR rows the rest of the app uses, buckets them to the trace's one point per
 * minute, and publishes them separately from the live fields. The live producer still has priority:
 * [WidgetSnapshotStore.load] merges the two and shows a banked reading dimmed when the live link is
 * quiet, until it falls outside the three-hour trace.
 */
object HrWidgetRefresh {

    private const val WORK = "noop.hrWidgetRefresh"
    private const val WORK_NOW = "noop.hrWidgetRefresh.now"
    private const val KEY_IMMEDIATE = "immediate"

    /** Same quarter-hour floor as the score and stress widgets: a freshness backstop, not a poll loop. */
    internal const val INTERVAL_MINUTES = 15L

    /**
     * KEEP rather than REPLACE, like the sibling widgets: replacing on every call would restart the
     * period before a frequent app opener reached a run. The worker retires itself when no HR widget
     * is placed, and every widget receiver and app start calls this to catch widgets placed by an
     * older build.
     */
    fun ensureScheduled(context: Context) {
        val request = PeriodicWorkRequestBuilder<HrWidgetRefreshWorker>(
            INTERVAL_MINUTES, TimeUnit.MINUTES,
        ).build()
        runCatching {
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }

    /** One immediate read-and-push for a placement or update broadcast. */
    fun refreshNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<HrWidgetRefreshWorker>()
            .setInputData(workDataOf(KEY_IMMEDIATE to true))
            .build()
        runCatching {
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(WORK_NOW, ExistingWorkPolicy.KEEP, request)
        }
    }

    /** Only a definite "not placed" retires the schedule; an unknown host lookup refreshes instead. */
    enum class Action { Retire, Refresh }

    fun action(placed: Boolean?): Action = if (placed == false) Action.Retire else Action.Refresh

    /** Stop refreshing when the last HR widget is removed. */
    fun cancel(context: Context) {
        runCatching {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(WORK)
            wm.cancelUniqueWork(WORK_NOW)
        }
    }

    internal fun isImmediate(inputData: Data): Boolean =
        inputData.getBoolean(KEY_IMMEDIATE, false)
}

/**
 * One banked heart-rate read. Always returns success so a transient failure cannot poison the periodic
 * chain; the next wake or receiver broadcast will try again.
 */
class HrWidgetRefreshWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Catch a system Dark/Light flip while the process was dead before doing the provider's work.
        runCatching { WidgetSnapshotStore.refreshIfAppearanceChanged(applicationContext) }
        val immediate = HrWidgetRefresh.isImmediate(inputData)
        if (!immediate) {
            val placed = WidgetSnapshotStore.hrWidgetPlacement(applicationContext)
            if (HrWidgetRefresh.action(placed) == HrWidgetRefresh.Action.Retire) {
                HrWidgetRefresh.cancel(applicationContext)
                return Result.success()
            }
        }
        val app = applicationContext as? NoopApplication ?: return Result.success()
        val nowSec = System.currentTimeMillis() / 1000L
        val rows = runCatching {
            app.repository.hrSamplesUnion(
                activeDeviceId = app.activeDeviceId,
                from = nowSec - HrTrace.WINDOW_SEC,
                to = nowSec,
                limit = HR_WINDOW_ROW_LIMIT,
            )
        }.getOrNull() ?: return Result.success()
        val series = HrTrace.bucketize(
            samples = rows.map { HrPoint(it.ts, it.bpm) },
            nowSec = nowSec,
        )
        runCatching { WidgetSnapshotStore.pushHrOnly(applicationContext, series) }
        return Result.success()
    }

    private companion object {
        /** Plenty for three hours at one sample per second across the source union; the daemon query is
         *  indexed on (deviceId, ts), and the bucketisation runs off the UI thread in the worker. */
        const val HR_WINDOW_ROW_LIMIT = 200_000
    }
}
