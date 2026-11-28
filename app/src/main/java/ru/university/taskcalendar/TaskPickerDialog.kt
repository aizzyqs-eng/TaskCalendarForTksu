package ru.university.taskcalendar

import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import java.time.LocalDate
import java.time.LocalTime

class TaskPickerDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val args = requireArguments()
        val initialDate = args.getString(DATE)?.let(LocalDate::parse)
        if (initialDate != null) {
            return DatePickerDialog(requireContext(), { _, year, month, day ->
                val selected = LocalDate.of(year, month + 1, day)
                parentFragmentManager.setFragmentResult(RESULT, bundleOf(DATE to selected.toString()))
            }, initialDate.year, initialDate.monthValue - 1, initialDate.dayOfMonth)
        }

        val initialTime = LocalTime.parse(requireNotNull(args.getString(TIME)))
        return TimePickerDialog(requireContext(), { _, hour, minute ->
            val selected = LocalTime.of(hour, minute)
            parentFragmentManager.setFragmentResult(RESULT, bundleOf(TIME to selected.toString()))
        }, initialTime.hour, initialTime.minute, true)
    }

    companion object {
        const val RESULT = "task_picker_result"
        const val DATE = "date"
        const val TIME = "time"

        fun forDate(date: LocalDate) = TaskPickerDialog().apply {
            arguments = bundleOf(DATE to date.toString())
        }

        fun forTime(time: LocalTime) = TaskPickerDialog().apply {
            arguments = bundleOf(TIME to time.toString())
        }
    }
}
