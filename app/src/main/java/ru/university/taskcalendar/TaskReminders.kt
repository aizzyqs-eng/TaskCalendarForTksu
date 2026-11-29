package ru.university.taskcalendar

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.time.LocalDateTime
import java.time.ZoneId

class TaskReminders(context: Context) {
    private val app = context.applicationContext
    private val alarms = app.getSystemService(AlarmManager::class.java)
    private val notifications = app.getSystemService(NotificationManager::class.java)

    fun createChannel() {
        notifications.createNotificationChannel(NotificationChannel(
            CHANNEL_ID, app.getString(R.string.reminders_channel_name), NotificationManager.IMPORTANCE_HIGH
        ))
    }

    fun notificationsEnabled(): Boolean = notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    private fun alarmIntent() = Intent(app, TaskReminderReceiver::class.java)
        .setAction(TaskReminderReceiver.ACTION_REMIND)

    fun scheduleFuture(task: Task) {
        val time = triggerTime(task) ?: return
        if (time <= System.currentTimeMillis()) return

        val intent = alarmIntent()
            .putExtra(TaskReminderReceiver.EXTRA_TASK_ID, task.id)
            .putExtra(TaskReminderReceiver.EXTRA_TRIGGER_TIME, time)
        val pending = PendingIntent.getBroadcast(app, task.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        if (canScheduleExact()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
        }
    }

    fun cancel(id: Int) {
        val pending = PendingIntent.getBroadcast(app, id, alarmIntent(),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pending != null) {
            alarms.cancel(pending)
            pending.cancel()
        }
        notifications.cancel(id)
    }

    fun notify(task: Task) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        if (!notificationsEnabled()) return

        val details = Intent(app, TaskDetailActivity::class.java)
            .putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.id)
        val openTask = PendingIntent.getActivity(app, task.id, details,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val body = task.description.ifBlank {
            app.getString(R.string.date_and_time, DateUtils.toUi(task.date), task.time)
        }
        val notification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_task_reminder)
            .setContentTitle(task.title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openTask)
            .setAutoCancel(true)
            .build()
        notifications.notify(task.id, notification)
    }

    companion object {
        const val CHANNEL_ID = "task_reminders"

        internal fun matchesDelivery(task: Task, expectedTime: Long, now: Long): Boolean =
            expectedTime <= now && triggerTime(task) == expectedTime

        internal fun triggerTime(task: Task): Long? {
            val time = task.time ?: return null
            if (task.isDone) return null
            return LocalDateTime.parse("${task.date}T$time")
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
    }
}
