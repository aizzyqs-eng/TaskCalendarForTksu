package ru.university.taskcalendar

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class CalendarGridView(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {

    var onDaySelected: (LocalDate) -> Unit = {}

    private class DayCell(val view: View) {
        val number: TextView = view.findViewById(R.id.tvDayNumber)
        val dot: View = view.findViewById(R.id.taskDot)
        var date: LocalDate? = null
    }

    private val weeks = mutableListOf<LinearLayout>()
    private val cells = mutableListOf<DayCell>()
    private val dayNumber = DateTimeFormatter.ofPattern("d", LOCALE)
    private val fullDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", LOCALE)

    init {
        orientation = VERTICAL
        val inflater = LayoutInflater.from(context)
        val weekdays = addRow()
        for (day in DayOfWeek.values()) {
            val label = inflater.inflate(R.layout.calendar_weekday, weekdays, false) as TextView
            val shortName = day.getDisplayName(TextStyle.SHORT_STANDALONE, LOCALE)
            label.text = shortName.replaceFirstChar { it.titlecase(LOCALE) }
            weekdays.addView(label)
        }

        // Любой месяц занимает не больше шести недель. Ячейки переиспользуются при выборе дня.
        repeat(6) {
            val row = addRow()
            weeks.add(row)
            repeat(7) {
                val cell = DayCell(inflater.inflate(R.layout.calendar_day, row, false))
                cell.view.setOnClickListener { cell.date?.let(onDaySelected) }
                row.addView(cell.view)
                cells.add(cell)
            }
        }
    }

    private fun addRow(): LinearLayout {
        val row = LinearLayout(context)
        row.isBaselineAligned = false
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        return row
    }

    fun showMonth(selected: LocalDate, markedDates: Set<LocalDate>) {
        val month = YearMonth.from(selected)
        val offset = month.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value
        val days = month.lengthOfMonth()
        val today = LocalDate.now()

        weeks.forEachIndexed { week, row -> row.isVisible = week * 7 < offset + days }
        cells.forEachIndexed { index, cell ->
            val day = index - offset + 1
            if (day !in 1..days) {
                cell.date = null
                cell.view.visibility = View.INVISIBLE
                return@forEachIndexed
            }
            val date = month.atDay(day)
            val hasTasks = date in markedDates
            cell.date = date
            cell.view.visibility = View.VISIBLE
            cell.view.isSelected = date == selected
            cell.view.isActivated = date == today
            cell.number.text = date.format(dayNumber)
            cell.dot.visibility = if (hasTasks) View.VISIBLE else View.INVISIBLE

            var description = date.format(fullDate)
            if (date == today) description = resources.getString(R.string.calendar_day_today, description)
            if (hasTasks) description = resources.getString(R.string.calendar_day_has_tasks, description)
            cell.view.contentDescription = description
        }
    }

    companion object {
        val LOCALE: Locale = Locale.forLanguageTag("ru")
    }
}
