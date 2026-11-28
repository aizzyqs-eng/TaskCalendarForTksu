package ru.university.taskcalendar

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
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

    enum class SaveState { IDLE, SAVING, SAVED, FAILED }

    private val editorSaveState = MutableLiveData(SaveState.IDLE)
    val saveState: LiveData<SaveState> = editorSaveState

    fun addTask(task: Task) = save { repository.insert(task) }

    fun updateTask(task: Task) = save { repository.update(task) }

    // Результат записи получает текущий экран, даже если Activity успела пересоздаться.
    private fun save(write: suspend () -> Unit) {
        if (editorSaveState.value == SaveState.SAVING) return
        editorSaveState.value = SaveState.SAVING
        viewModelScope.launch {
            editorSaveState.value = try {
                write()
                SaveState.SAVED
            } catch (error: SQLiteException) {
                SaveState.FAILED
            }
        }
    }

    fun clearSaveError() {
        editorSaveState.value = SaveState.IDLE
    }

    fun deleteTask(id: Int, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.delete(id)
            onDeleted()
        }
    }

    fun toggleDone(task: Task) = updateTask(task.copy(isDone = !task.isDone))
}
