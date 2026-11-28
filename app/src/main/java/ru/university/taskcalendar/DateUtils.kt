package ru.university.taskcalendar

import java.time.LocalDate
import java.time.format.DateTimeFormatter

// В базе дата хранится как "2026-10-06" (удобно сортировать и сравнивать),
// а пользователю показываем привычное "06.10.2026".
object DateUtils {

    private val uiFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    fun toUi(dbDate: String): String = LocalDate.parse(dbDate).format(uiFormat)
}
