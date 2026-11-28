package ru.university.taskcalendar

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

// Repository — единственная точка доступа к данным.
// ViewModel не знает, откуда берутся задачи (Room, сервер, файл) —
// если источник поменяется, переписывать придётся только этот класс.
class TaskRepository(private val taskDao: TaskDao) {

    val allTasks: Flow<List<Task>> = taskDao.observeAll()

    fun observeTask(id: Int): Flow<Task?> = taskDao.observeById(id)

    fun observeByDate(date: LocalDate): Flow<List<Task>> = taskDao.observeByDate(date.toString())

    fun observeDatesWithTasks(month: YearMonth): Flow<Set<LocalDate>> =
        taskDao.observeDatesWithTasks(month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString())
            .map { dates -> dates.mapTo(mutableSetOf(), LocalDate::parse) }

    // Все записи в базу — на фоновом потоке Dispatchers.IO
    suspend fun insert(task: Task) = withContext(Dispatchers.IO) { taskDao.insert(task) }

    suspend fun update(task: Task) = withContext(Dispatchers.IO) { taskDao.update(task) }

    suspend fun delete(id: Int) = withContext(Dispatchers.IO) { taskDao.delete(id) }
}
