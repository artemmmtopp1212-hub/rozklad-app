package com.rozklad.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews

class DtekSmallWidgetProvider : AppWidgetProvider() {

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, DtekSmallWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val dtek = DtekStore.load(context)
            val views = RemoteViews(context.packageName, R.layout.widget_dtek_small)

            views.setTextViewText(R.id.dtek_small_queue, "◆ ДТЕК · ${dtek.queue}")
            val parts = dtek.summary.split(" · ")
            val mainStatus = parts.getOrNull(0)?.ifBlank { "Оновити" } ?: "Оновити"
            val untilText = parts.getOrNull(1) ?: ""

            views.setTextViewText(R.id.dtek_small_status, mainStatus)
            views.setTextColor(
                R.id.dtek_small_status,
                if (dtek.isOutageNow) Color.parseColor("#FF453A") else Color.parseColor("#30D158")
            )
            views.setTextViewText(R.id.dtek_small_until, untilText.ifBlank { dtek.updatedAt })

            val intent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context, 201, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.dtek_small_root, pi)

            val refreshIntent = Intent(context, DtekWidgetProvider::class.java).apply {
                action = DtekWidgetProvider.ACTION_REFRESH_DTEK
            }
            val refreshPi = PendingIntent.getBroadcast(
                context, 206, refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.dtek_small_until, refreshPi)

            manager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, manager, id)
        }
        DtekFetcher.fetchAsync(context) {
            for (id in appWidgetIds) {
                updateWidget(context, manager, id)
            }
        }
    }
}
