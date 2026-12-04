package com.rozklad.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class TimelineSegment(
    val startText: String,
    val endText: String,
    val durationText: String,
    val isOn: Boolean,
    val startMin: Int,
    val endMin: Int
)

data class DtekStatus(
    val queue: String,
    val summary: String,
    val countdownLabel: String,
    val countdownValue: String,
    val details: String,
    val timeline: List<TimelineSegment>,
    val tomorrowTimeline: List<TimelineSegment>,
    val isOutageNow: Boolean,
    val updatedAt: String
)

object DtekStore {
    private const val PREFS = "dtek_prefs"
    private const val KEY_QUEUE = "selected_queue"
    private const val KEY_GROUPS = "available_groups"
    private const val KEY_SUMMARY = "summary"
    private const val KEY_CD_LABEL = "cd_label"
    private const val KEY_CD_VALUE = "cd_value"
    private const val KEY_DETAILS = "details"
    private const val KEY_TIMELINE = "timeline_json"
    private const val KEY_TOMORROW_TIMELINE = "tomorrow_timeline_json"
    private const val KEY_OUTAGE = "is_outage"
    private const val KEY_UPDATED = "updated_at"

    const val CITY = "м. Кривий Ріг"
    const val STREET = "просп. Героїв-підпільників"
    const val HOUSE = "6"
    const val DEFAULT_QUEUE = "8.1"
    const val DTEK_URL = "https://www.dtek-dnem.com.ua/ua/shutdowns"

    val defaultGroups = listOf(
        "1.1", "1.2", "2.1", "2.2", "3.1", "3.2", "4.1", "4.2",
        "5.1", "5.2", "6.1", "6.2", "7.1", "8.1", "9.1", "10.1",
        "11.1", "12.1", "13.1", "14.1", "15.1", "16.1", "17.1", "18.1"
    )

    fun getQueue(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_QUEUE, DEFAULT_QUEUE) ?: DEFAULT_QUEUE
    }

    fun setQueue(context: Context, queue: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUEUE, queue)
            .apply()
    }

    fun saveGroups(context: Context, groups: List<String>) {
        if (groups.isEmpty()) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GROUPS, groups.joinToString(","))
            .apply()
    }

    fun getGroups(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_GROUPS, null)
        return if (!raw.isNullOrBlank()) {
            raw.split(",").filter { it.isNotBlank() }
        } else {
            defaultGroups
        }
    }

    fun save(
        context: Context,
        summary: String,
        countdownLabel: String,
        countdownValue: String,
        details: String,
        timeline: List<TimelineSegment>,
        tomorrowTimeline: List<TimelineSegment>,
        isOutageNow: Boolean,
        updatedAt: String
    ) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SUMMARY, summary)
            .putString(KEY_CD_LABEL, countdownLabel)
            .putString(KEY_CD_VALUE, countdownValue)
            .putString(KEY_DETAILS, details)
            .putString(KEY_TIMELINE, encodeTimeline(timeline))
            .putString(KEY_TOMORROW_TIMELINE, encodeTimeline(tomorrowTimeline))
            .putBoolean(KEY_OUTAGE, isOutageNow)
            .putString(KEY_UPDATED, updatedAt)
            .apply()
    }

    private fun encodeTimeline(list: List<TimelineSegment>): String {
        val arr = JSONArray()
        list.forEach { seg ->
            arr.put(JSONObject().apply {
                put("s", seg.startText)
                put("e", seg.endText)
                put("d", seg.durationText)
                put("on", seg.isOn)
                put("sm", seg.startMin)
                put("em", seg.endMin)
            })
        }
        return arr.toString()
    }

    private fun decodeTimeline(raw: String?): List<TimelineSegment> {
        val list = mutableListOf<TimelineSegment>()
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        TimelineSegment(
                            startText = o.optString("s"),
                            endText = o.optString("e"),
                            durationText = o.optString("d"),
                            isOn = o.optBoolean("on"),
                            startMin = o.optInt("sm"),
                            endMin = o.optInt("em")
                        )
                    )
                }
            } catch (_: Exception) {}
        }
        return list
    }

    fun save(context: Context, summary: String, details: String, isOutageNow: Boolean, updatedAt: String) {
        save(
            context = context,
            summary = summary,
            countdownLabel = if (isOutageNow) "До увімкнення світла:" else "До відключення світла:",
            countdownValue = summary.substringAfter("· ", "—"),
            details = details,
            timeline = emptyList(),
            tomorrowTimeline = emptyList(),
            isOutageNow = isOutageNow,
            updatedAt = updatedAt
        )
    }

    fun load(context: Context): DtekStatus {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val q = getQueue(context)
        return DtekStatus(
            queue = q,
            summary = p.getString(KEY_SUMMARY, "Черга $q · Оновіть") ?: "Черга $q",
            countdownLabel = p.getString(KEY_CD_LABEL, "До відключення світла:") ?: "До відключення світла:",
            countdownValue = p.getString(KEY_CD_VALUE, "—") ?: "—",
            details = p.getString(KEY_DETAILS, "Натисніть Оновити") ?: "Натисніть Оновити",
            timeline = decodeTimeline(p.getString(KEY_TIMELINE, null)),
            tomorrowTimeline = decodeTimeline(p.getString(KEY_TOMORROW_TIMELINE, null)),
            isOutageNow = p.getBoolean(KEY_OUTAGE, false),
            updatedAt = p.getString(KEY_UPDATED, "") ?: ""
        )
    }
}
