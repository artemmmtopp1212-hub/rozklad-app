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

class AllInOneWidgetProvider : AppWidgetProvider() {

    companion object {
        private val rowIds = intArrayOf(
            R.id.a_row_0, R.id.a_row_1, R.id.a_row_2, R.id.a_row_3,
            R.id.a_row_4, R.id.a_row_5, R.id.a_row_6
        )
        private val timeIds = intArrayOf(
            R.id.a_time_0, R.id.a_time_1, R.id.a_time_2, R.id.a_time_3,
            R.id.a_time_4, R.id.a_time_5, R.id.a_time_6
        )
        private val subjIds = intArrayOf(
            R.id.a_subj_0, R.id.a_subj_1, R.id.a_subj_2, R.id.a_subj_3,
            R.id.a_subj_4, R.id.a_subj_5, R.id.a_subj_6
        )
        private val dtekSlotIds = intArrayOf(
            R.id.all_dtek_slot_0, R.id.all_dtek_slot_1, R.id.all_dtek_slot_2
        )

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, AllInOneWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val state = ScheduleData.computeState(ScheduleData.defaultTodayIndex())
            val day = ScheduleData.days[state.dayIndex]
            val dtek = DtekStore.load(context)

            val views = RemoteViews(context.packageName, R.layout.widget_all_in_one)
            views.setImageViewBitmap(
                R.id.all_snow_bg,
                ScheduleWidgetProvider.createWinterSnowBitmap(720, 400)
            )
            views.setTextViewText(R.id.all_date, state.dateLabel)

            for (i in rowIds.indices) {
                val lesson = day.lessons.getOrNull(i)
                val bell = ScheduleData.bells.getOrNull(i)
                if (lesson != null && bell != null) {
                    val isActive = i == state.activeLessonIndex
                    views.setViewVisibility(rowIds[i], View.VISIBLE)
                    views.setTextViewText(timeIds[i], bell.start)
                    views.setTextViewText(subjIds[i], lesson.resolve(state.isEvenDay))
                    views.setInt(
                        rowIds[i],
                        "setBackgroundResource",
                        if (isActive) R.drawable.widget_row_active else 0
                    )
                    views.setTextColor(timeIds[i], if (isActive) Color.WHITE else Color.parseColor("#8E8E93"))
                    views.setTextColor(subjIds[i], if (isActive) Color.WHITE else Color.parseColor("#E5E5EA"))
                } else {
                    views.setViewVisibility(rowIds[i], View.GONE)
                }
            }

            views.setTextViewText(R.id.all_timer_label, state.statusLabel)
            views.setTextViewText(R.id.all_timer_value, "${state.statusValue} · ${state.timerValue}")

            val parts = dtek.summary.split(" · ")
            val mainStatus = parts.getOrNull(0)?.ifBlank { "Оновити" } ?: "Оновити"
            val untilText = parts.getOrNull(1) ?: ""

            views.setTextViewText(R.id.all_dtek_badge, "⚡ $mainStatus")
            views.setTextColor(
                R.id.all_dtek_badge,
                if (dtek.isOutageNow) Color.parseColor("#FF453A") else Color.parseColor("#30D158")
            )
            views.setTextViewText(R.id.all_dtek_queue, "◆ ДТЕК ${dtek.queue}")
            views.setTextViewText(R.id.all_dtek_until, untilText.ifBlank { dtek.updatedAt })

            val lines = dtek.details
                .split("\n", ",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            for (i in dtekSlotIds.indices) {
                val line = lines.getOrNull(i)
                if (line != null) {
                    views.setViewVisibility(dtekSlotIds[i], View.VISIBLE)
                    views.setTextViewText(dtekSlotIds[i], "• $line")
                } else {
                    views.setViewVisibility(dtekSlotIds[i], View.GONE)
                }
            }

            val intent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context, 202, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.all_widget_root, pi)

            val refreshIntent = Intent(context, DtekWidgetProvider::class.java).apply {
                action = DtekWidgetProvider.ACTION_REFRESH_DTEK
            }
            val refreshPi = PendingIntent.getBroadcast(
                context, 207, refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.all_dtek_badge, refreshPi)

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
