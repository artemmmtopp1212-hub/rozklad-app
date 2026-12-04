package com.rozklad.widget

import android.content.Context
import android.graphics.Color

enum class AppTheme(
    val id: String,
    val title: String,
    val bgColor: Int,
    val cardColor: Int,
    val accentColor: Int,
    val badgeBg: Int
) {
    BLACK(
        id = "black",
        title = "Чорне скло",
        bgColor = Color.parseColor("#000000"),
        cardColor = Color.parseColor("#141417"),
        accentColor = Color.parseColor("#FFFFFF"),
        badgeBg = Color.parseColor("#FF9500")
    ),
    ICE(
        id = "ice",
        title = "Крижана ніч",
        bgColor = Color.parseColor("#050A14"),
        cardColor = Color.parseColor("#101B2E"),
        accentColor = Color.parseColor("#64D2FF"),
        badgeBg = Color.parseColor("#0A84FF")
    ),
    EMERALD(
        id = "emerald",
        title = "Смарагд",
        bgColor = Color.parseColor("#040E0A"),
        cardColor = Color.parseColor("#0E221A"),
        accentColor = Color.parseColor("#30D158"),
        badgeBg = Color.parseColor("#30D158")
    ),
    VIOLET(
        id = "violet",
        title = "Пурпур",
        bgColor = Color.parseColor("#0A0612"),
        cardColor = Color.parseColor("#1B122C"),
        accentColor = Color.parseColor("#BF5AF2"),
        badgeBg = Color.parseColor("#AF52DE")
    );

    companion object {
        fun fromId(id: String?): AppTheme = values().firstOrNull { it.id == id } ?: BLACK
    }
}

object ThemeStore {
    private const val PREFS = "rozklad_theme_prefs"
    private const val KEY_THEME = "theme_id"
    private const val KEY_SNOW = "snow_enabled"

    fun getTheme(context: Context): AppTheme {
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_THEME, "black")
        return AppTheme.fromId(id)
    }

    fun setTheme(context: Context, theme: AppTheme) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, theme.id)
            .apply()
    }

    fun isSnowEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SNOW, true)
    }

    fun setSnowEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SNOW, enabled)
            .apply()
    }
}
