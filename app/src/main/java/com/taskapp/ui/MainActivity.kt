package com.taskapp.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.taskapp.R
import com.taskapp.alarms.AlarmScheduler
import com.taskapp.alarms.AlarmSoundManager
import com.taskapp.data.Priority
import com.taskapp.data.Task
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var taskViewModel: TaskViewModel
    private lateinit var taskAdapter: TaskAdapter
    private lateinit var alarmScheduler: AlarmScheduler
    private lateinit var alarmSoundManager: AlarmSoundManager
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
    
    companion object {
        private const val NOTIFICATION_PERMISSION_REQUEST = 1001
        private const val TAG = "MainActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        taskViewModel = ViewModelProvider(this)[TaskViewModel::class.java]
        alarmScheduler = AlarmScheduler(this)
        alarmSoundManager = AlarmSoundManager(this)

        setupRecyclerView()
        setupFab()
        setupTestButton()
        setupRecurringAlarmsButton()
        observeTasks()
        checkPermissions()
    }

    private fun setupRecyclerView() {
        taskAdapter = TaskAdapter { task, isCompleted ->
            taskViewModel.updateTaskCompletion(task.id, isCompleted)
        }

        findViewById<RecyclerView>(R.id.recyclerView).apply {
            adapter = taskAdapter
            layoutManager = LinearLayoutManager(this@MainActivity)
        }
    }

    private fun setupFab() {
        findViewById<FloatingActionButton>(R.id.fab).setOnClickListener {
            showAddTaskDialog()
        }
    }

    private fun setupTestButton() {
        findViewById<Button>(R.id.testAlarmButton).setOnClickListener {
            Log.d(TAG, "Test alarm button pressed")
            
            // Show audio settings
            val audioInfo = alarmSoundManager.checkAudioSettings()
            Toast.makeText(this, "Testing alarm sound...\\n$audioInfo", Toast.LENGTH_LONG).show()
            
            // Test alarm sound
            alarmSoundManager.playAlarmSound()
            
            // Stop after 5 seconds for testing
            Handler(Looper.getMainLooper()).postDelayed({
                alarmSoundManager.stopAlarmSound()
                Toast.makeText(this, "Test alarm stopped", Toast.LENGTH_SHORT).show()
            }, 5000)
        }
    }

    private fun setupRecurringAlarmsButton() {
        findViewById<Button>(R.id.recurringAlarmsButton).setOnClickListener {
            val intent = Intent(this, RecurringAlarmsActivity::class.java)
            startActivity(intent)
        }
    }

    private fun observeTasks() {
        taskViewModel.allTasks.observe(this) { tasks ->
            taskAdapter.submitList(tasks)
        }
    }

    private fun showAddTaskDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_task, null)
        val titleEditText = dialogView.findViewById<TextInputEditText>(R.id.titleEditText)
        val dueDateButton = dialogView.findViewById<Button>(R.id.dueDateButton)
        val selectedDateText = dialogView.findViewById<TextView>(R.id.selectedDateText)
        val alarmTimeButton = dialogView.findViewById<Button>(R.id.alarmTimeButton)
        val selectedAlarmText = dialogView.findViewById<TextView>(R.id.selectedAlarmText)
        val priorityRadioGroup = dialogView.findViewById<RadioGroup>(R.id.priorityRadioGroup)

        var selectedDate: Date? = null
        var selectedAlarmTime: Date? = null

        dueDateButton.setOnClickListener {
            showDatePicker { date ->
                selectedDate = date
                selectedDateText.text = "Due: ${dateFormat.format(date)}"
                selectedDateText.visibility = TextView.VISIBLE
            }
        }

        alarmTimeButton.setOnClickListener {
            showDateTimePicker { dateTime ->
                selectedAlarmTime = dateTime
                selectedAlarmText.text = "Alarm: ${dateTimeFormat.format(dateTime)}"
                selectedAlarmText.visibility = TextView.VISIBLE
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Add Task")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val title = titleEditText.text.toString().trim()
                if (title.isNotEmpty()) {
                    val priority = when (priorityRadioGroup.checkedRadioButtonId) {
                        R.id.lowPriorityRadio -> Priority.LOW
                        R.id.highPriorityRadio -> Priority.HIGH
                        else -> Priority.MEDIUM
                    }
                    
                    val task = Task(
                        title = title,
                        dueDate = selectedDate,
                        alarmTime = selectedAlarmTime,
                        priority = priority
                    )
                    
                    // Debug logging
                    selectedAlarmTime?.let { alarmTime ->
                        Log.d(TAG, "Setting alarm for task '$title' at ${dateTimeFormat.format(alarmTime)}")
                        val currentTime = Date()
                        val timeDiff = alarmTime.time - currentTime.time
                        Log.d(TAG, "Alarm will trigger in ${timeDiff / 1000} seconds")
                        
                        if (alarmTime.before(currentTime)) {
                            Toast.makeText(this@MainActivity, "⚠️ Alarm time is in the past!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(this@MainActivity, "✅ Alarm set for ${dateTimeFormat.format(alarmTime)}", Toast.LENGTH_SHORT).show()
                        }
                    }
                    
                    taskViewModel.insertTask(task)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDatePicker(onDateSelected: (Date) -> Unit) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth)
                onDateSelected(calendar.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showDateTimePicker(onDateTimeSelected: (Date) -> Unit) {
        val calendar = Calendar.getInstance()
        
        // First show date picker
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth)
                
                // Then show time picker
                TimePickerDialog(
                    this,
                    { _, hourOfDay, minute ->
                        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        calendar.set(Calendar.MINUTE, minute)
                        calendar.set(Calendar.SECOND, 0)
                        onDateTimeSelected(calendar.time)
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    false
                ).show()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun checkPermissions() {
        // Check notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) 
                != PackageManager.PERMISSION_GRANTED) {
                
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NOTIFICATION_PERMISSION_REQUEST
                )
            }
        }
        
        // Check exact alarm permission (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmScheduler.canScheduleExactAlarms()) {
                Toast.makeText(this, "⚠️ Exact alarm permission needed for precise alarms", Toast.LENGTH_LONG).show()
                Log.w(TAG, "Exact alarm permission not granted")
            } else {
                Log.d(TAG, "Exact alarm permission granted")
            }
        }
        
        Log.d(TAG, "Permissions checked - Notifications: ${hasNotificationPermission()}")
    }
    
    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Permission not required on older versions
        }
    }
    
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        when (requestCode) {
            NOTIFICATION_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "✅ Notification permission granted", Toast.LENGTH_SHORT).show()
                    Log.d(TAG, "Notification permission granted")
                } else {
                    Toast.makeText(this, "❌ Notification permission denied - alarms won't show", Toast.LENGTH_LONG).show()
                    Log.w(TAG, "Notification permission denied")
                }
            }
        }
    }
}