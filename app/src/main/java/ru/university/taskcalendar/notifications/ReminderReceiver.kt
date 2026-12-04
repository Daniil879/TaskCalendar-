package ru.university.taskcalendar.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log


class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMINDER) return

        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val description = intent.getStringExtra(EXTRA_DESCRIPTION).orEmpty()
        val date = intent.getStringExtra(EXTRA_DATE).orEmpty()
        val time = intent.getStringExtra(EXTRA_TIME).orEmpty()

        Log.d("REMINDER", "Сработало напоминание #$taskId — $title ($date $time)")

        NotificationHelper.showTaskReminder(
            context = context,
            taskId = taskId,
            title = title.ifBlank { context.getString(ru.university.taskcalendar.R.string.app_name) },
            description = description,
            dateDisplay = date,
            time = time
        )
    }

    companion object {
        const val ACTION_REMINDER = "ru.university.taskcalendar.action.REMINDER"

        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_DESCRIPTION = "extra_description"
        const val EXTRA_DATE = "extra_date"
        const val EXTRA_TIME = "extra_time"
    }
}