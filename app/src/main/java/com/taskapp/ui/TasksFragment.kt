package com.taskapp.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.taskapp.R
import com.taskapp.alarms.AlarmSoundManager
import com.taskapp.data.Priority
import com.taskapp.data.Task
import java.text.SimpleDateFormat
import java.util.*

class TasksFragment : Fragment() {

    private lateinit var taskViewModel: TaskViewModel
    private lateinit var taskAdapter: TaskAdapter
    private lateinit var alarmSoundManager: AlarmSoundManager
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
    
    companion object {
        private const val TAG = "TasksFragment"
        
        fun newInstance(): TasksFragment {
            return TasksFragment()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_tasks, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        taskViewModel = ViewModelProvider(this)[TaskViewModel::class.java]
        alarmSoundManager = AlarmSoundManager(requireContext())

        setupRecyclerView(view)
        setupFab(view)
        observeTasks()
    }

    private fun setupRecyclerView(view: View) {
        taskAdapter = TaskAdapter { task, isCompleted ->
            taskViewModel.updateTaskCompletion(task.id, isCompleted)
        }

        view.findViewById<RecyclerView>(R.id.recyclerView).apply {
            adapter = taskAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun setupFab(view: View) {
        view.findViewById<FloatingActionButton>(R.id.fab).setOnClickListener {
            showAddTaskDialog()
        }
    }

    private fun observeTasks() {
        taskViewModel.allTasks.observe(viewLifecycleOwner) { tasks ->
            taskAdapter.submitList(tasks)
        }
    }

    private fun showAddTaskDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_task, null)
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

        AlertDialog.Builder(requireContext())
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
                            Toast.makeText(requireContext(), "⚠️ Alarm time is in the past!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(requireContext(), "✅ Alarm set for ${dateTimeFormat.format(alarmTime)}", Toast.LENGTH_SHORT).show()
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
            requireContext(),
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
            requireContext(),
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth)
                
                // Then show time picker
                TimePickerDialog(
                    requireContext(),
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

    fun testAlarmSound() {
        Log.d(TAG, "Test alarm sound requested")
        
        // Show audio settings
        val audioInfo = alarmSoundManager.checkAudioSettings()
        Toast.makeText(requireContext(), "Testing alarm sound...\\n$audioInfo", Toast.LENGTH_LONG).show()
        
        // Test alarm sound
        alarmSoundManager.playAlarmSound()
        
        // Stop after 5 seconds for testing
        Handler(Looper.getMainLooper()).postDelayed({
            alarmSoundManager.stopAlarmSound()
            Toast.makeText(requireContext(), "Test alarm stopped", Toast.LENGTH_SHORT).show()
        }, 5000)
    }
}