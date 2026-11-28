package ru.university.taskcalendar

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.asLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class CalendarState(
    val selectedDate: LocalDate,
    val markedDates: Set<LocalDate> = emptySet(),
    val tasks: List<Task> = emptyList(),
    val tasksLoaded: Boolean = false
)

// ViewModel хранит данные экрана и переживает пересоздание Activity
// (например, поворот экрана). Activity только показывает данные и
// передаёт сюда действия пользователя.
class TaskViewModel(application: Application, savedState: SavedStateHandle) : AndroidViewModel(application) {

    private val repository = TaskRepository(AppDatabase.getInstance(application).taskDao())

    // LiveData — наблюдаемый контейнер: все подписчики (экраны)
    // автоматически получают новый список при изменении базы
    val tasks: LiveData<List<Task>> = repository.allTasks.asLiveData()

    private val selectedDate = savedState.getLiveData("calendar_date", LocalDate.now().toString())
    private var currentMonth: YearMonth? = null
    private lateinit var markedDates: LiveData<Set<LocalDate>>

    val calendar: LiveData<CalendarState> = selectedDate.switchMap { isoDate ->
        val date = LocalDate.parse(isoDate)
        val month = YearMonth.from(date)
        if (month != currentMonth) {
            markedDates = repository.observeDatesWithTasks(month).asLiveData()
            currentMonth = month
        }

        // При выборе дня старый список сразу исчезает, а отметки того же месяца сохраняются.
        val day = MediatorLiveData(CalendarState(date, markedDates.value.orEmpty()))
        day.addSource(markedDates) { dates ->
            day.value = requireNotNull(day.value).copy(markedDates = dates)
        }
        day.addSource(repository.observeByDate(date).asLiveData()) { tasks ->
            day.value = requireNotNull(day.value).copy(tasks = tasks, tasksLoaded = true)
        }
        day
    }

    fun selectDate(date: LocalDate) {
        val isoDate = date.toString()
        if (selectedDate.value != isoDate) selectedDate.value = isoDate
    }

    fun changeMonth(offset: Long) {
        selectDate(LocalDate.parse(selectedDate.value).plusMonths(offset))
    }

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
