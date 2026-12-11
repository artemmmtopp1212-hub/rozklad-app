package com.rozklad.widget

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import kotlin.concurrent.thread

data class AlertInterval(val startMin: Int, val endMin: Int) {
    fun overlapMinutes(lessonStart: Int, lessonEnd: Int): Int {
        val s = maxOf(startMin, lessonStart)
        val e = minOf(endMin, lessonEnd)
        return (e - s).coerceAtLeast(0)
    }
}

object AlertStore {
    private const val PREFS = "rozklad_alerts_prefs"
    private const val KEY_DATE = "alert_date"
    private const val KEY_ACTIVE_START = "alert_active_start"
    private const val KEY_INTERVALS = "alert_intervals"
    private const val KEY_IS_ALERT_NOW = "alert_is_now"

    fun isAlertNow(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        if (prefs.getString(KEY_DATE, "") != today) return false
        return prefs.getBoolean(KEY_IS_ALERT_NOW, false)
    }

    fun fetchAsync(context: Context, onDone: () -> Unit) {
        thread {
            try {
                val url = URL("https://ubilling.net.ua/aerialalerts/")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    requestMethod = "GET"
                }
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().readText()
                    val json = JSONObject(body)
                    val states = json.optJSONObject("states")
                    val region = states?.optJSONObject("Криворізький район")
                        ?: states?.optJSONObject("м. Кривий Ріг")
                    val isAlert = region?.optBoolean("alertnow", false) ?: false
                    recordState(context, isAlert)
                }
                conn.disconnect()
            } catch (_: Exception) {
            }
            Handler(Looper.getMainLooper()).post { onDone() }
        }
    }

    @Synchronized
    fun recordState(context: Context, isAlertNow: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString(KEY_DATE, "")
        if (savedDate != today) {
            prefs.edit()
                .putString(KEY_DATE, today)
                .putInt(KEY_ACTIVE_START, -1)
                .putString(KEY_INTERVALS, "")
                .apply()
        }

        val now = LocalTime.now()
        val nowMin = now.hour * 60 + now.minute
        val activeStart = prefs.getInt(KEY_ACTIVE_START, -1)
        prefs.edit().putBoolean(KEY_IS_ALERT_NOW, isAlertNow).apply()

        if (isAlertNow && activeStart == -1) {
            prefs.edit().putInt(KEY_ACTIVE_START, nowMin).apply()
        } else if (!isAlertNow && activeStart != -1) {
            val existing = prefs.getString(KEY_INTERVALS, "").orEmpty()
            val entry = "$activeStart-$nowMin"
            val updated = if (existing.isBlank()) entry else "$existing,$entry"
            prefs.edit()
                .putInt(KEY_ACTIVE_START, -1)
                .putString(KEY_INTERVALS, updated)
                .apply()
        }
    }

    fun getTodayIntervals(context: Context): List<AlertInterval> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        if (prefs.getString(KEY_DATE, "") != today) return emptyList()

        val list = mutableListOf<AlertInterval>()
        val raw = prefs.getString(KEY_INTERVALS, "").orEmpty()
        for (part in raw.split(",")) {
            val p = part.trim().split("-")
            if (p.size == 2) {
                val s = p[0].toIntOrNull()
                val e = p[1].toIntOrNull()
                if (s != null && e != null && e >= s) {
                    list.add(AlertInterval(s, e))
                }
            }
        }
        val activeStart = prefs.getInt(KEY_ACTIVE_START, -1)
        if (activeStart != -1) {
            val now = LocalTime.now()
            val nowMin = now.hour * 60 + now.minute
            if (nowMin >= activeStart) {
                list.add(AlertInterval(activeStart, nowMin))
            }
        }
        return list
    }

    fun getLessonAlertMinutes(context: Context, lessonStart: Int, lessonEnd: Int): Int {
        return getTodayIntervals(context).sumOf { it.overlapMinutes(lessonStart, lessonEnd) }
    }
}
