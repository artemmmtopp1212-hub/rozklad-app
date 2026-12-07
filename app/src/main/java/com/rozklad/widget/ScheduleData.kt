package com.rozklad.widget

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

data class LessonItem(
    val subject: String? = null,
    val even: String? = null,
    val odd: String? = null
) {
    fun resolve(isEvenDay: Boolean): String {
        return if (even != null && odd != null) {
            if (isEvenDay) even else odd
        } else {
            subject.orEmpty()
        }
    }
}

data class DaySchedule(
    val shortName: String,
    val fullName: String,
    val lessons: List<LessonItem>
)

data class BellSlot(
    val start: String,
    val end: String
) {
    val startMinutes: Int get() = toMinutes(start)
    val endMinutes: Int get() = toMinutes(end)

    private fun toMinutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }
}

enum class LessonMode { CURRENT, NEXT, DONE }

data class ScheduleState(
    val dayIndex: Int,
    val todayIndex: Int,
    val isEvenDay: Boolean,
    val dateLabel: String,
    val activeLessonIndex: Int,
    val mode: LessonMode,
    val statusLabel: String,
    val statusValue: String,
    val statusSub: String,
    val timerLabel: String,
    val timerValue: String,
    val timerSub: String
)

object ScheduleData {
    val bells = listOf(
        BellSlot("08:30", "09:10"),
        BellSlot("09:20", "10:00"),
        BellSlot("10:10", "10:50"),
        BellSlot("11:00", "11:40"),
        BellSlot("11:50", "12:30"),
        BellSlot("12:40", "13:20"),
        BellSlot("13:30", "14:10"),
        BellSlot("14:15", "14:55")
    )

    val days = listOf(
        DaySchedule(
            shortName = "Пн",
            fullName = "Понеділок",
            lessons = listOf(
                LessonItem("Алгебра"),
                LessonItem("Мистецтво"),
                LessonItem(even = "Мистецтво", odd = "Історія України"),
                LessonItem("Історія України"),
                LessonItem("Фізкультура"),
                LessonItem("Біологія"),
                LessonItem("Укр. мова")
            )
        ),
        DaySchedule(
            shortName = "Вт",
            fullName = "Вівторок",
            lessons = listOf(
                LessonItem("Хімія"),
                LessonItem("Геометрія"),
                LessonItem("Зарубіжна літ."),
                LessonItem("Всесвітня історія"),
                LessonItem("Англ. мова"),
                LessonItem("Фізика"),
                LessonItem("Укр. мова")
            )
        ),
        DaySchedule(
            shortName = "Ср",
            fullName = "Середа",
            lessons = listOf(
                LessonItem("Укр. літ"),
                LessonItem("Фізкультура"),
                LessonItem("Англ. мова"),
                LessonItem("Англ. мова"),
                LessonItem("Фізика"),
                LessonItem("Географія"),
                LessonItem(even = "ЗБД", odd = "Фін. грамотність")
            )
        ),
        DaySchedule(
            shortName = "Чт",
            fullName = "Четвер",
            lessons = listOf(
                LessonItem("Хімія"),
                LessonItem(even = "Правознавство", odd = "Гром. освіта"),
                LessonItem("Алгебра"),
                LessonItem("Геометрія"),
                LessonItem("Фізкультура"),
                LessonItem("Англ. мова"),
                LessonItem("Технології"),
                LessonItem("Технології")
            )
        ),
        DaySchedule(
            shortName = "Пт",
            fullName = "П'ятниця",
            lessons = listOf(
                LessonItem("Алгебра"),
                LessonItem("Інформатика"),
                LessonItem(even = "Інформатика", odd = "Зарубіжна літ."),
                LessonItem("Біологія"),
                LessonItem("Фізика"),
                LessonItem("Укр. мова"),
                LessonItem("Укр. літ")
            )
        )
    )

    fun defaultTodayIndex(): Int {
        val dow = LocalDate.now().dayOfWeek.value // 1=Mon .. 7=Sun
        return (dow - 1).coerceIn(0, 4)
    }

