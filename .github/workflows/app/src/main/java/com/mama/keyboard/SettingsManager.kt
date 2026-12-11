package com.mama.keyboard

import android.content.Context
import android.graphics.Color

data class KeyboardTheme(
    val id: String,
    val name: String,
    val bgColor: Int,
    val previewBgColor: Int,
    val keyBgColor: Int,
    val keyTextColor: Int,
    val borderColor: Int,
    val highlightBgColor: Int,
    val highlightTextColor: Int
)

object SettingsManager {
    private const val PREFS_NAME = "mama_keyboard_prefs"
    private const val KEY_THEME = "theme_id"
    private const val KEY_VIBRATION = "vibration_enabled"
    private const val KEY_FONT_SCALE = "font_scale"

    val themes = listOf(
        KeyboardTheme(
            id = "black_yellow",
            name = "Чёрный / Жёлтый",
            bgColor = Color.BLACK,
            previewBgColor = Color.parseColor("#111111"),
            keyBgColor = Color.parseColor("#1A1A1A"),
            keyTextColor = Color.YELLOW,
            borderColor = Color.YELLOW,
            highlightBgColor = Color.YELLOW,
            highlightTextColor = Color.BLACK
        ),
        KeyboardTheme(
            id = "black_white",
            name = "Чёрный / Белый",
            bgColor = Color.BLACK,
            previewBgColor = Color.parseColor("#111111"),
            keyBgColor = Color.parseColor("#1A1A1A"),
            keyTextColor = Color.WHITE,
            borderColor = Color.WHITE,
            highlightBgColor = Color.WHITE,
            highlightTextColor = Color.BLACK
        ),
        KeyboardTheme(
            id = "blue_yellow",
            name = "Синий / Жёлтый",
            bgColor = Color.parseColor("#001433"),
            previewBgColor = Color.parseColor("#001E4D"),
            keyBgColor = Color.parseColor("#002B66"),
            keyTextColor = Color.YELLOW,
            borderColor = Color.YELLOW,
            highlightBgColor = Color.YELLOW,
            highlightTextColor = Color.parseColor("#001433")
        )
    )

    fun getTheme(context: Context): KeyboardTheme {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val id = prefs.getString(KEY_THEME, "black_yellow") ?: "black_yellow"
        return themes.find { it.id == id } ?: themes[0]
    }

    fun setTheme(context: Context, themeId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, themeId)
            .apply()
    }

    fun isVibrationEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_VIBRATION, true)
    }

    fun setVibrationEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_VIBRATION, enabled)
            .apply()
    }

    fun getFontScale(context: Context): Float {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getFloat(KEY_FONT_SCALE, 1.0f)
    }

    fun setFontScale(context: Context, scale: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_FONT_SCALE, scale)
            .apply()
    }
}
