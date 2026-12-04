package com.rozklad.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews

class DtekWidgetProvider : AppWidgetProvider() {

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, DtekWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val dtek = DtekStore.load(context)
            val views = RemoteViews(context.packageName, R.layout.widget_dtek)

            views.setImageViewBitmap(
                R.id.dtek_snow_bg,
                ScheduleWidgetProvider.createWinterSnowBitmap(720, 200)
            )

            val shortStatus = dtek.summary
                .removePrefix("Черга 8.1 · ")
                .ifBlank { "Оновити" }

            views.setTextViewText(R.id.dtek_widget_status, shortStatus)
            views.setTextColor(
                R.id.dtek_widget_status,
                if (dtek.isOutageNow) Color.parseColor("#FF453A") else Color.parseColor("#30D158")
            )
            views.setTextViewText(R.id.dtek_widget_details, dtek.details)
            views.setTextViewText(
                R.id.dtek_widget_time,
                if (dtek.updatedAt.isNotEmpty()) "Оновлено ${dtek.updatedAt}" else "Оновлюється..."
            )

            val intent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context, 200, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.dtek_widget_root, pi)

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
