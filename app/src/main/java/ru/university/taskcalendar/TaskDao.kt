package ru.university.taskcalendar

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Int)

    // Flow — «живой» запрос: Room сам присылает новый результат
    // при каждом изменении таблицы tasks. Поэтому suspend здесь не нужен.
    @Query("SELECT * FROM tasks ORDER BY date ASC")
    fun observeAll(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeById(id: Int): Flow<Task?>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Int): Task?

    @Query("SELECT * FROM tasks WHERE isDone = 0 AND time IS NOT NULL AND date >= :today")
    suspend fun getReminderCandidates(today: String): List<Task>

    @Query("SELECT * FROM tasks WHERE date = :date ORDER BY time ASC, id ASC")
    fun observeByDate(date: String): Flow<List<Task>>

    @Query("SELECT DISTINCT date FROM tasks WHERE date >= :firstDay AND date < :nextMonth ORDER BY date")
    fun observeDatesWithTasks(firstDay: String, nextMonth: String): Flow<List<String>>
}
