package com.noop.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/** Manifest entry point for the home-screen widget — all rendering lives in [NoopGlanceWidget]. */
class NoopWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoopGlanceWidget()

    /** Start the periodic score refresh as soon as the first score widget is placed. */
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        ScoreWidgetRefresh.ensureScheduled(context)
        ScoreWidgetRefresh.refreshNow(context)
    }

    /**
     * Also schedule and refresh on APPWIDGET_UPDATE (package replace, launcher restart, resize). The
     * immediate pass reads the database instead of waiting out the first fifteen-minute window.
     */
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        ScoreWidgetRefresh.ensureScheduled(context)
        ScoreWidgetRefresh.refreshNow(context)
    }
}
