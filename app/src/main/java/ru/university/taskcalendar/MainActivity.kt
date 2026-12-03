package ru.university.taskcalendar

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.SearchView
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
        val calendarPane = findViewById<View>(R.id.calendarPane)
        val addButton = findViewById<FloatingActionButton>(R.id.fabAdd)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val keyboardOpen = insets.isVisible(WindowInsetsCompat.Type.ime())
            val edges = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(edges.left, edges.top, edges.right, edges.bottom)
            calendarPane.isVisible = !keyboardOpen
            addButton.isVisible = !keyboardOpen
            insets
        }

        // Получаем ViewModel, привязанную к этому экрану.
        // При повороте экрана вернётся ТА ЖЕ ViewModel, а не новая.
        viewModel = ViewModelProvider(this)[TaskViewModel::class.java]

        setUpTaskControls()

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

        addButton.setOnClickListener {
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
            if (tvEmpty.isVisible) {
                tvEmpty.setText(if (state.hasTasksForDay) R.string.task_search_empty else R.string.calendar_empty_day)
            }
        }
        requestNotificationPermissionOnFirstLaunch()
    }

    private fun setUpTaskControls() {
        val search = findViewById<SearchView>(R.id.searchTasks)
        search.imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        search.setQuery(viewModel.searchQuery, false)
        search.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextChange(text: String): Boolean {
                viewModel.setSearchQuery(text)
                return true
            }

            override fun onQueryTextSubmit(text: String): Boolean {
                search.clearFocus()
                return true
            }
        })

        val sortButton = findViewById<View>(R.id.btnSort)
        ViewCompat.setStateDescription(sortButton, getString(viewModel.sortOrder.label()))
        sortButton.setOnClickListener {
            val popup = PopupMenu(this, sortButton)
            for (sort in TaskSortOrder.values()) {
                val item = popup.menu.add(0, sort.ordinal, sort.ordinal, sort.label())
                item.setOnMenuItemClickListener {
                    viewModel.setSortOrder(sort)
                    ViewCompat.setStateDescription(sortButton, getString(sort.label()))
                    true
                }
            }
            popup.menu.setGroupCheckable(0, true, true)
            popup.menu.findItem(viewModel.sortOrder.ordinal).isChecked = true
            popup.show()
        }

        findViewById<View>(R.id.btnSettings).setOnClickListener {
            search.clearFocus()
            ThemeSettingsDialog().show(supportFragmentManager, "themeSettings")
        }
    }

    private fun TaskSortOrder.label() = when (this) {
        TaskSortOrder.DATE -> R.string.task_sort_date
        TaskSortOrder.TITLE -> R.string.task_sort_title
        TaskSortOrder.UNDONE_FIRST -> R.string.task_sort_undone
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
