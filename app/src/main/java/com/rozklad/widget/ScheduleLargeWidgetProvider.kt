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

class ScheduleLargeWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_SELECT_DAY = "com.rozklad.widget.ACTION_LARGE_SELECT_DAY"
        private const val EXTRA_DAY_INDEX = "extra_day_index"
        private const val PREFS_NAME = "rozklad_widget_prefs"
        private const val KEY_SELECTED_DAY = "selected_day_large"

        private val dayBtnIds = intArrayOf(
            R.id.l_btn_mon, R.id.l_btn_tue, R.id.l_btn_wed, R.id.l_btn_thu, R.id.l_btn_fri
        )
        private val rowIds = intArrayOf(
            R.id.l_row_0, R.id.l_row_1, R.id.l_row_2, R.id.l_row_3,
            R.id.l_row_4, R.id.l_row_5, R.id.l_row_6, R.id.l_row_7
        )
        private val timeIds = intArrayOf(
            R.id.l_time_0, R.id.l_time_1, R.id.l_time_2, R.id.l_time_3,
            R.id.l_time_4, R.id.l_time_5, R.id.l_time_6, R.id.l_time_7
        )
        private val subjIds = intArrayOf(
            R.id.l_subj_0, R.id.l_subj_1, R.id.l_subj_2, R.id.l_subj_3,
            R.id.l_subj_4, R.id.l_subj_5, R.id.l_subj_6, R.id.l_subj_7
        )

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScheduleLargeWidgetProvider::class.java)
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

            val views = RemoteViews(context.packageName, R.layout.widget_schedule_large)
            views.setImageViewBitmap(
                R.id.sched_large_snow_bg,
                ScheduleWidgetProvider.createWinterSnowBitmap(720, 480)
            )
            views.setTextViewText(R.id.sched_large_date, state.dateLabel)

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPi = PendingIntent.getActivity(
                context, 102, openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.sched_large_title, openAppPi)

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
                val dayIntent = Intent(context, ScheduleLargeWidgetProvider::class.java).apply {
                    action = ACTION_SELECT_DAY
                    putExtra(EXTRA_DAY_INDEX, i)
                }
                val dayPi = PendingIntent.getBroadcast(
                    context, 300 + i, dayIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(dayBtnIds[i], dayPi)
            }

            for (i in rowIds.indices) {
                val lesson = day.lessons.getOrNull(i)
                val bell = ScheduleData.bells.getOrNull(i)
                if (lesson != null && bell != null) {
                    val isActive = i == state.activeLessonIndex
                    views.setViewVisibility(rowIds[i], View.VISIBLE)
                    views.setTextViewText(timeIds[i], "${bell.start}–${bell.end}")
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

            views.setTextViewText(R.id.l_status_value, "${state.statusLabel}: ${state.statusValue}")
            views.setTextViewText(R.id.l_timer_value, state.timerValue)

            manager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_SELECT_DAY) {
            val dayIndex = intent.getIntExtra(EXTRA_DAY_INDEX, 0)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_SELECTED_DAY, dayIndex)
                .apply()
            updateAllWidgets(context)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, manager, id)
        }
    }
}
