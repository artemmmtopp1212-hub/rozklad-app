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
            views.setImageViewBitmap(R.id.widget_snow_bg, createWinterSnowBitmap())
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

        private fun createWinterSnowBitmap(): Bitmap {
            val w = 720
            val h = 360
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            // Subtle icy frosted sheen at the top
            val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, 90f,
                    Color.argb(42, 215, 238, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), 90f, frostPaint)

            // Snowdrifts & hanging icicles along the top edge
            val snowCapPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w.toFloat(), 0f)
                lineTo(w.toFloat(), 14f)
                cubicTo(680f, 22f, 650f, 10f, 610f, 18f)
                cubicTo(575f, 26f, 560f, 34f, 548f, 14f)
                cubicTo(520f, 8f, 480f, 20f, 445f, 12f)
                cubicTo(410f, 24f, 385f, 16f, 360f, 26f)
                cubicTo(345f, 32f, 332f, 12f, 295f, 15f)
                cubicTo(255f, 18f, 225f, 8f, 185f, 18f)
                cubicTo(155f, 28f, 140f, 36f, 125f, 14f)
                cubicTo(90f, 10f, 50f, 22f, 0f, 15f)
                close()
            }
            val snowCapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f, 0f, 0f, 36f,
                    intArrayOf(
                        Color.argb(235, 255, 255, 255),
                        Color.argb(215, 225, 240, 255),
                        Color.argb(175, 175, 205, 240)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(snowCapPath, snowCapPaint)

            // Icicles
            val icicleXs = floatArrayOf(42f, 78f, 142f, 215f, 346f, 430f, 556f, 645f)
            val icicleHs = floatArrayOf(28f, 20f, 34f, 22f, 30f, 24f, 32f, 24f)
            for (k in icicleXs.indices) {
                val ix = icicleXs[k]
                val ih = icicleHs[k]
                val icicle = Path().apply {
                    moveTo(ix - 5f, 12f)
                    lineTo(ix + 5f, 12f)
                    lineTo(ix, 12f + ih)
                    close()
                }
                canvas.drawPath(icicle, snowCapPaint)
            }

            val rng = Random(42)
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
            }
            for (i in 0 until 65) {
                val x = rng.nextFloat() * w
                val y = rng.nextFloat() * h
                val r = rng.nextFloat() * 3.2f + 1.1f
                dotPaint.color = Color.argb(rng.nextInt(45, 145), 240, 248, 255)
                canvas.drawCircle(x, y, r, dotPaint)
            }

            // 6-point ice crystals
            val crystalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                strokeCap = Paint.Cap.ROUND
            }
            for (i in 0 until 10) {
                val cx = rng.nextFloat() * w
                val cy = rng.nextFloat() * h
                val cr = rng.nextFloat() * 6f + 5f
                val rot = rng.nextFloat() * 3.14f
                crystalPaint.color = Color.argb(rng.nextInt(65, 130), 225, 242, 255)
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
