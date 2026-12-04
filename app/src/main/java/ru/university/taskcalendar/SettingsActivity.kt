package ru.university.taskcalendar

import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.radiobutton.MaterialRadioButton
import ru.university.taskcalendar.data.SortOrder
import ru.university.taskcalendar.prefs.AppPreferences
import ru.university.taskcalendar.prefs.ThemeMode


class SettingsActivity : AppCompatActivity() {

    private lateinit var preferences: AppPreferences
    private lateinit var switchDarkTheme: SwitchCompat
    private lateinit var radioDate: MaterialRadioButton
    private lateinit var radioTitle: MaterialRadioButton
    private lateinit var radioUnfinished: MaterialRadioButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        preferences = (application as TaskCalendarApp).preferences

        findViewById<MaterialToolbar>(R.id.toolbar)
            .setNavigationOnClickListener { finish() }

        switchDarkTheme = findViewById(R.id.switchDarkTheme)
        radioDate = findViewById(R.id.radioSortDate)
        radioTitle = findViewById(R.id.radioSortTitle)
        radioUnfinished = findViewById(R.id.radioSortUnfinished)

        setupThemeSwitch()
        setupSorting()
    }


    private fun setupThemeSwitch() {
        val isNightNow =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES


        switchDarkTheme.setOnCheckedChangeListener(null)
        switchDarkTheme.isChecked = isNightNow

        switchDarkTheme.setOnCheckedChangeListener { _, checked ->
            val mode = if (checked) ThemeMode.DARK else ThemeMode.LIGHT
            preferences.themeMode = mode
            AppCompatDelegate.setDefaultNightMode(mode.toNightMode())

        }
    }

    private fun setupSorting() {
        when (preferences.sortOrder) {
            SortOrder.BY_DATE -> radioDate.isChecked = true
            SortOrder.BY_TITLE -> radioTitle.isChecked = true
            SortOrder.UNFINISHED_FIRST -> radioUnfinished.isChecked = true
        }

        radioDate.setOnClickListener { preferences.sortOrder = SortOrder.BY_DATE }
        radioTitle.setOnClickListener { preferences.sortOrder = SortOrder.BY_TITLE }
        radioUnfinished.setOnClickListener { preferences.sortOrder = SortOrder.UNFINISHED_FIRST }
    }
}