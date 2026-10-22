package ru.university.taskcalendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

// ViewModel хранит данные экрана и переживает пересоздание Activity
// (например, поворот экрана). Activity только показывает данные и
// передаёт сюда действия пользователя.
class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TaskRepository(AppDatabase.getInstance(application).taskDao())

    // LiveData — наблюдаемый контейнер: все подписчики (экраны)
    // автоматически получают новый список при изменении базы
    val tasks: LiveData<List<Task>> = repository.allTasks.asLiveData()

    // Запоминаем LiveData одной задачи, чтобы при повороте экрана
    // не создавать новый запрос к базе
    private var currentTask: LiveData<Task?>? = null

    fun task(id: Int): LiveData<Task?> =
        currentTask ?: repository.observeTask(id).asLiveData().also { currentTask = it }

    // viewModelScope — корутины автоматически отменяются, когда ViewModel уничтожается.
    // onDone вызывается после завершения записи — например, чтобы закрыть экран.
    fun addTask(task: Task, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.insert(task)
            onDone()
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch { repository.update(task) }
    }

    fun deleteTask(task: Task, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.delete(task)
            onDone()
        }
    }

    fun toggleDone(task: Task) = updateTask(task.copy(isDone = !task.isDone))
}