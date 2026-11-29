package ru.university.taskcalendar

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.textfield.TextInputLayout
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

class AddEditTaskActivity : AppCompatActivity() {

    private lateinit var viewModel: TaskViewModel
    private lateinit var titleField: EditText
    private lateinit var descriptionField: EditText
    private lateinit var doneField: CheckBox
    private lateinit var reminders: TaskReminders
    private var date = LocalDate.now()
    private var time: LocalTime? = null
    private var draftReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_edit_task)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        reminders = TaskReminders(this)
        viewModel = ViewModelProvider(this)[TaskViewModel::class.java]
        titleField = findViewById(R.id.etTitle)
        descriptionField = findViewById(R.id.etDescription)
        doneField = findViewById(R.id.cbDone)
        doneField.setOnCheckedChangeListener { _, _ -> showReminderState() }
        val taskId = intent.getIntExtra(EXTRA_TASK_ID, 0)
        val fields = findViewById<View>(R.id.editorFields)
        val initialDate = if (taskId == 0) intent.getStringExtra(EXTRA_DATE) else null
        val draftDate = savedInstanceState?.getString(KEY_DATE) ?: initialDate
        date = try {
            draftDate?.let(LocalDate::parse) ?: LocalDate.now()
        } catch (error: DateTimeParseException) {
            LocalDate.now()
        }
        time = savedInstanceState?.getString(KEY_TIME)?.let(LocalTime::parse)
        draftReady = savedInstanceState?.getBoolean(KEY_DRAFT_READY) == true || taskId == 0
        fields.isVisible = draftReady
        if (taskId != 0) {
            findViewById<TextView>(R.id.tvEditorTitle).setText(R.string.title_edit_task)
            viewModel.task(taskId).observe(this) { task ->
                if (task == null) {
                    finish()
                } else if (!draftReady) {
                    titleField.setText(task.title)
                    descriptionField.setText(task.description)
                    doneField.isChecked = task.isDone
                    date = LocalDate.parse(task.date)
                    time = task.time?.let(LocalTime::parse)
                    draftReady = true
                    showDateAndTime()
                    fields.isVisible = true
                }
            }
        }
        showDateAndTime()

        supportFragmentManager.setFragmentResultListener(TaskPickerDialog.RESULT, this) { _, values ->
            values.getString(TaskPickerDialog.DATE)?.let { date = LocalDate.parse(it) }
            values.getString(TaskPickerDialog.TIME)?.let { time = LocalTime.parse(it) }
            showDateAndTime()
        }
        findViewById<Button>(R.id.btnDate).setOnClickListener {
            TaskPickerDialog.forDate(date).show(supportFragmentManager, "datePicker")
        }
        findViewById<Button>(R.id.btnTime).setOnClickListener {
            TaskPickerDialog.forTime(time ?: LocalTime.now()).show(supportFragmentManager, "timePicker")
        }
        findViewById<Button>(R.id.btnClearTime).setOnClickListener {
            time = null
            showDateAndTime()
        }

        val titleInput = findViewById<TextInputLayout>(R.id.titleInput)
        titleField.doAfterTextChanged { titleInput.error = null }
        val saveButton = findViewById<Button>(R.id.btnSave)
        saveButton.setOnClickListener {
            val title = titleField.text.toString().trim()
            if (title.isEmpty()) {
                titleInput.error = getString(R.string.error_empty_title)
                titleField.requestFocus()
                return@setOnClickListener
            }
            val task = Task(
                id = taskId,
                title = title,
                description = descriptionField.text.toString().trim(),
                date = date.toString(),
                time = time?.toString(),
                isDone = doneField.isChecked
            )
            if (taskId == 0) viewModel.addTask(task) else viewModel.updateTask(task)
        }
        val backButton = findViewById<Button>(R.id.btnBack)
        backButton.setOnClickListener { finish() }
        val blockBackWhileSaving = onBackPressedDispatcher.addCallback(this, enabled = false) {}
        viewModel.saveState.observe(this) { state ->
            val saving = state == TaskViewModel.SaveState.SAVING
            blockBackWhileSaving.isEnabled = saving
            saveButton.isEnabled = !saving
            backButton.isEnabled = !saving
            when (state) {
                TaskViewModel.SaveState.SAVED -> {
                    Toast.makeText(this, R.string.task_saved, Toast.LENGTH_SHORT).show()
                    finish()
                }
                TaskViewModel.SaveState.FAILED -> {
                    Toast.makeText(this, R.string.save_failed, Toast.LENGTH_LONG).show()
                    viewModel.clearSaveError()
                }
                else -> Unit
            }
        }
    }

    override fun onResume() {
        super.onResume()
        showReminderState()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Поля текста и флажок Android восстанавливает по id. Дату и время храним отдельно.
        outState.putString(KEY_DATE, date.toString())
        outState.putString(KEY_TIME, time?.toString())
        outState.putBoolean(KEY_DRAFT_READY, draftReady)
    }

    private fun showDateAndTime() {
        findViewById<Button>(R.id.btnDate).text = getString(R.string.label_date, DateUtils.toUi(date.toString()))
        findViewById<Button>(R.id.btnTime).text = time?.let { getString(R.string.label_time, it.toString()) }
            ?: getString(R.string.choose_time)
        findViewById<Button>(R.id.btnClearTime).isVisible = time != null
        showReminderState()
    }

    private fun showReminderState() {
        val hint = findViewById<TextView>(R.id.tvReminderHint)
        val settings = findViewById<Button>(R.id.btnReminderSettings)
        hint.isVisible = !doneField.isChecked
        settings.isVisible = false
        if (doneField.isChecked) return

        val selectedTime = time
        val message = when {
            selectedTime == null -> R.string.reminder_choose_time
            !date.atTime(selectedTime).atZone(ZoneId.systemDefault()).toInstant().isAfter(Instant.now()) -> R.string.reminder_time_passed
            !reminders.notificationsEnabled() -> {
                settings.isVisible = true
                settings.setText(R.string.reminder_notification_settings)
                settings.setOnClickListener {
                    startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                }
                R.string.reminder_notifications_off
            }
            Build.VERSION.SDK_INT in Build.VERSION_CODES.S..Build.VERSION_CODES.S_V2 &&
                    !reminders.canScheduleExact() -> {
                settings.isVisible = true
                settings.setText(R.string.reminder_exact_settings)
                settings.setOnClickListener {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.fromParts("package", packageName, null)))
                }
                R.string.reminder_inexact
            }
            else -> R.string.reminder_scheduled_on_save
        }
        hint.setText(message)
    }

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_DATE = "extra_date"
        private const val KEY_DATE = "selected_date"
        private const val KEY_TIME = "selected_time"
        private const val KEY_DRAFT_READY = "draft_ready"
    }
}
