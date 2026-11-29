package ru.university.taskcalendar

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class TaskReminderChangesTest {
    @Test
    fun eachTaskOwnsItsAlarmAndEditsCanDisarmIt() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val reminders = TaskReminders(context)
        val repo = TaskRepository(db.taskDao(), reminders)
        val tomorrow = LocalDate.now().plusDays(1).toString()
        // Автоматические ID пользовательских задач положительны.
        val first = Task(-701, "Первая", "", tomorrow, "12:00")
        val second = first.copy(id = -702, title = "Вторая")
        try {
            repo.insert(first)
            repo.insert(second)
            assertNotNull(alarm(context, first.id))
            assertNotNull(alarm(context, second.id))

            repo.update(first.copy(time = null))
            assertNull(alarm(context, first.id))
            assertNotNull(alarm(context, second.id))

            repo.update(first.copy(time = "14:00"))
            assertNotNull(alarm(context, first.id))
            repo.update(first.copy(isDone = true))
            assertNull(alarm(context, first.id))

            repo.update(first.copy(date = LocalDate.now().minusDays(1).toString()))
            assertNull(alarm(context, first.id))
            repo.delete(second.id)
            assertNull(alarm(context, second.id))
        } finally {
            reminders.cancel(first.id)
            reminders.cancel(second.id)
            db.close()
        }
    }

    private fun alarm(context: Context, id: Int): PendingIntent? = PendingIntent.getBroadcast(
        context, id, Intent(context, TaskReminderReceiver::class.java).setAction(TaskReminderReceiver.ACTION_REMIND),
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
}