    fun computeState(selectedDay: Int): ScheduleState {
        val today = LocalDate.now()
        val now = LocalTime.now()
        val nowMin = now.hour * 60 + now.minute
        val todayIndex = today.dayOfWeek.value - 1
        val safeDay = selectedDay.coerceIn(0, 4)
        val isEven = today.dayOfMonth % 2 == 0
        val day = days[safeDay]

        val ukLocale = Locale("uk", "UA")
        val monthName = today.month.getDisplayName(TextStyle.FULL, ukLocale)
        if (todayIndex >= 5) {
            val weekendName = if (todayIndex == 5) "Субота" else "Неділя"
            return ScheduleState(
                dayIndex = safeDay,
                todayIndex = todayIndex,
                isEvenDay = isEven,
                dateLabel = "$weekendName, ${today.dayOfMonth} $monthName",
                activeLessonIndex = -1,
                mode = LessonMode.DONE,
                statusLabel = "Вихідний",
                statusValue = "Сьогодні вихідний",
                statusSub = "Уроків немає",
                timerLabel = "Відпочинок",
                timerValue = "Вихідний",
                timerSub = "Гарного дня ✦"
            )
        }
        val dateLabel = if (safeDay == todayIndex) {
            "${day.fullName}, ${today.dayOfMonth} $monthName"
        } else {
            "${day.fullName} · ${day.lessons.size} ур."
        }

        var activeIdx = day.lessons.indices.indexOfFirst { i ->
            val bell = bells.getOrNull(i) ?: return@indexOfFirst false
            nowMin in bell.startMinutes..bell.endMinutes
        }

        val mode: LessonMode
        if (activeIdx != -1) {
            mode = LessonMode.CURRENT
        } else {
            activeIdx = day.lessons.indices.indexOfFirst { i ->
                val bell = bells.getOrNull(i) ?: return@indexOfFirst false
                bell.startMinutes > nowMin
            }
            if (activeIdx != -1) {
                mode = LessonMode.NEXT
            } else {
                mode = LessonMode.DONE
                activeIdx = (day.lessons.size - 1).coerceAtLeast(0)
            }
        }

        val activeLessonName = day.lessons.getOrNull(activeIdx)?.resolve(isEven).orEmpty()
        val bell = bells.getOrNull(activeIdx) ?: bells.first()

        return when (mode) {
            LessonMode.CURRENT -> {
                val left = (bell.endMinutes - nowMin).coerceAtLeast(0)
                ScheduleState(
                    dayIndex = safeDay,
                    todayIndex = todayIndex,
                    isEvenDay = isEven,
                    dateLabel = dateLabel,
                    activeLessonIndex = activeIdx,
                    mode = mode,
                    statusLabel = "Зараз іде",
                    statusValue = activeLessonName,
                    statusSub = "${bell.start} – ${bell.end}",
                    timerLabel = "До кінця уроку",
                    timerValue = "$left хв",
                    timerSub = "Кінець о ${bell.end}"
                )
            }
            LessonMode.NEXT -> {
                val diff = (bell.startMinutes - nowMin).coerceAtLeast(0)
                val formatted = if (diff >= 60) "${diff / 60} г ${diff % 60} хв" else "$diff хв"
                ScheduleState(
                    dayIndex = safeDay,
                    todayIndex = todayIndex,
                    isEvenDay = isEven,
                    dateLabel = dateLabel,
                    activeLessonIndex = activeIdx,
                    mode = mode,
                    statusLabel = "Наступний урок",
                    statusValue = activeLessonName,
                    statusSub = "${bell.start} – ${bell.end}",
                    timerLabel = "До початку",
                    timerValue = formatted,
                    timerSub = "Початок о ${bell.start}"
                )
            }
            LessonMode.DONE -> {
                ScheduleState(
                    dayIndex = safeDay,
                    todayIndex = todayIndex,
                    isEvenDay = isEven,
                    dateLabel = dateLabel,
                    activeLessonIndex = activeIdx,
                    mode = mode,
                    statusLabel = "Уроки завершено",
                    statusValue = activeLessonName,
                    statusSub = "Останній до ${bell.end}",
                    timerLabel = "На сьогодні все",
                    timerValue = "Вільний",
                    timerSub = "Відпочивай ✦"
                )
            }
        }
    }
}
