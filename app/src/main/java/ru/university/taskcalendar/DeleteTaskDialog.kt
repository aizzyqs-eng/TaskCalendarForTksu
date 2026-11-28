package ru.university.taskcalendar

import android.app.Dialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider

class DeleteTaskDialog : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val args = requireArguments()
        return AlertDialog.Builder(requireContext())
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, args.getString("title")))
            .setPositiveButton(R.string.delete) { _, _ ->
                val viewModel = ViewModelProvider(requireActivity())[TaskViewModel::class.java]
                val context = requireContext().applicationContext
                viewModel.deleteTask(args.getInt("id")) {
                    Toast.makeText(context, R.string.task_deleted, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .create()
    }

    companion object {
        fun newInstance(task: Task) = DeleteTaskDialog().apply {
            arguments = Bundle().apply {
                putInt("id", task.id)
                putString("title", task.title)
            }
        }
    }
}
