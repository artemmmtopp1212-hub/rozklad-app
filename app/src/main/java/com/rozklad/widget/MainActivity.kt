package com.rozklad.widget

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Dialog
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.airbnb.lottie.LottieAnimationView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsControllerCompat
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private var selectedDay = ScheduleData.defaultTodayIndex()
    private var showAllDays = false
    private var dtekShowTomorrow = false
    private var selectedCourseFilter = "Всі"
    private var homeworkItems: List<HomeworkItem> = emptyList()
    private var currentTab = 0 // 0 = schedule, 1 = dtek, 2 = homework, 3 = settings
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

    private lateinit var rootBg: FrameLayout
    private lateinit var snowView: SnowView

    private lateinit var tabSchedule: ScrollView
    private lateinit var tabDtek: ScrollView
    private lateinit var tabHomework: ScrollView
    private lateinit var tabSettings: ScrollView

    private lateinit var navSchedule: View
    private lateinit var navDtek: View
    private lateinit var navHomework: TextView
    private lateinit var navSettings: View

    private lateinit var dateView: TextView
    private lateinit var statusView: TextView
    private lateinit var timerView: TextView
    private lateinit var schedProgress: ProgressBar
    private lateinit var btnViewMode: Button
    private lateinit var daysBar: LinearLayout

    private lateinit var btnSelectQueue: Button
    private lateinit var btnDtekToday: Button
    private lateinit var btnDtekTomorrow: Button
    private lateinit var dtekTitleView: TextView
    private lateinit var dtekUpdatedView: TextView
    private lateinit var dtekCdLabelView: TextView
    private lateinit var dtekCdValueView: TextView
    private lateinit var dtekProgress: ProgressBar
    private lateinit var dtekIntervalsContainer: LinearLayout

    private lateinit var btnHwFilter: Button
    private lateinit var btnHwRefresh: Button
    private lateinit var hwSubView: TextView
    private lateinit var hwListContainer: LinearLayout

    private lateinit var themesContainer: LinearLayout
    private lateinit var btnToggleSnow: Button
    private lateinit var btnToggleNotif: Button
    private lateinit var btnSettingsQueue: Button

    private lateinit var lessonsContainer: LinearLayout
    private lateinit var dayButtons: List<Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        rootBg = findViewById(R.id.root_bg)
        snowView = findViewById(R.id.snow_view)

        tabSchedule = findViewById(R.id.tab_schedule)
        tabDtek = findViewById(R.id.tab_dtek)
        tabHomework = findViewById(R.id.tab_homework)
        tabSettings = findViewById(R.id.tab_settings)

        navSchedule = findViewById(R.id.nav_schedule)
        navDtek = findViewById(R.id.nav_dtek)
        navHomework = findViewById(R.id.nav_homework)
        navSettings = findViewById(R.id.nav_settings)

        dateView = findViewById(R.id.app_date)
        statusView = findViewById(R.id.app_status)
        timerView = findViewById(R.id.app_timer)
        schedProgress = findViewById(R.id.sched_progress)
        btnViewMode = findViewById(R.id.btn_view_mode)
        daysBar = findViewById(R.id.app_days_bar)

        btnSelectQueue = findViewById(R.id.btn_select_queue)
        btnDtekToday = findViewById(R.id.btn_dtek_today)
        btnDtekTomorrow = findViewById(R.id.btn_dtek_tomorrow)
        dtekTitleView = findViewById(R.id.app_dtek_title)
        dtekUpdatedView = findViewById(R.id.app_dtek_updated)
        dtekCdLabelView = findViewById(R.id.app_dtek_cd_label)
        dtekCdValueView = findViewById(R.id.app_dtek_cd_value)
        dtekProgress = findViewById(R.id.dtek_progress)
        dtekIntervalsContainer = findViewById(R.id.app_dtek_intervals)

        btnHwFilter = findViewById(R.id.btn_hw_filter)
        btnHwRefresh = findViewById(R.id.btn_hw_refresh)
        hwSubView = findViewById(R.id.app_hw_sub)
        hwListContainer = findViewById(R.id.app_hw_list)

        themesContainer = findViewById(R.id.settings_themes_container)
        btnToggleSnow = findViewById(R.id.btn_toggle_snow)
        btnToggleNotif = findViewById(R.id.btn_toggle_notif)
        btnSettingsQueue = findViewById(R.id.btn_settings_queue)
        lessonsContainer = findViewById(R.id.app_lessons)

        val boldFont = loadManrope(800)
        navHomework.typeface = boldFont
        btnViewMode.typeface = boldFont
        btnSelectQueue.typeface = boldFont
        btnDtekToday.typeface = boldFont
        btnDtekTomorrow.typeface = boldFont
        btnHwFilter.typeface = boldFont
        btnHwRefresh.typeface = boldFont
        dtekTitleView.typeface = boldFont
        dtekCdValueView.typeface = boldFont
        btnToggleSnow.typeface = boldFont
        btnToggleNotif.typeface = boldFont
        btnSettingsQueue.typeface = boldFont
        findViewById<TextView>(R.id.app_sched_title).typeface = boldFont
        findViewById<TextView>(R.id.app_dtek_header).typeface = boldFont
        findViewById<TextView>(R.id.app_hw_header).typeface = boldFont
        findViewById<TextView>(R.id.app_settings_title).typeface = boldFont
        findViewById<TextView>(R.id.app_version_label).text = "Швидкий Доступ · v${BuildConfig.VERSION_NAME}"

        navSchedule.setOnClickListener { switchTab(0, navSchedule) }
        navDtek.setOnClickListener { switchTab(1, navDtek) }
        navHomework.setOnClickListener { switchTab(2, navHomework) }
        navSettings.setOnClickListener { switchTab(3, navSettings) }

        btnHwFilter.setOnClickListener {
            bounceView(btnHwFilter)
            showCourseFilterPicker()
        }

        btnHwRefresh.setOnClickListener {
            bounceView(btnHwRefresh)
            hwSubView.text = "Оновлення з Classroom..."
            HomeworkStore.fetchAsync(this) { list ->
                if (list != null) {
                    homeworkItems = list
                    hwSubView.text = "Google Classroom · ${list.size} завдань"
                } else {
                    hwSubView.text = "Не вдалося оновити"
                }
                renderHomework()
            }
        }

        AlertStore.fetchAsync(this) {
            if (currentTab == 0) render()
        }

        homeworkItems = HomeworkStore.loadCached(this)
        HomeworkStore.fetchAsync(this) { list ->
            if (list != null) {
                homeworkItems = list
                hwSubView.text = "Google Classroom · ${list.size} завдань"
                renderHomework()
            } else if (homeworkItems.isEmpty()) {
                hwSubView.text = "Помилка завантаження · натисніть ↻"
                renderHomework(isError = true)
            }
        }

        btnViewMode.setOnClickListener {
            bounceView(btnViewMode)
            showAllDays = !showAllDays
            render()
        }

        btnSelectQueue.setOnClickListener {
            bounceView(btnSelectQueue)
            showQueuePicker()
        }

        btnSettingsQueue.setOnClickListener {
            bounceView(btnSettingsQueue)
            showQueuePicker()
        }

        btnToggleSnow.setOnClickListener {
            bounceView(btnToggleSnow)
            val next = !ThemeStore.isSnowEnabled(this)
            ThemeStore.setSnowEnabled(this, next)
            applyTheme()
        }

        btnToggleNotif.setOnClickListener {
            bounceView(btnToggleNotif)
            val next = !ThemeStore.isNotificationsEnabled(this)
            ThemeStore.setNotificationsEnabled(this, next)
            if (next && Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
            NotificationScheduler.rescheduleAll(this)
            applyTheme()
        }

        btnDtekToday.setOnClickListener {
            bounceView(btnDtekToday)
            dtekShowTomorrow = false
            render()
        }

        btnDtekTomorrow.setOnClickListener {
            bounceView(btnDtekTomorrow)
            dtekShowTomorrow = true
            render()
        }

        if (ThemeStore.isNotificationsEnabled(this) && Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }
        NotificationScheduler.rescheduleAll(this)

        findViewById<Button>(R.id.btn_open_dtek).setOnClickListener { btn ->
            bounceView(btn)
            dtekUpdatedView.text = "Оновлення..."
            DtekFetcher.fetchAsync(this) {
                render()
                DtekWidgetProvider.updateAllWidgets(this)
            }
        }

        findViewById<LinearLayout>(R.id.card_dtek).setOnClickListener { v ->
            bounceView(v)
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

        findViewById<Button>(R.id.btn_pin_widget).setOnClickListener { btn ->
            bounceView(btn)
            val manager = AppWidgetManager.getInstance(this)
            val provider = ComponentName(this, ScheduleWidgetProvider::class.java)
            if (manager.isRequestPinAppWidgetSupported) {
                manager.requestPinAppWidget(provider, null, null)
            }
            ScheduleWidgetProvider.updateAllWidgets(this)
        }

        findViewById<Button>(R.id.btn_pin_dtek_widget).setOnClickListener { btn ->
            bounceView(btn)
            val manager = AppWidgetManager.getInstance(this)
            val provider = ComponentName(this, DtekWidgetProvider::class.java)
            if (manager.isRequestPinAppWidgetSupported) {
                manager.requestPinAppWidget(provider, null, null)
            }
            DtekWidgetProvider.updateAllWidgets(this)
        }

        findViewById<Button>(R.id.btn_check_update).setOnClickListener { btn ->
            bounceView(btn)
            AppUpdater.checkForUpdates(this, silentIfLatest = false)
        }

        findViewById<Button>(R.id.btn_share_schedule).setOnClickListener { btn ->
            bounceView(btn)
            ShareHelper.showShareDialog(
                this,
                "✦ Поділитися розкладом",
                ShareHelper.buildScheduleText(selectedDay, showAllDays)
            )
        }

        findViewById<Button>(R.id.btn_share_dtek).setOnClickListener { btn ->
            bounceView(btn)
            ShareHelper.showShareDialog(
                this,
                "◆ Поділитися графіком світла",
                ShareHelper.buildDtekText(this, dtekShowTomorrow)
            )
        }

        findViewById<Button>(R.id.btn_share_hw).setOnClickListener { btn ->
            bounceView(btn)
            ShareHelper.showShareDialog(
                this,
                "◈ Поділитися ДЗ",
                ShareHelper.buildHomeworkText(homeworkItems, selectedCourseFilter)
            )
        }

        findViewById<Button>(R.id.btn_share_tomorrow).setOnClickListener { btn ->
            bounceView(btn)
            ShareHelper.showShareDialog(
                this,
                "✦ Все на завтра",
                ShareHelper.buildTomorrowDigest(this, homeworkItems)
            )
        }

        AppUpdater.checkForUpdates(this, silentIfLatest = true)
        applyTheme()
        render()
        renderHomework()
    }

    private fun showCourseFilterPicker() {
        val courses = listOf("Всі") + homeworkItems.map { it.course }.filter { it.isNotBlank() }.distinct().sorted()
        val idx = courses.indexOf(selectedCourseFilter).coerceAtLeast(0)
        CustomDialog.showListPicker(
            context = this,
            title = "◈ Предмет Classroom",
            items = courses,
            selectedIndex = idx
        ) { which ->
            selectedCourseFilter = courses[which]
            btnHwFilter.text = if (selectedCourseFilter == "Всі") "Всі ▾" else "${selectedCourseFilter.take(10)} ▾"
            renderHomework()
        }
    }

    private fun renderHomework(isError: Boolean = false) {
        val theme = ThemeStore.getTheme(this)
        val bold = loadManrope(800)
        val med = loadManrope(600)
        hwListContainer.removeAllViews()

        val filtered = if (selectedCourseFilter == "Всі") {
            homeworkItems
        } else {
            homeworkItems.filter { it.course == selectedCourseFilter }
        }

        if (filtered.isEmpty()) {
            val tv = TextView(this).apply {
                text = if (isError) "Не вдалося завантажити завдання. Натисніть ↻ вгорі." else "Завантаження завдань..."
                textSize = 14f
                typeface = med
                setTextColor(Color.parseColor("#8E8E93"))
                setPadding(16, 20, 16, 20)
            }
            hwListContainer.addView(tv)
            return
        }

        filtered.take(40).forEachIndexed { idx, item ->
            val done = HomeworkStore.isDone(this, item.uniqueKey)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(36, 28, 36, 28)
                background = GradientDrawable().apply {
                    setColor(theme.cardColor)
                    cornerRadius = 36f
                    if (done) setStroke(2, Color.argb(60, 48, 209, 88))
                }
                alpha = if (done) 0.55f else 1f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 14 }
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val courseTv = TextView(this).apply {
                text = if (done) "✓  ${item.course}" else item.course
                textSize = 12f
                typeface = bold
                setTextColor(if (done) Color.parseColor("#30D158") else Color.parseColor("#FF9500"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            topRow.addView(courseTv)

            if (item.grade.isNotBlank()) {
                val gradeTv = TextView(this).apply {
                    text = if (item.maxPoints.isNotBlank()) "★ ${item.grade}/${item.maxPoints}  " else "★ ${item.grade}  "
                    textSize = 11f
                    typeface = bold
                    setTextColor(Color.parseColor("#30D158"))
                }
                topRow.addView(gradeTv)
            }

            if (item.due.isNotBlank()) {
                val dueTv = TextView(this).apply {
                    text = "до ${item.due}"
                    textSize = 11f
                    typeface = bold
                    setTextColor(Color.parseColor("#8E8E93"))
                }
                topRow.addView(dueTv)
            }

            val titleTv = TextView(this).apply {
                text = item.title
                textSize = 15f
                typeface = bold
                setTextColor(Color.WHITE)
                setPadding(0, 8, 0, 0)
                maxLines = 2
            }

            card.addView(topRow)
            card.addView(titleTv)

            if (item.description.isNotBlank()) {
                val descTv = TextView(this).apply {
                    text = item.description.replace("\n", " ").trim()
                    textSize = 12f
                    typeface = med
                    setTextColor(Color.parseColor("#8E8E93"))
                    setPadding(0, 6, 0, 0)
                    maxLines = 2
                }
                card.addView(descTv)
            }

            card.setOnClickListener {
                bounceView(card)
                showHomeworkDialog(item)
            }

            card.translationY = 18f
            card.animate().translationY(0f).setStartDelay((idx.coerceAtMost(10) * 25).toLong()).setDuration(200).start()
            hwListContainer.addView(card)
        }
    }

    private fun showHomeworkDialog(item: HomeworkItem) {
        val theme = ThemeStore.getTheme(this)
        val bold = loadManrope(800)
        val med = loadManrope(600)
        val done = HomeworkStore.isDone(this, item.uniqueKey)

        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(theme.cardColor)
                cornerRadius = 48f
                setStroke(2, Color.argb(45, 255, 255, 255))
            }
            setPadding(36, 36, 36, 30)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val courseTv = TextView(this).apply {
            text = "◈ ${item.course}"
            textSize = 15f
            typeface = bold
            setTextColor(Color.parseColor("#FF9500"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        headerRow.addView(courseTv)

        if (item.grade.isNotBlank() || item.maxPoints.isNotBlank()) {
            val gradeStr = when {
                item.grade.isNotBlank() && item.maxPoints.isNotBlank() -> "★ ${item.grade} / ${item.maxPoints}"
                item.grade.isNotBlank() -> "★ ${item.grade}"
                else -> "Макс: ${item.maxPoints}"
            }
            val gradeBadge = TextView(this).apply {
                text = gradeStr
                textSize = 12f
                typeface = bold
                setTextColor(if (item.grade.isNotBlank()) Color.parseColor("#30D158") else Color.parseColor("#8E8E93"))
                setPadding(18, 8, 18, 8)
                background = GradientDrawable().apply {
                    setColor(Color.argb(24, 255, 255, 255))
                    cornerRadius = 999f
                }
            }
            headerRow.addView(gradeBadge)
        }
        root.addView(headerRow)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (resources.displayMetrics.heightPixels * 0.52).toInt()
            ).apply { topMargin = 14 }
        }
        val bodyCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val titleTv = TextView(this).apply {
            text = item.title
            textSize = 16f
            typeface = bold
            setTextColor(Color.WHITE)
        }
        bodyCol.addView(titleTv)

        if (item.due.isNotBlank()) {
            val dueTv = TextView(this).apply {
                text = "◷ Термін здачі: ${item.due}"
                textSize = 12f
                typeface = med
                setTextColor(Color.parseColor("#8E8E93"))
                setPadding(0, 6, 0, 0)
            }
            bodyCol.addView(dueTv)
        }

        if (item.description.isNotBlank()) {
            val descTv = TextView(this).apply {
                text = item.description.trim()
                textSize = 13f
                typeface = med
                setTextColor(Color.parseColor("#D1D5DB"))
                setPadding(0, 14, 0, 10)
            }
            bodyCol.addView(descTv)
        }

        if (item.attachments.isNotEmpty()) {
            val attHeader = TextView(this).apply {
                text = "▶ Прикріплені відео та матеріали"
                textSize = 12f
                typeface = bold
                setTextColor(Color.parseColor("#8E8E93"))
                setPadding(0, 12, 0, 8)
            }
            bodyCol.addView(attHeader)

            item.attachments.forEach { att ->
                val attCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = GradientDrawable().apply {
                        setColor(Color.argb(22, 255, 255, 255))
                        cornerRadius = 26f
                        setStroke(1, Color.argb(28, 255, 255, 255))
                    }
                    setPadding(16, 16, 16, 16)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 12 }
                }

                if (att.thumbUrl.isNotBlank()) {
                    val frame = FrameLayout(this).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            300
                        ).apply { bottomMargin = 10 }
                    }
                    val img = ImageView(this).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }
                    val playOverlay = TextView(this).apply {
                        text = "▶"
                        textSize = 24f
                        setTextColor(Color.WHITE)
                        gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            setColor(Color.argb(140, 0, 0, 0))
                            cornerRadius = 999f
                        }
                        layoutParams = FrameLayout.LayoutParams(96, 96, Gravity.CENTER)
                    }
                    frame.addView(img)
                    frame.addView(playOverlay)
                    attCard.addView(frame)

                    thread {
                        try {
                            val stream = URL(att.thumbUrl).openStream()
                            val bmp = BitmapFactory.decodeStream(stream)
                            if (bmp != null) {
                                runOnUiThread { img.setImageBitmap(bmp) }
                            }
                        } catch (_: Exception) {}
                    }
                }

                val attTitle = TextView(this).apply {
                    text = if (att.type == "youtube") "▶ ${att.title}" else "◈ ${att.title}"
                    textSize = 13f
                    typeface = bold
                    setTextColor(Color.WHITE)
                }
                attCard.addView(attTitle)

                attCard.setOnClickListener {
                    if (att.url.isNotBlank()) {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(att.url)))
                    }
                }
                bodyCol.addView(attCard)
            }
        }

        scroll.addView(bodyCol)
        root.addView(scroll)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, 18, 0, 0)
        }

        val doneBtn = Button(this).apply {
            text = if (done) "✕ Не зроблено" else "✓ Зроблено"
            isAllCaps = false
            textSize = 12f
            typeface = bold
            setTextColor(if (done) Color.parseColor("#8E8E93") else Color.parseColor("#30D158"))
            background = GradientDrawable().apply {
                setColor(Color.argb(18, 255, 255, 255))
                cornerRadius = 999f
            }
            setPadding(24, 10, 24, 10)
            setOnClickListener {
                HomeworkStore.toggleDone(this@MainActivity, item.uniqueKey)
                dialog.dismiss()
                renderHomework()
            }
        }

        val openBtn = Button(this).apply {
            text = "↗ Classroom"
            isAllCaps = false
            textSize = 12f
            typeface = bold
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.argb(24, 255, 255, 255))
                cornerRadius = 999f
            }
            setPadding(24, 10, 24, 10)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = 10 }
            setOnClickListener {
                if (item.link.isNotBlank()) {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.link)))
                }
            }
        }

        val copyBtn = Button(this).apply {
            text = "⎘ Копіювати"
            isAllCaps = false
            textSize = 12f
            typeface = bold
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.argb(52, 255, 255, 255))
                cornerRadius = 999f
            }
            setPadding(24, 10, 24, 10)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = 10 }
            setOnClickListener {
                val fullText = "${item.title}\n\n${item.description.trim()}"
                val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("ДЗ", fullText))
                Toast.makeText(this@MainActivity, "Скопійовано!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }

        btnRow.addView(doneBtn)
        btnRow.addView(openBtn)
        btnRow.addView(copyBtn)
        root.addView(btnRow)

        dialog.setContentView(root)
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        root.scaleX = 0.88f
        root.scaleY = 0.88f
        root.alpha = 0f
        dialog.show()
        root.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220)
            .setInterpolator(OvershootInterpolator(1.1f)).start()
    }

    private fun stylePillButton(
        view: TextView,
        bgColor: Int,
        txtColor: Int,
        strokeColor: Int = 0,
        radius: Float = 48f
    ) {
        if (view is Button) {
            view.backgroundTintList = null
        }
        view.background = GradientDrawable().apply {
            setColor(bgColor)
            cornerRadius = radius
            if (strokeColor != 0) setStroke(2, strokeColor)
        }
        view.setTextColor(txtColor)
    }

    private fun contrastOn(color: Int): Int {
        val luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0
        return if (luminance > 0.65) Color.parseColor("#222222") else Color.WHITE
    }

    private fun applyTheme() {
        val theme = ThemeStore.getTheme(this)
        val snowOn = ThemeStore.isSnowEnabled(this)

        if (theme == AppTheme.LIQUID) {
            rootBg.background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#131D24"),
                    Color.parseColor("#243642"),
                    Color.parseColor("#3B5260"),
                    Color.parseColor("#121B22")
                )
            )
            window.statusBarColor = Color.parseColor("#131D24")
        } else if (theme == AppTheme.VAULTA) {
            rootBg.background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.parseColor("#2B6BFF"),
                    Color.parseColor("#112966"),
                    Color.parseColor("#060B18"),
                    Color.parseColor("#040710")
                )
            )
            window.statusBarColor = Color.parseColor("#2B6BFF")
        } else {
            rootBg.setBackgroundColor(theme.bgColor)
            window.statusBarColor = theme.bgColor
        }
        window.navigationBarColor = theme.bgColor
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = theme.isLight
            isAppearanceLightNavigationBars = theme.isLight
        }
        snowView.visibility = if (snowOn) View.VISIBLE else View.GONE
        btnToggleSnow.text = if (snowOn) "✦ Сніг у додатку: Увімкнено" else "✦ Сніг у додатку: Вимкнено"
        val notifOn = ThemeStore.isNotificationsEnabled(this)
        btnToggleNotif.text = if (notifOn) "◷ Сповіщення: Увімкнено" else "◷ Сповіщення: Вимкнено"

        val badgeDrawable = GradientDrawable().apply {
            setColor(theme.badgeBg)
            cornerRadius = 40f
        }
        findViewById<TextView>(R.id.app_dtek_icon_top).background = badgeDrawable
        findViewById<TextView>(R.id.app_dtek_badge).background = badgeDrawable

        fun makeCardDrawable() = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (theme == AppTheme.LIQUID) {
                intArrayOf(Color.argb(48, 255, 255, 255), Color.argb(18, 255, 255, 255))
            } else {
                intArrayOf(theme.cardColor, theme.cardColor)
            }
        ).apply {
            cornerRadius = 56f
            setStroke(2, theme.borderColor)
        }
        findViewById<LinearLayout>(R.id.card_sched_status).background = makeCardDrawable()
        findViewById<LinearLayout>(R.id.card_dtek).background = makeCardDrawable()
        findViewById<LinearLayout>(R.id.card_dtek_timeline).background = makeCardDrawable()

        // Text colors adaptive to light/dark themes
        findViewById<TextView>(R.id.app_sched_title).setTextColor(theme.textPrimary)
        dateView.setTextColor(theme.textSecondary)
        statusView.setTextColor(theme.textPrimary)
        timerView.setTextColor(theme.accentColor)
        findViewById<TextView>(R.id.app_dtek_header).setTextColor(theme.textPrimary)
        dtekUpdatedView.setTextColor(theme.textSecondary)
        dtekCdLabelView.setTextColor(theme.textSecondary)
        dtekCdValueView.setTextColor(theme.textPrimary)
        findViewById<TextView>(R.id.app_dtek_footer_time).setTextColor(theme.textSecondary)
        findViewById<TextView>(R.id.app_settings_title).setTextColor(theme.textPrimary)
        findViewById<TextView>(R.id.app_version_label).setTextColor(theme.textSecondary)

        // Track & Bottom Bar
        findViewById<LinearLayout>(R.id.app_days_bar).background = GradientDrawable().apply {
            setColor(theme.pillBgColor)
            cornerRadius = 44f
        }
        (btnDtekToday.parent as? View)?.background = GradientDrawable().apply {
            setColor(theme.pillBgColor)
            cornerRadius = 44f
        }
        findViewById<View>(R.id.bottom_nav_bar).background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (theme == AppTheme.LIQUID) {
                intArrayOf(Color.argb(52, 255, 255, 255), Color.argb(20, 255, 255, 255))
            } else {
                intArrayOf(theme.cardColor, theme.cardColor)
            }
        ).apply {
            cornerRadius = 999f
            setStroke(2, theme.borderColor)
        }

        // Secondary action pills & primary CTAs (remove Material3 purple tint everywhere)
        stylePillButton(btnViewMode, theme.cardColor, theme.textPrimary, theme.borderColor)
        stylePillButton(btnSelectQueue, theme.cardColor, theme.textPrimary, theme.borderColor)
        stylePillButton(btnToggleSnow, theme.cardColor, theme.textPrimary, theme.borderColor, 40f)
        stylePillButton(btnToggleNotif, theme.cardColor, theme.textPrimary, theme.borderColor, 40f)
        stylePillButton(btnSettingsQueue, theme.cardColor, theme.textPrimary, theme.borderColor, 40f)
        findViewById<Button>(R.id.btn_pin_widget)?.let { stylePillButton(it, theme.cardColor, theme.textPrimary, theme.borderColor, 44f) }
        findViewById<Button>(R.id.btn_share_schedule)?.let { stylePillButton(it, theme.cardColor, theme.textPrimary, theme.borderColor, 44f) }
        findViewById<Button>(R.id.btn_pin_dtek_widget)?.let { stylePillButton(it, theme.cardColor, theme.textPrimary, theme.borderColor, 44f) }
        findViewById<Button>(R.id.btn_share_dtek)?.let { stylePillButton(it, theme.cardColor, theme.textPrimary, theme.borderColor, 44f) }
        findViewById<Button>(R.id.btn_share_tomorrow)?.let { stylePillButton(it, theme.cardColor, theme.textPrimary, theme.borderColor, 40f) }
        findViewById<Button>(R.id.btn_check_update)?.let { stylePillButton(it, theme.accentColor, contrastOn(theme.accentColor), 0, 40f) }
        findViewById<Button>(R.id.btn_open_dtek)?.let { stylePillButton(it, theme.accentColor, contrastOn(theme.accentColor), 0, 48f) }

        val navIndicator = findViewById<View>(R.id.nav_indicator)
        navIndicator?.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (theme == AppTheme.LIQUID) {
                intArrayOf(Color.argb(65, 255, 255, 255), Color.argb(28, 255, 255, 255))
            } else {
                intArrayOf(theme.pillBgColor, theme.pillBgColor)
            }
        ).apply {
            cornerRadius = 999f
            setStroke(2, if (theme == AppTheme.LIQUID) Color.argb(110, 255, 255, 255) else theme.borderColor)
        }
        val navs = listOf(navSchedule, navDtek, navHomework, navSettings)
        val navLabels = listOf(
            findViewById<TextView>(R.id.nav_schedule_label),
            findViewById<TextView>(R.id.nav_dtek_label),
            navHomework,
            findViewById<TextView>(R.id.nav_settings_label)
        )
        navs.forEachIndexed { idx, btn ->
            btn.background = null
            val isSel = idx == currentTab
            navLabels[idx]?.setTextColor(if (isSel) (if (theme == AppTheme.LIQUID) Color.WHITE else theme.accentColor) else theme.textSecondary)
        }
        navs[currentTab].post {
            val targetBtn = navs[currentTab]
            navIndicator?.let { ind ->
                val lp = ind.layoutParams
                lp.width = targetBtn.width
                ind.layoutParams = lp
                ind.translationX = targetBtn.x
            }
        }

        renderThemeOptions()
    }

    private fun renderThemeOptions() {
        val activeTheme = ThemeStore.getTheme(this)
        themesContainer.removeAllViews()
        AppTheme.values().forEachIndexed { tIdx, theme ->
            val isSel = theme == activeTheme
            val row = TextView(this).apply {
                text = if (isSel) "✓  ${theme.title}" else "◈  ${theme.title}"
                textSize = 14f
                typeface = loadManrope(800)
                setTextColor(if (isSel) activeTheme.textPrimary else activeTheme.textSecondary)
                setPadding(28, 22, 28, 22)
                background = GradientDrawable().apply {
                    setColor(if (isSel) activeTheme.pillBgColor else activeTheme.cardColor)
                    cornerRadius = 36f
                    setStroke(if (isSel) 3 else 2, if (isSel) activeTheme.accentColor else activeTheme.borderColor)
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 10 }
                setOnClickListener {
                    bounceView(this)
                    ThemeStore.setTheme(this@MainActivity, theme)
                    applyTheme()
                    render()
                }
            }
            row.alpha = 0f
            row.translationY = 14f
            row.animate().alpha(1f).translationY(0f).setStartDelay((tIdx * 35).toLong()).setDuration(200).start()
            themesContainer.addView(row)
        }
    }

    private fun showQueuePicker() {
        val groups = DtekStore.getGroups(this)
        val labels = groups.map {
            if (it.startsWith("100")) "ЦЕК ${it.removePrefix("100")}" else "Черга $it"
        }
        val currentIdx = groups.indexOf(DtekStore.getQueue(this)).coerceAtLeast(0)

        CustomDialog.showListPicker(
            context = this,
            title = "◆ Оберіть чергу ДТЕК",
            items = labels,
            selectedIndex = currentIdx
        ) { which ->
            DtekStore.setQueue(this, groups[which])
            dtekUpdatedView.text = "Завантаження черги ${groups[which]}..."
            DtekFetcher.fetchAsync(this) {
                render()
                DtekWidgetProvider.updateAllWidgets(this)
            }
        }
    }

    private fun switchTab(target: Int, clickedBtn: View) {
        bounceView(clickedBtn)
        if (currentTab == target) return
        val prevTab = currentTab
        currentTab = target

        val tabs = listOf(tabSchedule, tabDtek, tabHomework, tabSettings)
        val navs = listOf(navSchedule, navDtek, navHomework, navSettings)
        val incoming = tabs[target]
        val outgoing = tabs[prevTab]
        val slideOffset = if (target > prevTab) 52f else -52f

        val theme = ThemeStore.getTheme(this)
        val navLabels = listOf(
            findViewById<TextView>(R.id.nav_schedule_label),
            findViewById<TextView>(R.id.nav_dtek_label),
            navHomework,
            findViewById<TextView>(R.id.nav_settings_label)
        )
        navs.forEachIndexed { idx, btn ->
            btn.background = null
            val isSel = idx == target
            navLabels[idx]?.setTextColor(if (isSel) (if (theme == AppTheme.LIQUID) Color.WHITE else theme.accentColor) else theme.textSecondary)
        }
        val fluidInterp = android.view.animation.PathInterpolator(0.22f, 1f, 0.36f, 1f)
        findViewById<View>(R.id.nav_indicator)?.let { ind ->
            val targetBtn = navs[target]
            val lp = ind.layoutParams
            lp.width = targetBtn.width
            ind.layoutParams = lp
            ind.animate().cancel()
            ind.animate()
                .translationX(targetBtn.x)
                .scaleX(1.22f)
                .scaleY(0.84f)
                .setDuration(220)
                .setInterpolator(fluidInterp)
                .withEndAction {
                    ind.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(260)
                        .setInterpolator(fluidInterp)
                        .start()
                }
                .start()
        }
        when (target) {
            0 -> findViewById<LottieAnimationView>(R.id.lottie_home)?.playAnimation()
            1 -> findViewById<ImageView>(R.id.ic_nav_light)?.let { bounceView(it) }
            3 -> findViewById<LottieAnimationView>(R.id.lottie_settings)?.playAnimation()
        }

        val dir = if (target > prevTab) 1f else -1f
        outgoing.animate().cancel()
        incoming.animate().cancel()

        outgoing.animate()
            .alpha(0f)
            .translationX(-80f * dir)
            .scaleX(0.97f)
            .scaleY(0.97f)
            .setDuration(260)
            .setInterpolator(fluidInterp)
            .withEndAction {
                outgoing.visibility = View.GONE
                outgoing.translationX = 0f
                outgoing.scaleX = 1f
                outgoing.scaleY = 1f
                outgoing.alpha = 1f
            }.start()

        incoming.alpha = 0f
        incoming.translationX = 90f * dir
        incoming.scaleX = 0.97f
        incoming.scaleY = 0.97f
        incoming.visibility = View.VISIBLE
        incoming.animate()
            .alpha(1f)
            .translationX(0f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(380)
            .setInterpolator(fluidInterp)
            .start()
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
        val theme = ThemeStore.getTheme(this)
        val state = ScheduleData.computeState(selectedDay)
        val day = ScheduleData.days[state.dayIndex]

        dateView.text = state.dateLabel
        statusView.text = "${state.statusLabel}: ${state.statusValue}"

        val nowTime = java.time.LocalTime.now()
        val nowMin = nowTime.hour * 60 + nowTime.minute
        val activeBell = ScheduleData.bells.getOrNull(state.activeLessonIndex)
        val isSirenNow = AlertStore.isAlertNow(this)
        if (isSirenNow && state.mode == LessonMode.CURRENT && activeBell != null) {
            val missed = AlertStore.getLessonAlertMinutes(this, activeBell.startMinutes, activeBell.endMinutes)
            timerView.text = "⚠ Сирена · пропущено $missed хв"
            timerView.setTextColor(Color.parseColor("#FF453A"))
            schedProgress.progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#FF453A"))
        } else {
            timerView.text = "${state.timerLabel}: ${state.timerValue}"
            timerView.setTextColor(theme.accentColor)
            schedProgress.progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#30D158"))
        }
        val schedPct = if (state.mode == LessonMode.CURRENT && activeBell != null) {
            val total = (activeBell.endMinutes - activeBell.startMinutes).coerceAtLeast(1)
            val passed = (nowMin - activeBell.startMinutes).coerceIn(0, total)
            (passed * 100) / total
        } else if (state.mode == LessonMode.DONE) {
            100
        } else {
            0
        }
        ObjectAnimator.ofInt(schedProgress, "progress", schedProgress.progress, schedPct)
            .setDuration(450).start()

        // Render DTEK tab & settings queue label
        val dtek = DtekStore.load(this)
        val queueLabel = if (dtek.queue.startsWith("100")) "ЦЕК ${dtek.queue.removePrefix("100")}" else "Черга ${dtek.queue}"
        btnSelectQueue.text = "$queueLabel ▾"
        btnSettingsQueue.text = "◆ Черга ДТЕК: ${dtek.queue} ▾"
        dtekTitleView.text = "$queueLabel · ${dtek.summary.substringBefore(" · ")}"
        dtekTitleView.setTextColor(if (dtek.isOutageNow) Color.parseColor("#FF453A") else theme.textPrimary)
        dtekUpdatedView.text = "Дніпропетровська обл. (ДТЕК)"
        dtekCdLabelView.text = dtek.countdownLabel
        dtekCdValueView.text = "◆ ${dtek.countdownValue}"
        findViewById<TextView>(R.id.app_dtek_footer_time).text =
            if (dtek.updatedAt.isNotEmpty()) "◷  Графік оновлено о ${dtek.updatedAt}" else "◷  Графік оновлено"

        dtekIntervalsContainer.removeAllViews()
        val segActiveBg = if (theme.isLight) theme.cardColor else theme.accentColor
        val segActiveTxt = if (theme.isLight) theme.textPrimary else contrastOn(theme.accentColor)
        stylePillButton(
            btnDtekToday,
            if (!dtekShowTomorrow) segActiveBg else Color.TRANSPARENT,
            if (!dtekShowTomorrow) segActiveTxt else theme.textSecondary,
            if (!dtekShowTomorrow && theme.isLight) theme.borderColor else 0,
            36f
        )
        stylePillButton(
            btnDtekTomorrow,
            if (dtekShowTomorrow) segActiveBg else Color.TRANSPARENT,
            if (dtekShowTomorrow) segActiveTxt else theme.textSecondary,
            if (dtekShowTomorrow && theme.isLight) theme.borderColor else 0,
            36f
        )

        findViewById<Button>(R.id.btn_open_dtek)?.let {
            stylePillButton(it, theme.accentColor, contrastOn(theme.accentColor), 0, 48f)
        }

        val activeTimeline = if (dtekShowTomorrow) dtek.tomorrowTimeline else dtek.timeline

        val curSeg = dtek.timeline.firstOrNull { nowMin in it.startMin until it.endMin }
        val dtekPct = if (curSeg != null) {
            val total = (curSeg.endMin - curSeg.startMin).coerceAtLeast(1)
            val passed = (nowMin - curSeg.startMin).coerceIn(0, total)
            (passed * 100) / total
        } else 0
        ObjectAnimator.ofInt(dtekProgress, "progress", dtekProgress.progress, dtekPct)
            .setDuration(450).start()

        if (activeTimeline.isNotEmpty()) {
            activeTimeline.forEachIndexed { idx, seg ->
                val isCurrent = !dtekShowTomorrow && (nowMin in seg.startMin until seg.endMin)
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(44, 24, 44, 24)
                    if (isCurrent) setBackgroundColor(theme.pillBgColor)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }

                val iconTv = TextView(this).apply {
                    text = if (seg.isOn) "" else "✕"
                    textSize = 13f
                    typeface = loadManrope(700)
                    setTextColor(theme.textSecondary)
                    layoutParams = LinearLayout.LayoutParams(56, LinearLayout.LayoutParams.WRAP_CONTENT)
                }

                val timeTv = TextView(this).apply {
                    text = "${seg.startText} - ${seg.endText}"
                    textSize = 15f
                    typeface = loadManrope(700)
                    gravity = Gravity.CENTER
                    setTextColor(if (seg.isOn) Color.parseColor("#FF9500") else theme.textSecondary)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                val durTv = TextView(this).apply {
                    text = seg.durationText
                    textSize = 14f
                    typeface = loadManrope(600)
                    gravity = Gravity.END
                    setTextColor(theme.textSecondary)
                    layoutParams = LinearLayout.LayoutParams(150, LinearLayout.LayoutParams.WRAP_CONTENT)
                }

                row.addView(iconTv)
                row.addView(timeTv)
                row.addView(durTv)
                row.alpha = 0f
                row.translationY = 12f
                row.animate().alpha(1f).translationY(0f).setStartDelay((idx * 35).toLong()).setDuration(180).start()
                dtekIntervalsContainer.addView(row)
            }
        } else {
            val emptyMsg = if (dtekShowTomorrow) {
                "Графік на завтра ще не опублікований"
            } else {
                dtek.details
            }
            val tv = TextView(this).apply {
                text = emptyMsg
                textSize = 14f
                typeface = loadManrope(600)
                setTextColor(Color.parseColor("#8E8E93"))
                setPadding(44, 16, 44, 16)
            }
            dtekIntervalsContainer.addView(tv)
        }

        // Render Schedule tab
        btnViewMode.text = if (showAllDays) "По днях" else "Всі дні"
        daysBar.visibility = if (showAllDays) View.GONE else View.VISIBLE

        dayButtons.forEachIndexed { i, btn ->
            val active = i == state.dayIndex
            val segBg = if (theme.isLight) theme.cardColor else theme.accentColor
            val segTxt = if (theme.isLight) theme.textPrimary else contrastOn(theme.accentColor)
            stylePillButton(
                btn,
                if (active) segBg else Color.TRANSPARENT,
                if (active) segTxt else theme.textSecondary,
                if (active && theme.isLight) theme.borderColor else 0,
                36f
            )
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
                    addLessonRow(bell, lesson.resolve(state.isEvenDay), isActive, animIdx++, theme)
                }
            }
        } else {
            day.lessons.forEachIndexed { i, lesson ->
                val bell = ScheduleData.bells.getOrNull(i) ?: return@forEachIndexed
                val isActive = i == state.activeLessonIndex
                addLessonRow(bell, lesson.resolve(state.isEvenDay), isActive, i, theme)
            }
        }
    }

    private fun addLessonRow(bell: BellSlot, title: String, isActive: Boolean, animIndex: Int, theme: AppTheme) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(34, 26, 34, 26)
            background = GradientDrawable().apply {
                val activeFill = if (theme.isLight) Color.parseColor("#FFF0F3") else Color.argb(38, 255, 255, 255)
                setColor(if (isActive) activeFill else theme.cardColor)
                cornerRadius = 40f
                setStroke(if (isActive) 3 else 2, if (isActive) theme.accentColor else theme.borderColor)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 14 }
        }

        val timeTv = TextView(this).apply {
            text = "${bell.start}\n${bell.end}"
            textSize = 12f
            typeface = loadManrope(700)
            setTextColor(if (isActive) theme.accentColor else theme.textSecondary)
            layoutParams = LinearLayout.LayoutParams(130, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        val subjTv = TextView(this).apply {
            text = title
            textSize = 16f
            typeface = loadManrope(800)
            setTextColor(theme.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        row.addView(timeTv)
        row.addView(subjTv)

        val todayIdx = java.time.LocalDate.now().dayOfWeek.value - 1
        if (selectedDay == todayIdx && todayIdx in 0..4 && !showAllDays) {
            val nowMin = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
            val alertMins = AlertStore.getLessonAlertMinutes(this, bell.startMinutes, bell.endMinutes)
            if (alertMins > 0) {
                val alertBadge = TextView(this).apply {
                    text = "⚠ $alertMins хв"
                    textSize = 11f
                    typeface = loadManrope(800)
                    setTextColor(Color.parseColor("#FF453A"))
                    setPadding(16, 6, 16, 6)
                    background = GradientDrawable().apply {
                        setColor(Color.argb(36, 255, 69, 58))
                        cornerRadius = 16f
                    }
                }
                row.addView(alertBadge)
            } else if (nowMin > bell.endMinutes) {
                val checkTv = TextView(this).apply {
                    text = "✓"
                    textSize = 18f
                    typeface = loadManrope(800)
                    setTextColor(Color.parseColor("#30D158"))
                    setPadding(12, 0, 4, 0)
                }
                row.addView(checkTv)
            }
        }
        row.alpha = 0f
        row.translationY = 24f
        row.scaleX = 0.96f
        row.scaleY = 0.96f
        row.animate()
            .alpha(1f)
            .translationY(0f)
            .scaleX(1f)
            .scaleY(1f)
            .setStartDelay((animIndex.coerceAtMost(12) * 32).toLong())
            .setDuration(240)
            .setInterpolator(OvershootInterpolator(0.7f))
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
        val cleanWeight = when {
            weight >= 800 -> 600
            weight >= 700 -> 500
            else -> 400
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Typeface.Builder(assets, "fonts/Inter.ttf")
                    .setFontVariationSettings("'wght' $cleanWeight")
                    .build()
            } else {
                Typeface.createFromAsset(assets, "fonts/Inter.ttf")
            }
        } catch (_: Exception) {
            Typeface.create("sans-serif", Typeface.NORMAL)
        }
    }
}
