package ru.university.taskcalendar

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.asLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class CalendarState(
    val selectedDate: LocalDate,
    val markedDates: Set<LocalDate> = emptySet(),
    val tasks: List<Task> = emptyList(),
    val tasksLoaded: Boolean = false,
    val hasTasksForDay: Boolean = false
)

// ViewModel хранит данные экрана и переживает пересоздание Activity
// (например, поворот экрана). Activity только показывает данные и
// передаёт сюда действия пользователя.
class TaskViewModel(application: Application, private val savedState: SavedStateHandle) : AndroidViewModel(application) {

    private val repository = (application as CalendarApplication).repository

    // LiveData — наблюдаемый контейнер: все подписчики (экраны)
    // автоматически получают новый список при изменении базы
    val tasks: LiveData<List<Task>> = repository.allTasks.asLiveData()

    private val selectedDate = savedState.getLiveData("calendar_date", LocalDate.now().toString())
    private val query = savedState.getStateFlow("calendar_query", "")
    private val preferences = application.getSharedPreferences("calendar_settings", Context.MODE_PRIVATE)
    private val order = MutableStateFlow(
        preferences.getString("sort_order", null).let { saved ->
            TaskSortOrder.entries.firstOrNull { it.name == saved } ?: TaskSortOrder.DATE
        }
    )
    val searchQuery: String get() = query.value
    val sortOrder: TaskSortOrder get() = order.value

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
        val filteredDay = combine(repository.observeByDate(date), query, order) { tasks, text, sort ->
            CalendarState(
                selectedDate = date,
                tasks = sort.filterAndSort(tasks, text),
                tasksLoaded = true,
                hasTasksForDay = tasks.isNotEmpty()
            )
        }.flowOn(Dispatchers.Default).asLiveData()
        day.addSource(filteredDay) { state ->
            day.value = state.copy(markedDates = requireNotNull(day.value).markedDates)
        }
        day
    }

    fun setSearchQuery(text: String) {
        savedState["calendar_query"] = text
    }

    fun setSortOrder(value: TaskSortOrder) {
        order.value = value
        preferences.edit { putString("sort_order", value.name) }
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
