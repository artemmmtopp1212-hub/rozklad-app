package com.rozklad.widget

import android.content.Context
import android.graphics.Color

enum class AppTheme(
    val id: String,
    val title: String,
    val bgColor: Int,
    val cardColor: Int,
    val accentColor: Int,
    val badgeBg: Int,
    val isLight: Boolean = false,
    val textPrimary: Int = Color.WHITE,
    val textSecondary: Int = Color.parseColor("#8E8E93"),
    val borderColor: Int = Color.argb(26, 255, 255, 255),
    val pillBgColor: Int = Color.argb(24, 255, 255, 255)
) {
    LIQUID(
        id = "liquid",
        title = "Liquid Glass",
        bgColor = Color.parseColor("#111A21"),
        cardColor = Color.argb(38, 255, 255, 255),
        accentColor = Color.argb(68, 255, 255, 255),
        badgeBg = Color.parseColor("#5AC8FA"),
        isLight = false,
        textPrimary = Color.WHITE,
        textSecondary = Color.parseColor("#A8B8C4"),
        borderColor = Color.argb(85, 255, 255, 255),
        pillBgColor = Color.argb(26, 255, 255, 255)
    ),
    VAULTA(
        id = "vaulta",
        title = "Vaulta Glass",
        bgColor = Color.parseColor("#060B18"),
        cardColor = Color.parseColor("#111A30"),
        accentColor = Color.parseColor("#3B82F6"),
        badgeBg = Color.parseColor("#3B82F6"),
        isLight = false,
        textPrimary = Color.WHITE,
        textSecondary = Color.parseColor("#94A3B8"),
        borderColor = Color.argb(38, 255, 255, 255),
        pillBgColor = Color.argb(28, 59, 130, 246)
    ),
    AIRBNB(
        id = "airbnb",
        title = "Airbnb Clean",
        bgColor = Color.parseColor("#F7F7F7"),
        cardColor = Color.parseColor("#FFFFFF"),
        accentColor = Color.parseColor("#FF385C"),
        badgeBg = Color.parseColor("#FF385C"),
        isLight = true,
        textPrimary = Color.parseColor("#222222"),
        textSecondary = Color.parseColor("#717171"),
        borderColor = Color.parseColor("#E4E4E7"),
        pillBgColor = Color.parseColor("#EBEBEB")
    ),
    BLACK(
        id = "black",
        title = "Чорне скло",
        bgColor = Color.parseColor("#000000"),
        cardColor = Color.parseColor("#141417"),
        accentColor = Color.parseColor("#FFFFFF"),
        badgeBg = Color.parseColor("#FF9500")
    ),
    GRAPHITE(
        id = "graphite",
        title = "Графіт",
        bgColor = Color.parseColor("#0B0C10"),
        cardColor = Color.parseColor("#1A1C23"),
        accentColor = Color.parseColor("#D1D5DB"),
        badgeBg = Color.parseColor("#6B7280")
    ),
    ICE(
        id = "ice",
        title = "Крижана ніч",
        bgColor = Color.parseColor("#050A14"),
        cardColor = Color.parseColor("#101B2E"),
        accentColor = Color.parseColor("#0A84FF"),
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
    ),
    RUBY(
        id = "ruby",
        title = "Рубін",
        bgColor = Color.parseColor("#120508"),
        cardColor = Color.parseColor("#260D14"),
        accentColor = Color.parseColor("#FF453A"),
        badgeBg = Color.parseColor("#FF3B30")
    ),
    AMBER(
        id = "amber",
        title = "Золотий пісок",
        bgColor = Color.parseColor("#110B03"),
        cardColor = Color.parseColor("#241908"),
        accentColor = Color.parseColor("#FFD60A"),
        badgeBg = Color.parseColor("#FF9F0A")
    ),
    SAKURA(
        id = "sakura",
        title = "Сакура",
        bgColor = Color.parseColor("#12060D"),
        cardColor = Color.parseColor("#25101D"),
        accentColor = Color.parseColor("#FF6482"),
        badgeBg = Color.parseColor("#FF375F")
    );

    companion object {
        fun fromId(id: String?): AppTheme = values().firstOrNull { it.id == id } ?: LIQUID
    }
}

object ThemeStore {
    private const val PREFS = "rozklad_theme_prefs"
    private const val KEY_THEME = "theme_id"
    private const val KEY_SNOW = "snow_enabled"
    private const val KEY_NOTIF = "notif_enabled"

    fun getTheme(context: Context): AppTheme {
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_THEME, "liquid")
        return AppTheme.fromId(id)
    }

    fun setTheme(context: Context, theme: AppTheme) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, theme.id)
            .apply()
    }

    fun isSnowEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SNOW, false)
    }

    fun setSnowEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SNOW, enabled)
            .apply()
    }

    fun isNotificationsEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_NOTIF, true)
    }

    fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_NOTIF, enabled)
            .apply()
    }
}
