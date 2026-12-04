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
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.TextUtils
import android.text.TextPaint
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

            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            views.setImageViewBitmap(R.id.widget_canvas, renderWidgetBitmap(context, state))

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPi = PendingIntent.getActivity(
                context, 100, openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_title, openAppPi)
            views.setOnClickPendingIntent(R.id.side_panel, openAppPi)

            for (i in dayBtnIds.indices) {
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

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun loadManrope(context: Context, weight: Int): Typeface {
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Typeface.Builder(context.assets, "fonts/Manrope.ttf")
                        .setFontVariationSettings("'wght' $weight")
                        .build()
                } else {
                    Typeface.createFromAsset(context.assets, "fonts/Manrope.ttf")
                }
            } catch (_: Exception) {
                Typeface.create("sans-serif", Typeface.BOLD)
            }
        }

        private fun renderWidgetBitmap(context: Context, state: ScheduleState): Bitmap {
            val w = 960
            val h = 480
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val fontBold = loadManrope(context, 700)
            val fontExtraBold = loadManrope(context, 800)

            // Rounded card clip
            val cardRect = RectF(2f, 2f, w - 2f, h - 2f)
            val cardPath = Path().apply {
                addRoundRect(cardRect, 48f, 48f, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(cardPath)

            // Dark matte graphite glass background
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    Color.rgb(34, 34, 38),
                    Color.rgb(20, 20, 23),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            // Frosted top sheen
            val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, 110f,
                    Color.argb(38, 220, 240, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), 110f, frostPaint)

            // Snowdrifts & hanging icicles
            val snowCapPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w.toFloat(), 0f)
                lineTo(w.toFloat(), 16f)
                cubicTo(900f, 26f, 855f, 12f, 800f, 22f)
                cubicTo(755f, 30f, 735f, 40f, 718f, 16f)
                cubicTo(675f, 10f, 620f, 24f, 575f, 14f)
                cubicTo(530f, 28f, 495f, 18f, 465f, 30f)
                cubicTo(445f, 38f, 425f, 14f, 380f, 18f)
                cubicTo(325f, 22f, 285f, 10f, 235f, 22f)
                cubicTo(195f, 32f, 175f, 42f, 155f, 16f)
                cubicTo(110f, 12f, 60f, 26f, 0f, 18f)
                close()
            }
            val snowCapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f, 0f, 0f, 42f,
                    intArrayOf(
                        Color.argb(235, 255, 255, 255),
                        Color.argb(215, 225, 240, 255),
                        Color.argb(170, 175, 205, 240)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(snowCapPath, snowCapPaint)

            val icicleXs = floatArrayOf(58f, 105f, 185f, 280f, 455f, 565f, 735f, 855f)
            val icicleHs = floatArrayOf(34f, 24f, 40f, 26f, 36f, 28f, 38f, 28f)
            for (k in icicleXs.indices) {
                val ix = icicleXs[k]
                val ih = icicleHs[k]
                val icicle = Path().apply {
                    moveTo(ix - 6f, 14f)
                    lineTo(ix + 6f, 14f)
                    lineTo(ix, 14f + ih)
                    close()
                }
                canvas.drawPath(icicle, snowCapPaint)
            }

            // Snowflakes & crystals
            val rng = Random(42)
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            for (i in 0 until 72) {
                val x = rng.nextFloat() * w
                val y = rng.nextFloat() * h
                val r = rng.nextFloat() * 3.8f + 1.3f
                dotPaint.color = Color.argb(rng.nextInt(45, 145), 240, 248, 255)
                canvas.drawCircle(x, y, r, dotPaint)
            }
            val crystalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                strokeCap = Paint.Cap.ROUND
            }
            for (i in 0 until 10) {
                val cx = rng.nextFloat() * w
                val cy = rng.nextFloat() * h
                val cr = rng.nextFloat() * 7f + 6f
                val rot = rng.nextFloat() * 3.14f
                crystalPaint.color = Color.argb(rng.nextInt(60, 125), 225, 242, 255)
                for (a in 0 until 3) {
                    val ang = rot + a * 1.0472f
                    val dx = cos(ang) * cr
                    val dy = sin(ang) * cr
                    canvas.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, crystalPaint)
                }
            }

            // Header: Title + Date + Day pills
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fontExtraBold
                textSize = 36f
                color = Color.WHITE
            }
            canvas.drawText("❄ Розклад", 36f, 70f, titlePaint)

            val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fontBold
                textSize = 23f
                color = Color.rgb(142, 142, 147)
            }
            canvas.drawText(state.dateLabel, 38f, 102f, datePaint)

            // Day switcher pills in top right
            val pillBar = RectF(w - 336f, 34f, w - 32f, 80f)
            val pillBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(18, 255, 255, 255)
            }
            canvas.drawRoundRect(pillBar, 23f, 23f, pillBarPaint)

            val pillWidth = (pillBar.width() - 12f) / 5f
            val pillActivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(46, 255, 255, 255)
            }
            val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fontExtraBold
                textSize = 21f
                textAlign = Paint.Align.CENTER
            }
            for (i in ScheduleData.days.indices) {
                val px = pillBar.left + 6f + i * pillWidth
                if (i == state.dayIndex) {
                    canvas.drawRoundRect(
                        RectF(px, pillBar.top + 5f, px + pillWidth, pillBar.bottom - 5f),
                        18f, 18f, pillActivePaint
                    )
                }
                pillTextPaint.color = if (i == state.dayIndex) Color.WHITE else Color.rgb(142, 142, 147)
                canvas.drawText(ScheduleData.days[i].shortName, px + pillWidth / 2f, pillBar.top + 30f, pillTextPaint)
            }

            // Left column: Lessons list
            val day = ScheduleData.days[state.dayIndex]
            val startY = 128f
            val rowH = 40f
            val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fontExtraBold
                textSize = 22f
            }
            val subjPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fontExtraBold
                textSize = 25f
            }
            val activeRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(30, 255, 255, 255)
            }

            day.lessons.forEachIndexed { i, lesson ->
                val bell = ScheduleData.bells.getOrNull(i) ?: return@forEachIndexed
                val y = startY + i * rowH
                val isActive = i == state.activeLessonIndex
                if (isActive) {
                    canvas.drawRoundRect(RectF(28f, y, 560f, y + 36f), 12f, 12f, activeRowPaint)
                }
                timePaint.color = if (isActive) Color.WHITE else Color.rgb(142, 142, 147)
                subjPaint.color = if (isActive) Color.WHITE else Color.rgb(235, 237, 245)

                canvas.drawText(bell.start, 40f, y + 26f, timePaint)
                val ellipsized = TextUtils.ellipsize(
                    lesson.resolve(state.isEvenDay),
                    subjPaint,
                    425f,
                    TextUtils.TruncateAt.END
                ).toString()
                canvas.drawText(ellipsized, 122f, y + 26f, subjPaint)
            }

            // Vertical divider
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(24, 255, 255, 255)
                strokeWidth = 2f
            }
            canvas.drawLine(582f, 134f, 582f, h - 34f, divPaint)

            // Right column: Status + Green Timer
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fontBold
                textSize = 21f
                color = Color.rgb(142, 142, 147)
            }
            val statusValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fontExtraBold
                textSize = 36f
                color = Color.WHITE
            }
            val timerValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fontExtraBold
                textSize = 44f
                color = Color.rgb(48, 209, 88)
            }

            val dtek = DtekStore.load(context)

            canvas.drawText(state.statusLabel, 610f, 162f, labelPaint)
            val statusText = TextUtils.ellipsize(
                state.statusValue,
                statusValPaint,
                318f,
                TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(statusText, 610f, 204f, statusValPaint)
            canvas.drawText(state.statusSub, 610f, 234f, labelPaint)

            canvas.drawText(state.timerLabel, 610f, 286f, labelPaint)
            canvas.drawText(state.timerValue, 610f, 334f, timerValPaint)
            canvas.drawText(state.timerSub, 610f, 366f, labelPaint)

            // DTEK block
            val dtekTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fontExtraBold
                textSize = 20f
                color = if (dtek.isOutageNow) Color.rgb(255, 69, 58) else Color.rgb(255, 214, 10)
            }
            val dtekSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fontBold
                textSize = 18f
                color = Color.rgb(174, 174, 178)
            }
            val dtekSummary = TextUtils.ellipsize("⚡ ${dtek.summary}", dtekTitlePaint, 318f, TextUtils.TruncateAt.END).toString()
            val dtekDetails = TextUtils.ellipsize(dtek.details, dtekSubPaint, 318f, TextUtils.TruncateAt.END).toString()
            canvas.drawText(dtekSummary, 610f, 412f, dtekTitlePaint)
            canvas.drawText(dtekDetails, 610f, 438f, dtekSubPaint)

            canvas.restore()

            // Outer subtle glass border
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = Color.argb(42, 255, 255, 255)
            }
            canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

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
