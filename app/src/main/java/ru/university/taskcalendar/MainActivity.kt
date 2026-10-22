package ru.university.taskcalendar

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: TaskViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Получаем ViewModel, привязанную к этому экрану.
        // При повороте экрана вернётся ТА ЖЕ ViewModel, а не новая.
        viewModel = ViewModelProvider(this)[TaskViewModel::class.java]

        val tvEmpty = findViewById<TextView>(R.id.tvEmpty)
        val adapter = TaskAdapter { task ->
            val intent = Intent(this, TaskDetailActivity::class.java)
            intent.putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.id)
            startActivity(intent)
        }
        val rvTasks = findViewById<RecyclerView>(R.id.rvTasks)
        rvTasks.layoutManager = LinearLayoutManager(this)
        rvTasks.adapter = adapter

        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(this, AddTaskActivity::class.java))
        }

        // Подписка на список задач. Срабатывает сразу и потом при КАЖДОМ
        // изменении в базе — вручную обновлять список больше не нужно.
        viewModel.tasks.observe(this) { tasks ->
            Log.d(TAG, "Список обновлён из базы: ${tasks.size} задач")
            adapter.setTasks(tasks)
            tvEmpty.isVisible = tasks.isEmpty()
        }
    }

    companion object {
        private const val TAG = "TaskDB"
    }
}