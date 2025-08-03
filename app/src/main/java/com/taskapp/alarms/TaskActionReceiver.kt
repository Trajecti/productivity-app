package com.taskapp.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.taskapp.data.TaskDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.*

class TaskActionReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "TaskActionReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("task_id", -1)
        if (taskId == -1L) {
            Log.e(TAG, "Invalid task ID received: $taskId")
            return
        }

        Log.d(TAG, "TaskActionReceiver: Received action: ${intent.action} for task $taskId")

        // FIRST: Stop any active alarm sound immediately
        Log.d(TAG, "TaskActionReceiver: Attempting to stop active alarm sound...")
        AlarmSoundManager.stopAnyActiveAlarm(context)
        Log.d(TAG, "TaskActionReceiver: stopAnyActiveAlarm(context) called")

        when (intent.action) {
            "COMPLETE_TASK" -> {
                Log.d(TAG, "Completing task $taskId")
                completeTask(context, taskId)
                dismissNotification(context, taskId)
            }
            "SNOOZE_TASK" -> {
                val taskTitle = intent.getStringExtra("task_title") ?: "Task"
                Log.d(TAG, "Snoozing task $taskId for 10 minutes")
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