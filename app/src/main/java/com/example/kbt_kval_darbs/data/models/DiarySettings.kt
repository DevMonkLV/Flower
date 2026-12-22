package com.example.kbt_kval_darbs.data.models

import android.content.SharedPreferences

enum class DiaryTheme { SYSTEM, LIGHT, DARK }

data class DiarySettings(
    val theme: DiaryTheme = DiaryTheme.SYSTEM,
    val remindersEnabled: Boolean = false,
    val reminderMinutes: Int = 20 * 60,
    val showBodyAreas: Boolean = true,
    val defaultAnxiety: Int = 50
) {
    fun writeTo(prefs: SharedPreferences) {
        prefs.edit()
            .putString("theme", theme.name)
            .putBoolean("reminders_enabled", remindersEnabled)
            .putInt("reminder_minutes", reminderMinutes)
            .putBoolean("show_body_areas", showBodyAreas)
            .putInt("default_anxiety", defaultAnxiety)
            .apply()
    }

    companion object {
        const val PREFERENCES = "cbt_prefs"

        fun readFrom(prefs: SharedPreferences): DiarySettings = DiarySettings(
            theme = DiaryTheme.entries.find { it.name == prefs.getString("theme", null) } ?: DiaryTheme.SYSTEM,
            remindersEnabled = prefs.getBoolean("reminders_enabled", false),
            reminderMinutes = prefs.getInt("reminder_minutes", 20 * 60).coerceIn(0, 1439),
            showBodyAreas = prefs.getBoolean("show_body_areas", true),
            defaultAnxiety = prefs.getInt("default_anxiety", 50).coerceIn(0, 100)
        )
    }
}
