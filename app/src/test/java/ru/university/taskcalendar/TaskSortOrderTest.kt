package ru.university.taskcalendar

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskSortOrderTest {
    private val early = Task(1, "Яблочный отчёт", "", "2026-12-10", "08:15", true)
    private val noon = Task(2, "ёжик и отчёт", "", early.date, "12:30")
    private val late = Task(3, "Анализ отчёта", "", early.date, "16:40")
    private val day = listOf(early, noon, late)

    @Test
    fun russianSearchMatchesOnlyTitlesAndTreatsWildcardsLiterally() {
        val tasks = day + late.copy(title = "Скидка 10%", description = "отчёт")
        assertEquals(day, TaskSortOrder.DATE.filterAndSort(tasks, "  ОтЧёТ  "))
        assertEquals(listOf(tasks.last()), TaskSortOrder.DATE.filterAndSort(tasks, "%"))
        assertEquals(tasks, TaskSortOrder.DATE.filterAndSort(tasks, " "))
        assertEquals(emptyList<Task>(), TaskSortOrder.DATE.filterAndSort(tasks, "ночь"))
    }

    @Test
    fun eachSortPreservesMatchingRowsAndUsesTimeToBreakTies() {
        assertEquals(day, TaskSortOrder.DATE.filterAndSort(day, "отчёт"))
        assertEquals(listOf(late, noon, early), TaskSortOrder.TITLE.filterAndSort(day, "отчёт"))
        assertEquals(listOf(noon, late, early), TaskSortOrder.UNDONE_FIRST.filterAndSort(day, "отчёт"))
        val secondAnalysis = late.copy(id = 4, title = "анализ отчёта", time = "19:00")
        assertEquals(listOf(late, secondAnalysis), TaskSortOrder.TITLE.filterAndSort(day + secondAnalysis, "АНАЛИЗ"))
    }
}
