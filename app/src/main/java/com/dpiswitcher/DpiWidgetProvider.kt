package com.dpiswitcher

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews

class DpiWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = buildViews(context)
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    companion object {
        const val ACTION_SET_DPI = "com.dpiswitcher.action.SET_DPI"
        const val EXTRA_DPI = "dpi"

        /** Redesenha todas as instâncias do widget com a DPI atual. */
        fun refreshAll(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, DpiWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                manager.updateAppWidget(ids, buildViews(app))
            }
        }

        fun buildViews(context: Context): RemoteViews {
            val current = ScreenInfo.swForDensity(context, DpiStore.currentDpi(context))
            val views = RemoteViews(context.packageName, R.layout.widget_dpi)
            views.setTextViewText(R.id.widget_current, context.getString(R.string.widget_current_fmt, current))
            bindButton(context, views, R.id.widget_btn_low, DpiRules.PRESET_LOW, current)
            bindButton(context, views, R.id.widget_btn_high, DpiRules.PRESET_HIGH, current)
            return views
        }

        private fun bindButton(context: Context, views: RemoteViews, viewId: Int, dpi: Int, current: Int) {
            val active = DpiRules.matchesPreset(current, dpi)
            views.setTextViewText(viewId, if (active) "✓ $dpi" else dpi.toString())
            views.setInt(
                viewId,
                "setBackgroundResource",
                if (active) R.drawable.widget_btn_active else R.drawable.widget_btn_inactive
            )
            views.setTextColor(
                viewId,
                context.getColor(if (active) R.color.on_accent else R.color.text_primary)
            )
            views.setOnClickPendingIntent(viewId, actionIntent(context, dpi))
        }

        private fun actionIntent(context: Context, dpi: Int): PendingIntent {
            // Intent explícita para um receiver NÃO exportado + PendingIntent imutável.
            val intent = Intent(context, DpiActionReceiver::class.java).apply {
                action = ACTION_SET_DPI
                data = Uri.parse("dpiswitcher://set/$dpi")
                putExtra(EXTRA_DPI, dpi)
            }
            return PendingIntent.getBroadcast(
                context,
                dpi,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
