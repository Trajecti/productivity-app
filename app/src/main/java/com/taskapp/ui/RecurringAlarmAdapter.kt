package com.taskapp.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.Switch
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.taskapp.R
import com.taskapp.data.DayOfWeek
import com.taskapp.data.RecurrenceType
import com.taskapp.data.RecurringAlarm
import java.text.SimpleDateFormat
import java.util.*

class RecurringAlarmAdapter(
    private val onToggleEnabled: (RecurringAlarm, Boolean) -> Unit,
    private val onDeleteAlarm: (RecurringAlarm) -> Unit,
    private val onSnoozeAlarm: ((RecurringAlarm) -> Unit)? = null
) : ListAdapter<RecurringAlarm, RecurringAlarmAdapter.RecurringAlarmViewHolder>(RecurringAlarmDiffCallback()) {

    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val time24Format = SimpleDateFormat("HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecurringAlarmViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_recurring_alarm, parent, false)
        return RecurringAlarmViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecurringAlarmViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class RecurringAlarmViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.recurringAlarmTitle)
        private val timeTextView: TextView = itemView.findViewById(R.id.recurringAlarmTime)
        private val recurrenceTextView: TextView = itemView.findViewById(R.id.recurringAlarmRecurrence)
        private val enabledSwitch: Switch = itemView.findViewById(R.id.recurringAlarmSwitch)
        private val snoozeButton: ImageButton = itemView.findViewById(R.id.snoozeRecurringAlarmButton)
        private val deleteButton: ImageButton = itemView.findViewById(R.id.deleteRecurringAlarmButton)

        fun bind(recurringAlarm: RecurringAlarm) {
            titleTextView.text = recurringAlarm.title
            
            // Format and display time
            try {
                val time = time24Format.parse(recurringAlarm.time)
                timeTextView.text = time?.let { timeFormat.format(it) } ?: recurringAlarm.time
            } catch (e: Exception) {
                timeTextView.text = recurringAlarm.time
            }
            
            // Display recurrence info
            recurrenceTextView.text = formatRecurrenceInfo(recurringAlarm)
            
            // Set enabled state
            enabledSwitch.isChecked = recurringAlarm.isEnabled
            enabledSwitch.setOnCheckedChangeListener { _, isChecked ->
                onToggleEnabled(recurringAlarm, isChecked)
            }
            
            // Snooze button
            snoozeButton.setOnClickListener {
                onSnoozeAlarm?.invoke(recurringAlarm)
            }
            snoozeButton.visibility = if (onSnoozeAlarm != null) View.VISIBLE else View.GONE
            
            // Delete button
            deleteButton.setOnClickListener {
                onDeleteAlarm(recurringAlarm)
            }
            
            // Apply visual state based on enabled/disabled
            val alpha = if (recurringAlarm.isEnabled) 1.0f else 0.5f
            titleTextView.alpha = alpha
            timeTextView.alpha = alpha
            recurrenceTextView.alpha = alpha
        }

        private fun formatRecurrenceInfo(alarm: RecurringAlarm): String {
            return when (alarm.recurrenceType) {
                RecurrenceType.DAILY -> "Daily"
                RecurrenceType.WEEKDAYS -> "Weekdays (Mon-Fri)"
                RecurrenceType.WEEKENDS -> "Weekends (Sat-Sun)"
                RecurrenceType.WEEKLY -> {
                    if (alarm.daysOfWeek.isNotEmpty()) {
                        val days = alarm.daysOfWeek.split(",").mapNotNull { dayValue ->
                            DayOfWeek.values().find { it.value == dayValue }?.displayName?.take(3)
                        }
                        "Weekly: ${days.joinToString(", ")}"
                    } else {
                        "Weekly"
                    }
                }
            }
        }
    }

    class RecurringAlarmDiffCallback : DiffUtil.ItemCallback<RecurringAlarm>() {
        override fun areItemsTheSame(oldItem: RecurringAlarm, newItem: RecurringAlarm): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: RecurringAlarm, newItem: RecurringAlarm): Boolean {
            return oldItem == newItem
        }
    }
}