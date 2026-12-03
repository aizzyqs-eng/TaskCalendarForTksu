package ru.university.taskcalendar

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CalendarApplication : Application() {
    private val settings by lazy { getSharedPreferences("calendar_settings", MODE_PRIVATE) }
    private val reminders by lazy { TaskReminders(this) }
    val repository by lazy { TaskRepository(AppDatabase.getInstance(this).taskDao(), reminders) }
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        if (settings.contains("dark_theme")) applyTheme(settings.getBoolean("dark_theme", false))
        reminders.createChannel()
        // В том числе восстанавливает напоминания после обновления со старой версии.
        appScope.launch { repository.restoreReminders() }
    }

    fun setDarkTheme(dark: Boolean) {
        settings.edit { putBoolean("dark_theme", dark) }
        applyTheme(dark)
    }

    private fun applyTheme(dark: Boolean) {
        val mode = if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
