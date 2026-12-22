package com.noop.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/** Manifest entry point for the heart-rate widget — rendering lives in [HrGlanceWidget]. */
class HrWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HrGlanceWidget()

    /** Start the periodic banked-HR refresh as soon as the first heart-rate widget is placed. */
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        HrWidgetRefresh.ensureScheduled(context)
        HrWidgetRefresh.refreshNow(context)
    }

    /**
     * Also refresh on APPWIDGET_UPDATE (placement, package replace, launcher restart): the immediate
     * pass reads the database instead of waiting out the first fifteen-minute window.
     */
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        HrWidgetRefresh.ensureScheduled(context)
        HrWidgetRefresh.refreshNow(context)
    }

    /** Last widget removed: stop paying for a worker nothing renders. */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        HrWidgetRefresh.cancel(context)
    }
}
