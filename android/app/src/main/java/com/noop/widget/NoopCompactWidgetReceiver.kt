package com.noop.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/** Manifest entry point for the compact home-screen widget. */
class NoopCompactWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoopCompactGlanceWidget()

    /** Start the shared score refresh when the first compact widget is placed. */
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        ScoreWidgetRefresh.ensureScheduled(context)
        ScoreWidgetRefresh.refreshNow(context)
    }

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
