package ru.university.taskcalendar.prefs

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import ru.university.taskcalendar.data.SortOrder


class AppPreferences(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)


    var themeMode: ThemeMode
        get() = ThemeMode.fromKey(prefs.getString(KEY_THEME, null))
        set(value) {
            prefs.edit().putString(KEY_THEME, value.key).apply()
        }


    var sortOrder: SortOrder
        get() = SortOrder.fromKey(prefs.getString(KEY_SORT, null))
        set(value) {
            prefs.edit().putString(KEY_SORT, value.key).apply()
        }

    private companion object {
        const val PREFS_NAME = "app_prefs"
        const val KEY_THEME = "theme_mode"
        const val KEY_SORT = "sort_order"
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");


    fun toNightMode(): Int = when (this) {
        SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
        DARK -> AppCompatDelegate.MODE_NIGHT_YES
    }

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}