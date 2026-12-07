package com.rozklad.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews

class DtekWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH_DTEK = "com.rozklad.widget.ACTION_REFRESH_DTEK"
        private val slotIds = intArrayOf(
            R.id.dtek_slot_0, R.id.dtek_slot_1, R.id.dtek_slot_2, R.id.dtek_slot_3, R.id.dtek_slot_4
        )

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
                ScheduleWidgetProvider.createWinterSnowBitmap(720, 260)
            )

            views.setTextViewText(R.id.dtek_widget_queue, "◆ ДТЕК · Черга ${dtek.queue}")
            val parts = dtek.summary.split(" · ")
            val mainStatus = parts.getOrNull(0)?.ifBlank { "Оновити" } ?: "Оновити"
            val untilText = parts.getOrNull(1) ?: ""

            views.setTextViewText(R.id.dtek_widget_status, mainStatus)
            views.setTextColor(
                R.id.dtek_widget_status,
                if (dtek.isOutageNow) Color.parseColor("#FF453A") else Color.parseColor("#30D158")
            )
            views.setTextViewText(R.id.dtek_widget_until, untilText)
            views.setTextViewText(
                R.id.dtek_widget_time,
                if (dtek.updatedAt.isNotEmpty()) "↻ Оновлено ${dtek.updatedAt}" else "↻ Оновити"
            )

            val refreshIntent = Intent(context, DtekWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_DTEK
            }
            val refreshPi = PendingIntent.getBroadcast(
                context, 205, refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.dtek_widget_time, refreshPi)

            val lines = dtek.details
                .split("\n", ",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            for (i in slotIds.indices) {
                val line = lines.getOrNull(i)
                if (line != null) {
                    views.setViewVisibility(slotIds[i], View.VISIBLE)
                    views.setTextViewText(slotIds[i], "• $line")
                    views.setInt(
                        slotIds[i],
                        "setBackgroundResource",
                        if (untilText.contains(line.substringBefore(" –")) || (dtek.isOutageNow && untilText.contains(line.substringAfter("– ")))) {
                            R.drawable.widget_row_active
                        } else {
                            0
                        }
                    )
                } else {
                    views.setViewVisibility(slotIds[i], View.GONE)
                }
            }

            val intent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context, 200, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.dtek_widget_root, pi)

            manager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_DTEK) {
            DtekFetcher.fetchAsync(context) {
                updateAllWidgets(context)
                DtekSmallWidgetProvider.updateAllWidgets(context)
                AllInOneWidgetProvider.updateAllWidgets(context)
            }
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
