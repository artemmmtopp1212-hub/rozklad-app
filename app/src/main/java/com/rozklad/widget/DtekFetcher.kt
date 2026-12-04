package com.rozklad.widget

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import kotlin.concurrent.thread

object DtekFetcher {
    private const val JSON_URL = "https://raw.githubusercontent.com/mrkaktuz/outages-data/data/dtek-dnem.json"
    private val hmFmt = DateTimeFormatter.ofPattern("HH:mm")

    fun fetchAsync(context: Context, onDone: ((DtekStatus?) -> Unit)? = null) {
        val mainHandler = Handler(Looper.getMainLooper())
        thread {
            val result = fetchSync(context)
            mainHandler.post {
                onDone?.invoke(result)
            }
        }
    }

    fun fetchSync(context: Context): DtekStatus? {
        return try {
            val conn = (URL(JSON_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "RozkladApp")
                connectTimeout = 8000
                readTimeout = 8000
            }
            if (conn.responseCode != 200) return null

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(body)

            val groupsArr = root.optJSONArray("groups")
            if (groupsArr != null && groupsArr.length() > 0) {
                val parsedGroups = mutableListOf<String>()
                for (g in 0 until groupsArr.length()) {
                    val v = groupsArr.optString(g)
                    if (v.isNotBlank()) parsedGroups.add(v)
                }
                DtekStore.saveGroups(context, parsedGroups)
            }

            val schedules = root.optJSONObject("schedules") ?: return null
            val selectedQueue = DtekStore.getQueue(context)
            val queueObj = schedules.optJSONObject(selectedQueue) ?: return null
            val intervalsArr = queueObj.optJSONArray("intervals") ?: return null

            val todayStr = LocalDate.now().toString()
            val nowTime = LocalTime.now()

            data class Slot(val startMin: Int, val endMin: Int, val start: LocalTime, val end: LocalTime)

            val todaySlots = mutableListOf<Slot>()
            for (i in 0 until intervalsArr.length()) {
                val obj = intervalsArr.getJSONObject(i)
                val origin = obj.optString("origin")
                val startRaw = obj.optString("start")
                val endRaw = obj.optString("end")
                val kind = obj.optString("kind")
                if (origin == "fact" && startRaw.startsWith(todayStr) && (kind == "off" || kind == "possible")) {
                    val s = OffsetDateTime.parse(startRaw).toLocalTime()
                    val e = OffsetDateTime.parse(endRaw).toLocalTime()
                    val sm = s.hour * 60 + s.minute
                    val em = if (e.hour == 0 && e.minute == 0 && sm > 0) 1440 else e.hour * 60 + e.minute
                    if (em > sm) todaySlots.add(Slot(sm, em, s, e))
                }
            }

            todaySlots.sortBy { it.startMin }

            // Build full 24h alternating ON/OFF timeline
            val timeline = mutableListOf<TimelineSegment>()
            var cursor = 0
            for (slot in todaySlots) {
                if (slot.startMin > cursor) {
                    timeline.add(
                        TimelineSegment(
                            startText = minToStr(cursor),
                            endText = minToStr(slot.startMin),
                            durationText = formatMins((slot.startMin - cursor).toLong()),
                            isOn = true,
                            startMin = cursor,
                            endMin = slot.startMin
                        )
                    )
                }
                timeline.add(
                    TimelineSegment(
                        startText = minToStr(slot.startMin),
                        endText = minToStr(slot.endMin),
                        durationText = formatMins((slot.endMin - slot.startMin).toLong()),
                        isOn = false,
                        startMin = slot.startMin,
                        endMin = slot.endMin
                    )
                )
                cursor = maxOf(cursor, slot.endMin)
            }
            if (cursor < 1440) {
                timeline.add(
                    TimelineSegment(
                        startText = minToStr(cursor),
                        endText = "00:00",
                        durationText = formatMins((1440 - cursor).toLong()),
                        isOn = true,
                        startMin = cursor,
                        endMin = 1440
                    )
                )
            }

            val currentOff = todaySlots.firstOrNull { !nowTime.isBefore(it.start) && (it.endMin == 1440 || nowTime.isBefore(it.end)) }
            val nextOff = todaySlots.firstOrNull { it.start.isAfter(nowTime) }

            val isOutageNow = currentOff != null
            val summary: String
            val cdLabel: String
            val cdValue: String

            if (currentOff != null) {
                val nowMin = nowTime.hour * 60 + nowTime.minute
                val mins = (currentOff.endMin - nowMin).toLong().coerceAtLeast(1)
                summary = "Немає світла · до ${minToStr(currentOff.endMin)}"
                cdLabel = "До увімкнення світла:"
                cdValue = formatMins(mins)
            } else if (nextOff != null) {
                val mins = Duration.between(nowTime, nextOff.start).toMinutes().coerceAtLeast(1)
                summary = "Світло є · до ${nextOff.start.format(hmFmt)}"
                cdLabel = "До відключення світла:"
                cdValue = formatMins(mins)
            } else {
                summary = "Світло є · до кінця дня"
                cdLabel = "До кінця дня:"
                cdValue = "Без відключень"
            }

            val details = if (todaySlots.isNotEmpty()) {
                todaySlots.joinToString("\n") { "${minToStr(it.startMin)} – ${minToStr(it.endMin)}" }
            } else {
                "Сьогодні без відключень"
            }

            val updatedAt = LocalTime.now().format(hmFmt)
            DtekStore.save(context, summary, cdLabel, cdValue, details, timeline, isOutageNow, updatedAt)
            DtekStore.load(context)
        } catch (_: Exception) {
            null
        }
    }

    private fun minToStr(min: Int): String {
        val m = if (min >= 1440) 0 else min
        return String.format("%02d:%02d", m / 60, m % 60)
    }

    private fun formatMins(mins: Long): String {
        return if (mins >= 60) {
            val h = mins / 60
            val m = mins % 60
            if (m > 0) "${h}г ${m}хв" else "${h}г"
        } else {
            "${mins}хв"
        }
    }
}
