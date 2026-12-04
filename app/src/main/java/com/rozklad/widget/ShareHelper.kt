package com.rozklad.widget

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import java.time.LocalDate

object ShareHelper {

    fun buildScheduleText(dayIndex: Int, showAllDays: Boolean): String {
        val today = LocalDate.now()
        val isEven = today.dayOfMonth % 2 == 0
        return if (showAllDays) {
            buildString {
                append("✦ Розклад уроків\n")
                ScheduleData.days.forEach { d ->
                    append("\n◆ ${d.fullName}:\n")
                    d.lessons.forEachIndexed { idx, l ->
                        val b = ScheduleData.bells.getOrNull(idx)
                        append("${idx + 1}. ${b?.start ?: ""} — ${l.resolve(isEven)}\n")
                    }
                }
            }.trim()
        } else {
            val d = ScheduleData.days[dayIndex.coerceIn(0, 4)]
            buildString {
                append("✦ Розклад · ${d.fullName}\n\n")
                d.lessons.forEachIndexed { idx, l ->
                    val b = ScheduleData.bells.getOrNull(idx)
                    append("${idx + 1}. ${b?.start ?: ""} — ${l.resolve(isEven)}\n")
                }
            }.trim()
        }
    }

    fun buildDtekText(context: Context, tomorrow: Boolean): String {
        val dtek = DtekStore.load(context)
        val label = if (tomorrow) "Завтра" else "Сьогодні"
        val tl = if (tomorrow) dtek.tomorrowTimeline else dtek.timeline
        return buildString {
            append("◆ ДТЕК · Черга ${dtek.queue} ($label)\n")
            if (!tomorrow) {
                append("${dtek.summary}\n")
            }
            append("\n")
            if (tl.isEmpty()) {
                append(if (tomorrow) "Графік на завтра ще не опублікований" else dtek.details)
            } else {
                tl.forEach { seg ->
                    val mark = if (seg.isOn) "✦ Світло є" else "✕ Вимкнення"
                    append("$mark: ${seg.startText} - ${seg.endText} (${seg.durationText})\n")
                }
            }
        }.trim()
    }

    fun buildHomeworkText(items: List<HomeworkItem>, filter: String): String {
        val filtered = if (filter == "Всі") items else items.filter { it.course == filter }
        return buildString {
            append("◈ Домашні завдання")
            if (filter != "Всі") append(" · $filter")
            append("\n\n")
            if (filtered.isEmpty()) {
                append("Немає завдань")
            } else {
                filtered.take(15).forEachIndexed { idx, item ->
                    append("${idx + 1}. [${item.course}] ${item.title}")
                    if (item.due.isNotBlank()) append(" (до ${item.due})")
                    append("\n")
                }
            }
        }.trim()
    }

    fun buildTomorrowDigest(context: Context, hwItems: List<HomeworkItem>): String {
        val tomorrowDate = LocalDate.now().plusDays(1)
        val tomIdx = (tomorrowDate.dayOfWeek.value - 1).coerceIn(0, 4)
        val isTomEven = tomorrowDate.dayOfMonth % 2 == 0
        val tomDay = ScheduleData.days[tomIdx]
        val dtek = DtekStore.load(context)

        return buildString {
            append("✦ Все на завтра (${tomDay.fullName}, ${tomorrowDate.dayOfMonth}.${String.format("%02d", tomorrowDate.monthValue)})\n\n")
            append("▸ Уроки:\n")
            tomDay.lessons.forEachIndexed { idx, l ->
                val b = ScheduleData.bells.getOrNull(idx)
                append("${idx + 1}. ${b?.start ?: ""} — ${l.resolve(isTomEven)}\n")
            }
            append("\n▸ Світло (Черга ${dtek.queue}):\n")
            if (dtek.tomorrowTimeline.isEmpty()) {
                append("Графік на завтра ще не опублікований\n")
            } else {
                dtek.tomorrowTimeline.filter { !it.isOn }.forEach { seg ->
                    append("✕ ${seg.startText} - ${seg.endText} (${seg.durationText})\n")
                }
            }
            if (hwItems.isNotEmpty()) {
                append("\n▸ Останні ДЗ:\n")
                hwItems.take(6).forEach { item ->
                    append("• [${item.course}] ${item.title}")
                    if (item.due.isNotBlank()) append(" (до ${item.due})")
                    append("\n")
                }
            }
        }.trim()
    }

    fun showShareDialog(context: Context, title: String, text: String) {
        CustomDialog.showMessage(
            context = context,
            title = title,
            message = text,
            positiveText = "↗ Надіслати",
            negativeText = "⎘ Копіювати",
            onNegative = {
                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText(title, text))
                Toast.makeText(context, "Скопійовано для Telegram!", Toast.LENGTH_SHORT).show()
            }
        ) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(sendIntent, title))
        }
    }
}
