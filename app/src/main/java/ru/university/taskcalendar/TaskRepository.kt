package ru.university.taskcalendar

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

// Repository — единственная точка доступа к данным.
// ViewModel не знает, откуда берутся задачи (Room, сервер, файл) —
// если источник поменяется, переписывать придётся только этот класс.
class TaskRepository(private val taskDao: TaskDao, private val reminders: TaskReminders) {

    // Изменения задачи, восстановление будильников и доставка идут в одном порядке.
    private val reminderLock = Mutex()

    val allTasks: Flow<List<Task>> = taskDao.observeAll()

    fun observeTask(id: Int): Flow<Task?> = taskDao.observeById(id)

    fun observeByDate(date: LocalDate): Flow<List<Task>> = taskDao.observeByDate(date.toString())

    fun observeDatesWithTasks(month: YearMonth): Flow<Set<LocalDate>> =
        taskDao.observeDatesWithTasks(month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString())
            .map { dates -> dates.mapTo(mutableSetOf(), LocalDate::parse) }

    private suspend fun <T> withReminders(action: suspend () -> T): T =
        withContext(Dispatchers.IO + NonCancellable) { reminderLock.withLock { action() } }

    suspend fun insert(task: Task) = withReminders {
        val id = taskDao.insert(task)
        reminders.scheduleFuture(task.copy(id = id.toInt()))
        id
    }

    suspend fun update(task: Task) = withReminders {
        taskDao.update(task)
        reminders.cancel(task.id)
        // Задачу мог удалить другой экран до начала этой операции.
        taskDao.getById(task.id)?.let(reminders::scheduleFuture)
    }

    suspend fun delete(id: Int) = withReminders {
        taskDao.delete(id)
        reminders.cancel(id)
    }

    suspend fun restoreReminders() = withReminders {
        val candidates = taskDao.getReminderCandidates(LocalDate.now().toString())
        candidates.forEach(reminders::scheduleFuture)
    }

    suspend fun deliverReminder(id: Int, expectedTime: Long) = withReminders {
        val task = taskDao.getById(id) ?: return@withReminders
        if (TaskReminders.matchesDelivery(task, expectedTime, System.currentTimeMillis())) {
            reminders.notify(task)
        }
    }
}
