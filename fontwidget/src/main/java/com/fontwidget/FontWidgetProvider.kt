package com.fontwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews

class FontWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = buildViews(context)
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    companion object {
        const val ACTION_STEP = "com.fontwidget.action.STEP"
        const val EXTRA_DELTA = "delta"

        fun refreshAll(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, FontWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                manager.updateAppWidget(ids, buildViews(app))
            }
        }

        fun buildViews(context: Context): RemoteViews {
            val level = FontStore.currentLevel(context)
            val views = RemoteViews(context.packageName, R.layout.widget_font)
            views.setTextViewText(R.id.widget_level, "$level / ${FontScale.MAX_LEVEL}")
            views.setTextViewText(R.id.widget_scale, FontScale.format(FontScale.scaleForLevel(level)) + "×")
            views.setOnClickPendingIntent(R.id.widget_btn_down, stepIntent(context, -1))
            views.setOnClickPendingIntent(R.id.widget_btn_up, stepIntent(context, +1))
            return views
        }

        private fun stepIntent(context: Context, delta: Int): PendingIntent {
            // Intent explícita para receiver NÃO exportado + PendingIntent imutável.
            val intent = Intent(context, FontActionReceiver::class.java).apply {
                action = ACTION_STEP
                data = Uri.parse("fontwidget://step/$delta")
                putExtra(EXTRA_DELTA, delta)
            }
            return PendingIntent.getBroadcast(
                context,
                if (delta < 0) 1 else 2,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
