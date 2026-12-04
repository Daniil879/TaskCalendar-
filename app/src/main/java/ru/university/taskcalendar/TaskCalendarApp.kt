package ru.university.taskcalendar

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import ru.university.taskcalendar.data.AppDatabase
import ru.university.taskcalendar.data.TaskRepository
import ru.university.taskcalendar.notifications.NotificationHelper
import ru.university.taskcalendar.notifications.ReminderScheduler
import ru.university.taskcalendar.prefs.AppPreferences

class TaskCalendarApp : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val preferences: AppPreferences by lazy { AppPreferences(this) }

    val repository: TaskRepository by lazy {
        TaskRepository(AppDatabase.getInstance(this).taskDao())
    }

    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(this) }

    override fun onCreate() {
        super.onCreate()


        AppCompatDelegate.setDefaultNightMode(preferences.themeMode.toNightMode())


        NotificationHelper.createChannel(this)


        applicationScope.launch { repository.seedDemoDataIfEmpty() }
    }
}