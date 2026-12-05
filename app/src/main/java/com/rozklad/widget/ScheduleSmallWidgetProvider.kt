package com.rozklad.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class ScheduleSmallWidgetProvider : AppWidgetProvider() {

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScheduleSmallWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val state = ScheduleData.computeState(ScheduleData.defaultTodayIndex())
            val day = ScheduleData.days[state.dayIndex]
            val views = RemoteViews(context.packageName, R.layout.widget_schedule_small)

            val activeIdx = state.activeLessonIndex
            if (activeIdx in day.lessons.indices) {
                val lesson = day.lessons[activeIdx].resolve(state.isEvenDay)
                val bell = ScheduleData.bells.getOrNull(activeIdx)
                views.setTextViewText(R.id.sched_small_label, state.statusLabel)
                views.setTextViewText(R.id.sched_small_subject, lesson)
                views.setTextViewText(R.id.sched_small_time, if (bell != null) "${bell.start} – ${bell.end}" else "")
                views.setTextViewText(R.id.sched_small_timer, state.timerValue)
            } else {
                views.setTextViewText(R.id.sched_small_label, state.statusLabel)
                views.setTextViewText(R.id.sched_small_subject, state.statusValue)
                views.setTextViewText(R.id.sched_small_time, state.statusSub)
                views.setTextViewText(R.id.sched_small_timer, state.timerValue)
            }

            val intent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context, 101, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.sched_small_root, pi)

            manager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, manager, id)
        }
    }
}
