package com.rozklad.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.view.View
import android.widget.RemoteViews
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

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
            views.setImageViewBitmap(R.id.widget_snow_bg, createWinterSnowBitmap(720, 360))
            views.setTextViewText(R.id.widget_date, state.dateLabel)

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPi = PendingIntent.getActivity(
                context, 100, openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_title, openAppPi)
            views.setOnClickPendingIntent(R.id.side_panel, openAppPi)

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

            views.setTextViewText(R.id.status_label, state.statusLabel)
            views.setTextViewText(R.id.status_value, state.statusValue)
            views.setTextViewText(R.id.status_sub, state.statusSub)
            views.setTextViewText(R.id.timer_label, state.timerLabel)
            views.setTextViewText(R.id.timer_value, state.timerValue)
            views.setTextViewText(R.id.timer_sub, state.timerSub)

            manager.updateAppWidget(appWidgetId, views)
        }

        fun createWinterSnowBitmap(w: Int, h: Int): Bitmap {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val clipPath = Path().apply {
                addRoundRect(0f, 0f, w.toFloat(), h.toFloat(), 44f, 44f, Path.Direction.CW)
            }
            canvas.clipPath(clipPath)

            val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, 85f,
                    Color.argb(38, 215, 238, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), 85f, frostPaint)

            val snowCapPath = Path().apply {
                moveTo(28f, 0f)
                lineTo(w - 28f, 0f)
                lineTo(w - 28f, 10f)
                cubicTo(650f, 18f, 620f, 7f, 590f, 14f)
                cubicTo(560f, 20f, 548f, 26f, 535f, 10f)
                cubicTo(505f, 6f, 470f, 16f, 435f, 9f)
                cubicTo(400f, 18f, 375f, 12f, 355f, 20f)
                cubicTo(340f, 25f, 328f, 9f, 290f, 12f)
                cubicTo(250f, 15f, 220f, 6f, 180f, 14f)
                cubicTo(150f, 22f, 138f, 27f, 122f, 10f)
                cubicTo(90f, 7f, 55f, 17f, 28f, 10f)
                close()
            }
            val snowCapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f, 0f, 0f, 30f,
                    intArrayOf(
                        Color.argb(225, 255, 255, 255),
                        Color.argb(200, 225, 240, 255),
                        Color.argb(150, 175, 205, 240)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(snowCapPath, snowCapPaint)

            val icicleXs = floatArrayOf(64f, 102f, 148f, 220f, 348f, 430f, 548f, 638f)
            val icicleHs = floatArrayOf(18f, 14f, 22f, 15f, 20f, 16f, 22f, 15f)
            for (k in icicleXs.indices) {
                val ix = icicleXs[k]
                val ih = icicleHs[k]
                val icicle = Path().apply {
                    moveTo(ix - 3.5f, 8f)
                    lineTo(ix + 3.5f, 8f)
                    lineTo(ix, 8f + ih)
                    close()
                }
                canvas.drawPath(icicle, snowCapPaint)
            }

            val rng = Random(42)
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            for (i in 0 until 55) {
                val x = rng.nextFloat() * w
                val y = rng.nextFloat() * h
                val r = rng.nextFloat() * 2.8f + 1.0f
                dotPaint.color = Color.argb(rng.nextInt(45, 135), 240, 248, 255)
                canvas.drawCircle(x, y, r, dotPaint)
            }

            val crystalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                strokeCap = Paint.Cap.ROUND
            }
            for (i in 0 until 8) {
                val cx = rng.nextFloat() * w
                val cy = rng.nextFloat() * h
                val cr = rng.nextFloat() * 5f + 4.5f
                val rot = rng.nextFloat() * 3.14f
                crystalPaint.color = Color.argb(rng.nextInt(55, 115), 225, 242, 255)
                for (a in 0 until 3) {
                    val ang = rot + a * 1.0472f
                    val dx = cos(ang) * cr
                    val dy = sin(ang) * cr
                    canvas.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, crystalPaint)
                }
            }
            return bmp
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
