package ru.university.taskcalendar

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskReminderDeliveryTest {
    @Test
    fun receiverAcceptsOnlyTheCurrentDueTimeOfAnOpenTask() {
        val task = Task(1, "Защита", "", "2026-12-01", "09:00")
        val due = requireNotNull(TaskReminders.triggerTime(task))
        assertTrue(TaskReminders.matchesDelivery(task, due, due))
        assertTrue(TaskReminders.matchesDelivery(task, due, due + 1_000))
        assertFalse(TaskReminders.matchesDelivery(task, due, due - 1))
        assertFalse(TaskReminders.matchesDelivery(task.copy(time = "09:10"), due, due))
        assertFalse(TaskReminders.matchesDelivery(task.copy(time = null), due, due))
        assertFalse(TaskReminders.matchesDelivery(task.copy(isDone = true), due, due))
    }
}
