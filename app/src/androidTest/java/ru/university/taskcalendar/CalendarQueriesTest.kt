package ru.university.taskcalendar

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
class CalendarQueriesTest {
    @Test
    fun leapDayAndMonthMarksFollowEditsAndDeletion() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = database.taskDao()
            val repository = TaskRepository(dao, TaskReminders(context))
            val first = LocalDate.of(2028, 2, 1)
            val last = LocalDate.of(2028, 2, 29)
            val task = Task(title = "Утро", description = "", date = last.toString(), time = "08:15")
            val eveningId = dao.insert(task.copy(title = "Вечер", time = "19:00")).toInt()
            val morningId = dao.insert(task).toInt()
            dao.insert(task.copy(date = first.toString()))
            dao.insert(task.copy(date = first.minusDays(1).toString()))
            dao.insert(task.copy(date = last.plusDays(1).toString()))

            val marks = repository.observeDatesWithTasks(YearMonth.from(last)).distinctUntilChanged().produceIn(this)
            val tasks = repository.observeByDate(last).distinctUntilChanged().produceIn(this)
            try {
                withTimeout(10_000) {
                    assertEquals(setOf(first, last), marks.receive())
                    assertEquals(listOf(morningId, eveningId), tasks.receive().map { it.id })

                    dao.update(task.copy(id = morningId, date = last.plusDays(1).toString()))
                    assertEquals(listOf(eveningId), tasks.receive().map { it.id })
                    dao.delete(eveningId)
                    assertEquals(emptyList<Task>(), tasks.receive())
                    assertEquals(setOf(first), marks.receive())
                }
            } finally {
                tasks.cancel()
                marks.cancel()
            }
        } finally {
            database.close()
        }
    }

    @Test
    fun titleSearchUsesOnlySelectedDayAndLeavesMonthMarksVisible() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = database.taskDao()
            val repository = TaskRepository(dao, TaskReminders(context))
            val first = LocalDate.of(2026, 12, 10)
            val second = first.plusDays(1)
            val task = Task(title = "Защита отчёта", description = "", date = first.toString())
            val id = dao.insert(task).toInt()
            dao.insert(task.copy(title = "Семинар"))
            dao.insert(task.copy(title = "Практика", date = second.toString()))

            suspend fun search(date: LocalDate): List<Int> {
                val rows = repository.observeByDate(date).first()
                return TaskSortOrder.TITLE.filterAndSort(rows, "ОТЧЁТ").map { it.id }
            }

            assertEquals(listOf(id), search(first))
            assertEquals(emptyList<Int>(), search(second))
            dao.update(task.copy(id = id, date = second.toString()))
            assertEquals(emptyList<Int>(), search(first))
            assertEquals(listOf(id), search(second))
            assertEquals(setOf(first, second), repository.observeDatesWithTasks(YearMonth.from(first)).first())
        } finally {
            database.close()
        }
    }
}
