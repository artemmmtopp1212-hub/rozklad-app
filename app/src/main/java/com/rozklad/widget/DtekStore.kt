package com.rozklad.widget

import android.content.Context

data class DtekStatus(
    val queue: String,
    val summary: String,
    val details: String,
    val isOutageNow: Boolean,
    val updatedAt: String
)

object DtekStore {
    private const val PREFS = "dtek_prefs"
    private const val KEY_SUMMARY = "summary"
    private const val KEY_DETAILS = "details"
    private const val KEY_OUTAGE = "is_outage"
    private const val KEY_UPDATED = "updated_at"

    const val CITY = "м. Кривий Ріг"
    const val STREET = "просп. Героїв-підпільників"
    const val HOUSE = "6"
    const val QUEUE = "8.1"
    const val DTEK_URL = "https://www.dtek-dnem.com.ua/ua/shutdowns"

    fun save(context: Context, summary: String, details: String, isOutageNow: Boolean, updatedAt: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SUMMARY, summary)
            .putString(KEY_DETAILS, details)
            .putBoolean(KEY_OUTAGE, isOutageNow)
            .putString(KEY_UPDATED, updatedAt)
            .apply()
    }

    fun load(context: Context): DtekStatus {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return DtekStatus(
            queue = QUEUE,
            summary = p.getString(KEY_SUMMARY, "Черга 8.1 · Натисни для оновлення") ?: "Черга 8.1",
            details = p.getString(KEY_DETAILS, "$CITY, $STREET, $HOUSE") ?: "$CITY, $STREET, $HOUSE",
            isOutageNow = p.getBoolean(KEY_OUTAGE, false),
            updatedAt = p.getString(KEY_UPDATED, "") ?: ""
        )
    }
}
