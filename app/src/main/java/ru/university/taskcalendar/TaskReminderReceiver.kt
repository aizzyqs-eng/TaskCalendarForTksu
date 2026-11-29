package ru.university.taskcalendar

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as CalendarApplication
        val result = goAsync()
        app.appScope.launch {
            try {
                when (intent.action) {
                    ACTION_REMIND -> app.repository.deliverReminder(
                        intent.getIntExtra(EXTRA_TASK_ID, -1),
                        intent.getLongExtra(EXTRA_TRIGGER_TIME, -1L)
                    )
                    Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
                    Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED ->
                        app.repository.restoreReminders()
                }
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "ru.university.taskcalendar.REMIND"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TRIGGER_TIME = "trigger_at"
    }
}
