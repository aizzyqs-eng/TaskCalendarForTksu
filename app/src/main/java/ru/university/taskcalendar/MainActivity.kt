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
import androidx.recyclerview.widget.ItemTouchHelper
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
        val adapter = TaskAdapter(
            onEdit = { task ->
                startActivity(Intent(this, AddEditTaskActivity::class.java)
                    .putExtra(AddEditTaskActivity.EXTRA_TASK_ID, task.id))
            },
            onDetails = { task ->
                startActivity(Intent(this, TaskDetailActivity::class.java)
                    .putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.id))
            }
        )
        val rvTasks = findViewById<RecyclerView>(R.id.rvTasks)
        rvTasks.layoutManager = LinearLayoutManager(this)
        rvTasks.adapter = adapter
        val swipe = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(list: RecyclerView, from: RecyclerView.ViewHolder, to: RecyclerView.ViewHolder) = false

            override fun onSwiped(holder: RecyclerView.ViewHolder, direction: Int) {
                val position = holder.adapterPosition
                val task = adapter.currentList.getOrNull(position) ?: return
                // До подтверждения карточка остаётся в списке. Удаление из Room обновит его само.
                adapter.notifyItemChanged(position)
                DeleteTaskDialog.newInstance(task).show(supportFragmentManager, "deleteTask")
            }
        }
        ItemTouchHelper(swipe).attachToRecyclerView(rvTasks)

        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(this, AddEditTaskActivity::class.java))
        }

        // Подписка на список задач. Срабатывает сразу и потом при КАЖДОМ
        // изменении в базе — вручную обновлять список больше не нужно.
        viewModel.tasks.observe(this) { tasks ->
            Log.d(TAG, "Список обновлён из базы: ${tasks.size} задач")
            adapter.submitList(tasks)
            tvEmpty.isVisible = tasks.isEmpty()
        }
    }

    companion object {
        private const val TAG = "TaskDB"
    }
}
