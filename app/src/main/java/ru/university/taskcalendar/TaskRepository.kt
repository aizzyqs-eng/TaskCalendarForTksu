package ru.university.taskcalendar

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

// Repository — единственная точка доступа к данным.
// ViewModel не знает, откуда берутся задачи (Room, сервер, файл) —
// если источник поменяется, переписывать придётся только этот класс.
class TaskRepository(private val taskDao: TaskDao) {

    val allTasks: Flow<List<Task>> = taskDao.observeAll()

    fun observeTask(id: Int): Flow<Task?> = taskDao.observeById(id)

    // Все записи в базу — на фоновом потоке Dispatchers.IO
    suspend fun insert(task: Task) = withContext(Dispatchers.IO) { taskDao.insert(task) }

    suspend fun update(task: Task) = withContext(Dispatchers.IO) { taskDao.update(task) }

    suspend fun delete(task: Task) = withContext(Dispatchers.IO) { taskDao.delete(task) }
}