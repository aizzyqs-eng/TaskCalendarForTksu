package ru.university.taskcalendar

import java.text.Collator
import java.util.Locale

enum class TaskSortOrder {
    DATE, TITLE, UNDONE_FIRST;

    fun filterAndSort(tasks: List<Task>, query: String): List<Task> {
        val text = query.trim()
        val matches = if (text.isEmpty()) tasks else tasks.filter { it.title.contains(text, ignoreCase = true) }
        // Room уже упорядочил задачи дня по времени и ID. При равных ключах этот порядок сохраняется.
        return when (this) {
            DATE -> matches
            TITLE -> {
                val collator = Collator.getInstance(Locale.forLanguageTag("ru")).apply {
                    strength = Collator.SECONDARY
                }
                matches.sortedWith { first, second -> collator.compare(first.title, second.title) }
            }
            UNDONE_FIRST -> matches.sortedBy { it.isDone }
        }
    }
}
