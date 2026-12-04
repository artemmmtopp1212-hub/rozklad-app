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

class ScheduleWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_SELECT_DAY = "com.rozklad.widget.ACTION_SELECT_DAY"
        const val ACTION_REFRESH = "com.rozklad.widget.ACTION_REFRESH"
        private const val EXTRA_DAY_INDEX = "extra_day_index"
        private const val PREFS_NAME = "rozklad_widget_prefs"
        private const val KEY_SELECTED_DAY = "selected_day"

        private val dayBtnIds = intArrayOf(
            R.id.btn_mon, R.id.btn_tue, R.id.btn_wed, R.id.btn_thu, R.id.btn_fri
        )

        private val rowIds = intArrayOf(
            R.id.row_0, R.id.row_1, R.id.row_2, R.id.row_3,
            R.id.row_4, R.id.row_5, R.id.row_6, R.id.row_7
        )

        private val timeIds = intArrayOf(
            R.id.time_0, R.id.time_1, R.id.time_2, R.id.time_3,
            R.id.time_4, R.id.time_5, R.id.time_6, R.id.time_7
        )

        private val subjIds = intArrayOf(
            R.id.subj_0, R.id.subj_1, R.id.subj_2, R.id.subj_3,
            R.id.subj_4, R.id.subj_5, R.id.subj_6, R.id.subj_7
        )

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScheduleWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val selectedDay = prefs.getInt(KEY_SELECTED_DAY, ScheduleData.defaultTodayIndex())
            val state = ScheduleData.computeState(selectedDay)
            val day = ScheduleData.days[state.dayIndex]

            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            views.setTextViewText(R.id.widget_date, state.dateLabel)

            // Open MainActivity when tapping title or right panel
            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPi = PendingIntent.getActivity(
                context, 100, openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_title, openAppPi)
            views.setOnClickPendingIntent(R.id.side_panel, openAppPi)

            // Day buttons
            for (i in dayBtnIds.indices) {
                val isSelected = i == state.dayIndex
                views.setInt(
                    dayBtnIds[i],
                    "setBackgroundResource",
                    if (isSelected) R.drawable.widget_pill_active else 0
                )
                views.setTextColor(
                    dayBtnIds[i],
                    if (isSelected) Color.WHITE else Color.parseColor("#8E8E93")
                )

                val dayIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                    action = ACTION_SELECT_DAY
                    putExtra(EXTRA_DAY_INDEX, i)
                }
                val dayPi = PendingIntent.getBroadcast(
                    context, i, dayIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(dayBtnIds[i], dayPi)
            }

            // Lesson rows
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
                    views.setTextColor(
                        timeIds[i],
                        if (isActive) Color.WHITE else Color.parseColor("#8E8E93")
                    )
                    views.setTextColor(
                        subjIds[i],
                        if (isActive) Color.WHITE else Color.parseColor("#E5E5EA")
                    )
                } else {
                    views.setViewVisibility(rowIds[i], View.GONE)
                }
            }

            // Side panel
            views.setTextViewText(R.id.status_label, state.statusLabel)
            views.setTextViewText(R.id.status_value, state.statusValue)
            views.setTextViewText(R.id.status_sub, state.statusSub)
            views.setTextViewText(R.id.timer_label, state.timerLabel)
            views.setTextViewText(R.id.timer_value, state.timerValue)
            views.setTextViewText(R.id.timer_sub, state.timerSub)

            manager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_SELECTED_DAY, ScheduleData.defaultTodayIndex()).apply()
        for (id in appWidgetIds) {
            updateWidget(context, manager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_SELECT_DAY -> {
                val day = intent.getIntExtra(EXTRA_DAY_INDEX, ScheduleData.defaultTodayIndex())
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putInt(KEY_SELECTED_DAY, day)
                    .apply()
                updateAllWidgets(context)
            }
            ACTION_REFRESH -> updateAllWidgets(context)
        }
    }
}
