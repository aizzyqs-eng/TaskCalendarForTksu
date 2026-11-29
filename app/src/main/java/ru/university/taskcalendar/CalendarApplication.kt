package ru.university.taskcalendar

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CalendarApplication : Application() {
    private val reminders by lazy { TaskReminders(this) }
    val repository by lazy { TaskRepository(AppDatabase.getInstance(this).taskDao(), reminders) }
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        reminders.createChannel()
        // В том числе восстанавливает напоминания после обновления со старой версии.
        appScope.launch { repository.restoreReminders() }
    }
}
