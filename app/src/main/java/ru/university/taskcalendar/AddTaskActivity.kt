package ru.university.taskcalendar

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider

class AddTaskActivity : AppCompatActivity() {

    private lateinit var viewModel: TaskViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_task)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        viewModel = ViewModelProvider(this)[TaskViewModel::class.java]

        val etTitle = findViewById<EditText>(R.id.etTitle)
        val etDescription = findViewById<EditText>(R.id.etDescription)
        val etDate = findViewById<EditText>(R.id.etDate)
        val btnSave = findViewById<Button>(R.id.btnSave)

        // Подставляем сегодняшнюю дату только при первом открытии,
        // чтобы после поворота экрана не затереть то, что ввёл пользователь
        if (savedInstanceState == null) {
            etDate.setText(DateUtils.todayUi())
        }

        btnSave.setOnClickListener {
            val title = etTitle.text.toString().trim()
            val dbDate = DateUtils.toDb(etDate.text.toString())

            if (title.isEmpty()) {
                etTitle.error = getString(R.string.error_empty_title)
                return@setOnClickListener
            }
            if (dbDate == null) {
                etDate.error = getString(R.string.error_bad_date)
                return@setOnClickListener
            }

            val task = Task(
                title = title,
                description = etDescription.text.toString().trim(),
                date = dbDate
            )

            btnSave.isEnabled = false
            // Закрываем экран только ПОСЛЕ того, как задача записана в базу
            viewModel.addTask(task) {
                Toast.makeText(applicationContext, R.string.task_saved, Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
    }
}