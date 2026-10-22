package ru.university.taskcalendar

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider

class TaskDetailActivity : AppCompatActivity() {

    private lateinit var viewModel: TaskViewModel
    private var currentTask: Task? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_task_detail)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        viewModel = ViewModelProvider(this)[TaskViewModel::class.java]
        val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1)

        // Подписка на одну задачу: при её изменении экран обновится сам
        viewModel.task(taskId).observe(this) { task ->
            if (task == null) {
                finish() // задачи нет (например, её только что удалили)
                return@observe
            }
            showTask(task)
        }

        // Обновление: просто сообщаем ViewModel — экран перерисуется через observe
        findViewById<Button>(R.id.btnToggleDone).setOnClickListener {
            currentTask?.let { viewModel.toggleDone(it) }
        }

        findViewById<Button>(R.id.btnDelete).setOnClickListener {
            val task = currentTask ?: return@setOnClickListener
            AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, task.title))
                .setPositiveButton(R.string.delete) { _, _ ->
                    viewModel.deleteTask(task) {
                        Toast.makeText(applicationContext, R.string.task_deleted, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
    }

    private fun showTask(task: Task) {
        currentTask = task
        findViewById<TextView>(R.id.tvDetailTitle).text = task.title
        findViewById<TextView>(R.id.tvDetailDate).text =
            getString(R.string.label_date, DateUtils.toUi(task.date))
        findViewById<TextView>(R.id.tvDetailStatus).setText(
            if (task.isDone) R.string.status_done else R.string.status_not_done
        )
        findViewById<TextView>(R.id.tvDetailDescription).text = task.description
        findViewById<Button>(R.id.btnToggleDone).setText(
            if (task.isDone) R.string.mark_not_done else R.string.mark_done
        )
    }

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}