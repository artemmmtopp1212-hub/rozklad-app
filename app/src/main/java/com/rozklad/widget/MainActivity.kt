package com.rozklad.widget

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var selectedDay = ScheduleData.defaultTodayIndex()
    private var showAllDays = false
    private var currentTab = 0 // 0 = schedule, 1 = dtek
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            DtekFetcher.fetchAsync(this@MainActivity) {
                render()
                ScheduleWidgetProvider.updateAllWidgets(this@MainActivity)
                DtekWidgetProvider.updateAllWidgets(this@MainActivity)
            }
            handler.postDelayed(this, 30_000L)
        }
    }

    private lateinit var tabSchedule: ScrollView
    private lateinit var tabDtek: ScrollView
    private lateinit var navSchedule: Button
    private lateinit var navDtek: Button

    private lateinit var dateView: TextView
    private lateinit var statusView: TextView
    private lateinit var timerView: TextView
    private lateinit var btnViewMode: Button
    private lateinit var daysBar: LinearLayout

    private lateinit var btnSelectQueue: Button
    private lateinit var dtekTitleView: TextView
    private lateinit var dtekUpdatedView: TextView
    private lateinit var dtekCdLabelView: TextView
    private lateinit var dtekCdValueView: TextView
    private lateinit var dtekIntervalsContainer: LinearLayout

    private lateinit var lessonsContainer: LinearLayout
    private lateinit var dayButtons: List<Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tabSchedule = findViewById(R.id.tab_schedule)
        tabDtek = findViewById(R.id.tab_dtek)
        navSchedule = findViewById(R.id.nav_schedule)
        navDtek = findViewById(R.id.nav_dtek)

        dateView = findViewById(R.id.app_date)
        statusView = findViewById(R.id.app_status)
        timerView = findViewById(R.id.app_timer)
        btnViewMode = findViewById(R.id.btn_view_mode)
        daysBar = findViewById(R.id.app_days_bar)

        btnSelectQueue = findViewById(R.id.btn_select_queue)
        dtekTitleView = findViewById(R.id.app_dtek_title)
        dtekUpdatedView = findViewById(R.id.app_dtek_updated)
        dtekCdLabelView = findViewById(R.id.app_dtek_cd_label)
        dtekCdValueView = findViewById(R.id.app_dtek_cd_value)
        dtekIntervalsContainer = findViewById(R.id.app_dtek_intervals)
        lessonsContainer = findViewById(R.id.app_lessons)

        val boldFont = loadManrope(800)
        navSchedule.typeface = boldFont
        navDtek.typeface = boldFont
        btnViewMode.typeface = boldFont
        btnSelectQueue.typeface = boldFont
        dtekTitleView.typeface = boldFont
        dtekCdValueView.typeface = boldFont
        findViewById<TextView>(R.id.app_dtek_header).typeface = boldFont

        btnViewMode.setOnClickListener {
            bounceView(btnViewMode)
            showAllDays = !showAllDays
            render()
        }

        navSchedule.setOnClickListener { switchTab(0, navSchedule) }
        navDtek.setOnClickListener { switchTab(1, navDtek) }

        btnSelectQueue.setOnClickListener {
            bounceView(btnSelectQueue)
            showQueuePicker()
        }

        findViewById<Button>(R.id.btn_open_dtek).setOnClickListener { btn ->
            bounceView(btn)
            dtekUpdatedView.text = "Оновлення..."
            DtekFetcher.fetchAsync(this) {
                render()
                DtekWidgetProvider.updateAllWidgets(this)
            }
        }

        findViewById<LinearLayout>(R.id.card_dtek).setOnClickListener {
            DtekFetcher.fetchAsync(this) {
                render()
                DtekWidgetProvider.updateAllWidgets(this)
            }
        }

        dayButtons = listOf(
            findViewById(R.id.app_btn_mon),
            findViewById(R.id.app_btn_tue),
            findViewById(R.id.app_btn_wed),
            findViewById(R.id.app_btn_thu),
            findViewById(R.id.app_btn_fri)
        )

        dayButtons.forEachIndexed { idx, btn ->
            btn.typeface = boldFont
            btn.setOnClickListener {
                bounceView(btn)
                selectedDay = idx
                render()
            }
        }

        findViewById<Button>(R.id.btn_pin_widget).setOnClickListener {
            val manager = AppWidgetManager.getInstance(this)
            val provider = ComponentName(this, ScheduleWidgetProvider::class.java)
            if (manager.isRequestPinAppWidgetSupported) {
                manager.requestPinAppWidget(provider, null, null)
            }
            ScheduleWidgetProvider.updateAllWidgets(this)
        }

        findViewById<Button>(R.id.btn_pin_dtek_widget).setOnClickListener {
            val manager = AppWidgetManager.getInstance(this)
            val provider = ComponentName(this, DtekWidgetProvider::class.java)
            if (manager.isRequestPinAppWidgetSupported) {
                manager.requestPinAppWidget(provider, null, null)
            }
            DtekWidgetProvider.updateAllWidgets(this)
        }

        findViewById<Button>(R.id.btn_check_update).setOnClickListener {
            AppUpdater.checkForUpdates(this, silentIfLatest = false)
        }

        AppUpdater.checkForUpdates(this, silentIfLatest = true)
        render()
    }

    private fun showQueuePicker() {
        val groups = DtekStore.getGroups(this)
        val labels = groups.map {
            if (it.startsWith("100")) "ЦЕК ${it.removePrefix("100")}" else "Черга $it"
        }.toTypedArray()
        val currentIdx = groups.indexOf(DtekStore.getQueue(this)).coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle("Оберіть чергу ДТЕК")
            .setSingleChoiceItems(labels, currentIdx) { dialog, which ->
                DtekStore.setQueue(this, groups[which])
                dialog.dismiss()
                dtekUpdatedView.text = "Завантаження черги ${groups[which]}..."
                DtekFetcher.fetchAsync(this) {
                    render()
                    DtekWidgetProvider.updateAllWidgets(this)
                }
            }
            .setNegativeButton("Скасувати", null)
            .show()
    }

    private fun switchTab(target: Int, clickedBtn: View) {
        bounceView(clickedBtn)
        if (currentTab == target) return
        currentTab = target

        val incoming = if (target == 0) tabSchedule else tabDtek
        val outgoing = if (target == 0) tabDtek else tabSchedule
        val slideOffset = if (target == 1) 48f else -48f

        navSchedule.setBackgroundResource(if (target == 0) R.drawable.widget_pill_active else 0)
        navSchedule.setTextColor(if (target == 0) Color.WHITE else Color.parseColor("#8E8E93"))
        navDtek.setBackgroundResource(if (target == 1) R.drawable.widget_pill_active else 0)
        navDtek.setTextColor(if (target == 1) Color.WHITE else Color.parseColor("#8E8E93"))

        outgoing.animate()
            .alpha(0f)
            .setDuration(140)
            .withEndAction {
                outgoing.visibility = View.GONE
                incoming.alpha = 0f
                incoming.translationX = slideOffset
                incoming.visibility = View.VISIBLE
                incoming.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setDuration(220)
                    .setInterpolator(OvershootInterpolator(0.8f))
                    .start()
            }.start()
    }

    private fun bounceView(v: View) {
        v.animate()
            .scaleX(0.92f).scaleY(0.92f)
            .setDuration(75)
            .withEndAction {
                v.animate().scaleX(1f).scaleY(1f).setDuration(180)
                    .setInterpolator(OvershootInterpolator()).start()
            }.start()
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
        ScheduleWidgetProvider.updateAllWidgets(this)
        DtekWidgetProvider.updateAllWidgets(this)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun render() {
        val state = ScheduleData.computeState(selectedDay)
        val day = ScheduleData.days[state.dayIndex]

        dateView.text = state.dateLabel
        statusView.text = "${state.statusLabel}: ${state.statusValue}"
        timerView.text = "${state.timerLabel}: ${state.timerValue}"

        // Render DTEK tab
        val dtek = DtekStore.load(this)
        val queueLabel = if (dtek.queue.startsWith("100")) "ЦЕК ${dtek.queue.removePrefix("100")}" else "Черга ${dtek.queue}"
        btnSelectQueue.text = "$queueLabel ▾"
        dtekTitleView.text = "$queueLabel · ${dtek.summary.substringBefore(" · ")}"
        dtekTitleView.setTextColor(if (dtek.isOutageNow) Color.parseColor("#FF453A") else Color.parseColor("#30D158"))
        dtekUpdatedView.text = if (dtek.updatedAt.isNotEmpty()) "Оновлено о ${dtek.updatedAt}" else "Натисніть Оновити"
        dtekCdLabelView.text = dtek.countdownLabel
        dtekCdValueView.text = "⚡ ${dtek.countdownValue}"

        dtekIntervalsContainer.removeAllViews()
        val intervalLines = dtek.details.split("\n", ",").map { it.trim() }.filter { it.isNotEmpty() }
        intervalLines.forEachIndexed { idx, line ->
            val card = TextView(this).apply {
                text = "•  $line"
                textSize = 15f
                typeface = loadManrope(700)
                setTextColor(Color.WHITE)
                setPadding(28, 20, 28, 20)
                setBackgroundResource(R.drawable.card_bg)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 10 }
            }
            card.alpha = 0f
            card.translationY = 16f
            card.animate().alpha(1f).translationY(0f).setStartDelay((idx * 40).toLong()).setDuration(200).start()
            dtekIntervalsContainer.addView(card)
        }

        // Render Schedule tab
        btnViewMode.text = if (showAllDays) "По днях" else "Всі дні"
        daysBar.visibility = if (showAllDays) View.GONE else View.VISIBLE

        dayButtons.forEachIndexed { i, btn ->
            val active = i == state.dayIndex
            btn.setBackgroundResource(if (active) R.drawable.widget_pill_active else 0)
            btn.setTextColor(if (active) Color.WHITE else Color.parseColor("#8E8E93"))
        }

        lessonsContainer.removeAllViews()
        if (showAllDays) {
            var animIdx = 0
            ScheduleData.days.forEachIndexed { dIdx, d ->
                val dayHeader = TextView(this).apply {
                    text = if (dIdx == state.todayIndex) "${d.fullName} · Сьогодні" else d.fullName
                    textSize = 15f
                    typeface = loadManrope(800)
                    setTextColor(if (dIdx == state.todayIndex) Color.parseColor("#30D158") else Color.parseColor("#8E8E93"))
                    setPadding(8, if (dIdx == 0) 4 else 18, 8, 8)
                }
                lessonsContainer.addView(dayHeader)

                d.lessons.forEachIndexed { i, lesson ->
                    val bell = ScheduleData.bells.getOrNull(i) ?: return@forEachIndexed
                    val isActive = dIdx == state.todayIndex && i == state.activeLessonIndex
                    addLessonRow(bell, lesson.resolve(state.isEvenDay), isActive, animIdx++)
                }
            }
        } else {
            day.lessons.forEachIndexed { i, lesson ->
                val bell = ScheduleData.bells.getOrNull(i) ?: return@forEachIndexed
                val isActive = i == state.activeLessonIndex
                addLessonRow(bell, lesson.resolve(state.isEvenDay), isActive, i)
            }
        }
    }

    private fun addLessonRow(bell: BellSlot, title: String, isActive: Boolean, animIndex: Int) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(28, 22, 28, 22)
            setBackgroundResource(if (isActive) R.drawable.widget_row_active else R.drawable.card_bg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 12 }
        }

        val timeTv = TextView(this).apply {
            text = "${bell.start}\n${bell.end}"
            textSize = 12f
            typeface = loadManrope(700)
            setTextColor(if (isActive) Color.WHITE else Color.parseColor("#8E8E93"))
            layoutParams = LinearLayout.LayoutParams(130, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        val subjTv = TextView(this).apply {
            text = title
            textSize = 16f
            typeface = loadManrope(800)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        row.addView(timeTv)
        row.addView(subjTv)
        row.alpha = 0f
        row.translationY = 22f
        row.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay((animIndex.coerceAtMost(12) * 30).toLong())
            .setDuration(220)
            .start()

        if (isActive) {
            ObjectAnimator.ofFloat(row, "alpha", 1f, 0.72f, 1f).apply {
                duration = 2200
                repeatCount = ValueAnimator.INFINITE
                startDelay = 300
                start()
            }
        }

        lessonsContainer.addView(row)
    }

    private fun loadManrope(weight: Int): Typeface {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Typeface.Builder(assets, "fonts/Manrope.ttf")
                    .setFontVariationSettings("'wght' $weight")
                    .build()
            } else {
                Typeface.createFromAsset(assets, "fonts/Manrope.ttf")
            }
        } catch (_: Exception) {
            Typeface.create("sans-serif", Typeface.BOLD)
        }
    }
}
