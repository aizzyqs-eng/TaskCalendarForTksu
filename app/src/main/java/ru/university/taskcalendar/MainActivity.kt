package ru.university.taskcalendar

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: TaskViewModel
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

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
        val tvMonth = findViewById<TextView>(R.id.tvMonth)
        val tvDayHeading = findViewById<TextView>(R.id.tvDayHeading)
        ViewCompat.setAccessibilityHeading(tvMonth, true)
        ViewCompat.setAccessibilityHeading(tvDayHeading, true)
        val calendar = findViewById<CalendarGridView>(R.id.calendarGrid)
        calendar.onDaySelected = viewModel::selectDate
        findViewById<View>(R.id.btnPreviousMonth).setOnClickListener { viewModel.changeMonth(-1) }
        findViewById<View>(R.id.btnNextMonth).setOnClickListener { viewModel.changeMonth(1) }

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
        rvTasks.itemAnimator = null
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
            val date = viewModel.calendar.value?.selectedDate ?: return@setOnClickListener
            startActivity(Intent(this, AddEditTaskActivity::class.java)
                .putExtra(AddEditTaskActivity.EXTRA_DATE, date.toString()))
        }

        val locale = CalendarGridView.LOCALE
        val monthFormat = DateTimeFormatter.ofPattern("LLLL yyyy", locale)
        val dayFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)
        var previousDate: LocalDate? = null
        viewModel.calendar.observe(this) { state ->
            val date = state.selectedDate
            if (previousDate != date) {
                // Сбрасываем предыдущий день сразу, пока Room загружает новый список.
                adapter.submitList(null)
                rvTasks.scrollToPosition(0)
                tvMonth.text = date.format(monthFormat).replaceFirstChar { it.titlecase(locale) }
                tvDayHeading.text = date.format(dayFormat).replaceFirstChar { it.titlecase(locale) }
                previousDate = date
            }
            calendar.showMonth(date, state.markedDates)
            if (state.tasksLoaded) adapter.submitList(state.tasks)
            tvEmpty.isVisible = state.tasksLoaded && state.tasks.isEmpty()
        }
        requestNotificationPermissionOnFirstLaunch()
    }

    private fun requestNotificationPermissionOnFirstLaunch() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val preferences = getSharedPreferences("reminders", MODE_PRIVATE)
        if (preferences.getBoolean("notification_permission_checked", false)) return
        preferences.edit { putBoolean("notification_permission_checked", true) }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
