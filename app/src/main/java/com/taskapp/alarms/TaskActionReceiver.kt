package com.taskapp.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.taskapp.data.TaskDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.*

class TaskActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("task_id", -1)
        if (taskId == -1L) return

        when (intent.action) {
            "COMPLETE_TASK" -> {
                completeTask(context, taskId)
                dismissNotification(context, taskId)
            }
            "SNOOZE_TASK" -> {
                val taskTitle = intent.getStringExtra("task_title") ?: "Task"
                snoozeTask(context, taskId, taskTitle)
                dismissNotification(context, taskId)
            }
        }
    }

    private fun completeTask(context: Context, taskId: Long) {
        val database = TaskDatabase.getDatabase(context)
        CoroutineScope(Dispatchers.IO).launch {
            database.taskDao().updateTaskCompletion(taskId, true)
        }
    }

    private fun snoozeTask(context: Context, taskId: Long, taskTitle: String) {
        val snoozeTime = Calendar.getInstance().apply {
            add(Calendar.MINUTE, 10) // Snooze for 10 minutes
        }.time

        val alarmScheduler = AlarmScheduler(context)
        alarmScheduler.scheduleAlarm(taskId, snoozeTime, taskTitle)
    }

    private fun dismissNotification(context: Context, taskId: Long) {
        with(NotificationManagerCompat.from(context)) {
            cancel(AlarmReceiver.ALARM_NOTIFICATION_ID + taskId.toInt())
        }
    }
}