package com.taskapp.ui

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.taskapp.R
import com.taskapp.data.Priority
import com.taskapp.data.Task
import java.text.SimpleDateFormat
import java.util.*

class TaskAdapter(
    private val onTaskCompletionChanged: (Task, Boolean) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(TaskDiffCallback()) {

    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val checkBox: CheckBox = itemView.findViewById(R.id.checkBox)
        private val titleText: TextView = itemView.findViewById(R.id.titleText)
        private val dueDateText: TextView = itemView.findViewById(R.id.dueDateText)
        private val priorityText: TextView = itemView.findViewById(R.id.priorityText)
        private val alarmIcon: ImageView = itemView.findViewById(R.id.alarmIcon)

        fun bind(task: Task) {
            titleText.text = task.title
            checkBox.isChecked = task.isCompleted

            // Format due date
            dueDateText.text = when {
                task.dueDate == null -> "No due date"
                else -> {
                    val today = Calendar.getInstance()
                    val taskDate = Calendar.getInstance().apply { time = task.dueDate }
                    
                    when {
                        isSameDay(today, taskDate) -> "Due today"
                        isYesterday(today, taskDate) -> "Overdue"
                        isTomorrow(today, taskDate) -> "Due tomorrow"
                        taskDate.before(today) -> "Overdue - ${dateFormat.format(task.dueDate)}"
                        else -> "Due ${dateFormat.format(task.dueDate)}"
                    }
                }
            }

            // Set priority badge
            priorityText.text = task.priority.displayName
            val priorityColor = when (task.priority) {
                Priority.HIGH -> ContextCompat.getColor(itemView.context, R.color.priority_high)
                Priority.MEDIUM -> ContextCompat.getColor(itemView.context, R.color.priority_medium)
                Priority.LOW -> ContextCompat.getColor(itemView.context, R.color.priority_low)
            }
            priorityText.background.setTint(priorityColor)

            // Show alarm icon if task has alarm
            if (task.alarmTime != null && !task.isCompleted) {
                alarmIcon.visibility = View.VISIBLE
                val currentTime = Date()
                if (task.alarmTime.before(currentTime)) {
                    // Alarm has passed - show in red
                    alarmIcon.setColorFilter(ContextCompat.getColor(itemView.context, R.color.priority_high))
                } else {
                    // Future alarm - show in normal color
                    alarmIcon.setColorFilter(ContextCompat.getColor(itemView.context, android.R.color.darker_gray))
                }
            } else {
                alarmIcon.visibility = View.GONE
            }

            // Style completed tasks
            if (task.isCompleted) {
                titleText.paintFlags = titleText.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                titleText.alpha = 0.6f
                dueDateText.alpha = 0.6f
                priorityText.alpha = 0.6f
                alarmIcon.alpha = 0.6f
            } else {
                titleText.paintFlags = titleText.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                titleText.alpha = 1.0f
                dueDateText.alpha = 1.0f
                priorityText.alpha = 1.0f
                alarmIcon.alpha = 1.0f
            }

            checkBox.setOnCheckedChangeListener { _, isChecked ->
                onTaskCompletionChanged(task, isChecked)
            }
        }

        private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
            return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                   cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
        }

        private fun isYesterday(today: Calendar, taskDate: Calendar): Boolean {
            val yesterday = Calendar.getInstance().apply {
                time = today.time
                add(Calendar.DAY_OF_YEAR, -1)
            }
            return isSameDay(yesterday, taskDate)
        }

        private fun isTomorrow(today: Calendar, taskDate: Calendar): Boolean {
            val tomorrow = Calendar.getInstance().apply {
                time = today.time
                add(Calendar.DAY_OF_YEAR, 1)
            }
            return isSameDay(tomorrow, taskDate)
        }
    }

    class TaskDiffCallback : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Task, newItem: Task): Boolean {
            return oldItem == newItem
        }
    }
}