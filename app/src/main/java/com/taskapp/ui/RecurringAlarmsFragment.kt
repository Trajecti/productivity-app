package com.taskapp.ui

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.taskapp.R
import com.taskapp.data.DayOfWeek
import com.taskapp.data.RecurrenceType
import com.taskapp.data.RecurringAlarm
import java.text.SimpleDateFormat
import java.util.*

class RecurringAlarmsFragment : Fragment() {

    private lateinit var recurringAlarmViewModel: RecurringAlarmViewModel
    private lateinit var recurringAlarmAdapter: RecurringAlarmAdapter
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val time24Format = SimpleDateFormat("HH:mm", Locale.getDefault())
    
    companion object {
        private const val TAG = "RecurringAlarmsFragment"
        
        fun newInstance(): RecurringAlarmsFragment {
            return RecurringAlarmsFragment()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_recurring_alarms, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recurringAlarmViewModel = ViewModelProvider(this)[RecurringAlarmViewModel::class.java]

        setupRecyclerView(view)
        setupFab(view)
        observeRecurringAlarms(view)
    }

    private fun setupRecyclerView(view: View) {
        recurringAlarmAdapter = RecurringAlarmAdapter(
            onToggleEnabled = { alarm, isEnabled ->
                recurringAlarmViewModel.updateRecurringAlarmEnabled(alarm.id, isEnabled)
            },
            onDeleteAlarm = { alarm ->
                showDeleteConfirmDialog(alarm)
            },
            onSnoozeAlarm = { alarm ->
                showSnoozeOptions(alarm)
            }
        )

        view.findViewById<RecyclerView>(R.id.recurringAlarmsRecyclerView).apply {
            adapter = recurringAlarmAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun setupFab(view: View) {
        view.findViewById<FloatingActionButton>(R.id.addRecurringAlarmFab).setOnClickListener {
            showAddRecurringAlarmDialog()
        }
    }

    private fun observeRecurringAlarms(view: View) {
        recurringAlarmViewModel.allRecurringAlarms.observe(viewLifecycleOwner) { alarms ->
            recurringAlarmAdapter.submitList(alarms)
            
            // Show empty state if no alarms
            val emptyView = view.findViewById<TextView>(R.id.emptyRecurringAlarmsText)
            if (alarms.isEmpty()) {
                emptyView.visibility = TextView.VISIBLE
            } else {
                emptyView.visibility = TextView.GONE
            }
        }
    }

    private fun showAddRecurringAlarmDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_recurring_alarm, null)
        val titleEditText = dialogView.findViewById<TextInputEditText>(R.id.recurringAlarmTitleEditText)
        val timeButton = dialogView.findViewById<Button>(R.id.recurringAlarmTimeButton)
        val selectedTimeText = dialogView.findViewById<TextView>(R.id.selectedRecurringTimeText)
        val recurrenceSpinner = dialogView.findViewById<Spinner>(R.id.recurrenceTypeSpinner)
        val daysContainer = dialogView.findViewById<LinearLayout>(R.id.daysOfWeekContainer)

        var selectedTime: String? = null
        val selectedDays = mutableSetOf<String>()

        // Set up recurrence type spinner
        val recurrenceTypes = RecurrenceType.values()
        val recurrenceAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, 
            recurrenceTypes.map { formatRecurrenceType(it) })
        recurrenceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        recurrenceSpinner.adapter = recurrenceAdapter

        // Set up time picker
        timeButton.setOnClickListener {
            showTimePicker { timeString ->
                selectedTime = timeString
                selectedTimeText.text = "Time: ${timeFormat.format(time24Format.parse(timeString)!!)}"
                selectedTimeText.visibility = TextView.VISIBLE
            }
        }

        // Set up days of week selection
        recurrenceSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val selectedRecurrence = recurrenceTypes[position]
                if (selectedRecurrence == RecurrenceType.WEEKLY) {
                    daysContainer.visibility = LinearLayout.VISIBLE
                    setupDaysOfWeekSelection(daysContainer, selectedDays)
                } else {
                    daysContainer.visibility = LinearLayout.GONE
                    selectedDays.clear()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Add Recurring Alarm")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val title = titleEditText.text.toString().trim()
                if (title.isNotEmpty() && selectedTime != null) {
                    val recurrenceType = recurrenceTypes[recurrenceSpinner.selectedItemPosition]
                    val daysOfWeekString = if (recurrenceType == RecurrenceType.WEEKLY) {
                        selectedDays.joinToString(",")
                    } else ""
                    
                    val recurringAlarm = RecurringAlarm(
                        title = title,
                        time = selectedTime!!,
                        recurrenceType = recurrenceType,
                        daysOfWeek = daysOfWeekString
                    )
                    
                    recurringAlarmViewModel.insertRecurringAlarm(recurringAlarm)
                } else {
                    Toast.makeText(requireContext(), "Please fill in all fields", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setupDaysOfWeekSelection(container: LinearLayout, selectedDays: MutableSet<String>) {
        container.removeAllViews()
        
        DayOfWeek.values().forEach { day ->
            val checkBox = CheckBox(requireContext()).apply {
                text = day.displayName
                setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        selectedDays.add(day.value)
                    } else {
                        selectedDays.remove(day.value)
                    }
                }
            }
            container.addView(checkBox)
        }
    }

    private fun showTimePicker(onTimeSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        TimePickerDialog(
            requireContext(),
            { _, hourOfDay, minute ->
                val timeString = String.format("%02d:%02d", hourOfDay, minute)
                onTimeSelected(timeString)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun showDeleteConfirmDialog(alarm: RecurringAlarm) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Recurring Alarm")
            .setMessage("Are you sure you want to delete '${alarm.title}'?")
            .setPositiveButton("Delete") { _, _ ->
                recurringAlarmViewModel.deleteRecurringAlarm(alarm)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showSnoozeOptions(alarm: RecurringAlarm) {
        val snoozeOptions = arrayOf("5 minutes", "10 minutes", "15 minutes", "30 minutes", "1 hour")
        val snoozeMinutes = arrayOf(5, 10, 15, 30, 60)

        AlertDialog.Builder(requireContext())
            .setTitle("Snooze '${alarm.title}'")
            .setItems(snoozeOptions) { _, which ->
                val minutes = snoozeMinutes[which]
                recurringAlarmViewModel.snoozeRecurringAlarm(alarm.id, minutes)
                Toast.makeText(requireContext(), "Alarm snoozed for $minutes minutes", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun formatRecurrenceType(type: RecurrenceType): String {
        return when (type) {
            RecurrenceType.DAILY -> "Daily"
            RecurrenceType.WEEKLY -> "Weekly (Select Days)"
            RecurrenceType.WEEKDAYS -> "Weekdays (Mon-Fri)"
            RecurrenceType.WEEKENDS -> "Weekends (Sat-Sun)"
        }
    }
}