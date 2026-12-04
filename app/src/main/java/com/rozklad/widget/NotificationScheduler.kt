package com.rozklad.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object NotificationScheduler {

    fun rescheduleAll(context: Context) {
        if (!ThemeStore.isNotificationsEnabled(context)) {
            cancelAll(context)
            return
        }

        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val today = LocalDate.now()
        val now = LocalDateTime.now()
        val dayIdx = today.dayOfWeek.value - 1
        val isEven = today.dayOfMonth % 2 == 0

        // 1. Schedule lessons 5 min before start
        if (dayIdx in 0..4) {
            val day = ScheduleData.days[dayIdx]
            day.lessons.forEachIndexed { idx, lesson ->
                val bell = ScheduleData.bells.getOrNull(idx) ?: return@forEachIndexed
                val parts = bell.start.split(":").map { it.toInt() }
                val startDt = LocalDateTime.of(today, LocalTime.of(parts[0], parts[1]))
                val triggerDt = startDt.minusMinutes(5)
                if (triggerDt.isAfter(now)) {
                    val title = "✦ Через 5 хв: ${lesson.resolve(isEven)}"
                    val body = "Початок о ${bell.start}"
                    scheduleAt(context, am, 100 + idx, triggerDt, title, body)
                }
            }
        }

        // 2. Schedule DTEK light transitions 10 min before change
        val dtek = DtekStore.load(context)
        dtek.timeline.forEachIndexed { idx, seg ->
            if (seg.startMin > 0 && seg.startMin < 1440) {
                val h = seg.startMin / 60
                val m = seg.startMin % 60
                val changeDt = LocalDateTime.of(today, LocalTime.of(h, m))
                val triggerDt = changeDt.minusMinutes(10)
                if (triggerDt.isAfter(now)) {
                    val title = if (seg.isOn) "◆ Світло увімкнуть через 10 хв" else "◆ Світло вимкнуть через 10 хв"
                    val body = "Черга ${dtek.queue} · о ${seg.startText}"
                    scheduleAt(context, am, 200 + idx, triggerDt, title, body)
                }
            }
        }
    }

    private fun scheduleAt(
        context: Context,
        am: AlarmManager,
        id: Int,
        dt: LocalDateTime,
        title: String,
        body: String
    ) {
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra("notif_id", id)
            putExtra("title", title)
            putExtra("body", body)
        }
        val pi = PendingIntent.getBroadcast(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val millis = dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (id in 100..110) cancelId(context, am, id)
        for (id in 200..220) cancelId(context, am, id)
    }

    private fun cancelId(context: Context, am: AlarmManager, id: Int) {
        val intent = Intent(context, NotificationReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context, id, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) am.cancel(pi)
    }
}
