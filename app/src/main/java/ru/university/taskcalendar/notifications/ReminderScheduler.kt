package ru.university.taskcalendar.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import ru.university.taskcalendar.data.Task
import ru.university.taskcalendar.util.isoToDisplayOrNull
import ru.university.taskcalendar.util.reminderDateTimeOrNull
import java.time.ZoneId


class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager


    fun schedule(task: Task): Boolean {
        val triggerAt = triggerAtMillis(task) ?: return false
        if (triggerAt <= System.currentTimeMillis()) return false

        val manager = alarmManager ?: return false
        val pendingIntent = buildPendingIntent(task)

        val canScheduleExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                manager.canScheduleExactAlarms()

        if (canScheduleExact) {
            manager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
            Log.d(TAG, "Точное напоминание #${task.id} запланировано на $triggerAt")
        } else {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
            Log.w(TAG, "Нет разрешения на точные будильники — неточное напоминание #${task.id}")
        }
        return true
    }


    fun cancel(task: Task) {
        val manager = alarmManager ?: return
        val pendingIntent = buildPendingIntent(task)
        manager.cancel(pendingIntent)
        pendingIntent.cancel()
        Log.d(TAG, "Напоминание #${task.id} отменено")
    }

    fun triggerAtMillis(task: Task): Long? {
        val dateTime = reminderDateTimeOrNull(task.date, task.time) ?: return null
        return dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }


    private fun buildPendingIntent(task: Task): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_REMINDER
            putExtra(ReminderReceiver.EXTRA_TASK_ID, task.id)
            putExtra(ReminderReceiver.EXTRA_TITLE, task.title)
            putExtra(ReminderReceiver.EXTRA_DESCRIPTION, task.description)
            putExtra(ReminderReceiver.EXTRA_DATE, task.date.isoToDisplayOrNull() ?: task.date)
            putExtra(ReminderReceiver.EXTRA_TIME, task.time)
        }
        return PendingIntent.getBroadcast(
            context,
            task.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private companion object {
        const val TAG = "REMINDER"
    }
}