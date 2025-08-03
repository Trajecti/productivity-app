package com.taskapp.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.taskapp.data.TaskDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.*

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || 
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            
            restoreAlarms(context)
        }
    }

    private fun restoreAlarms(context: Context) {
        val database = TaskDatabase.getDatabase(context)
        val alarmScheduler = AlarmScheduler(context)
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Get all tasks with alarms that are not completed and in the future
                val currentTime = Date()
                val allTasks = database.taskDao().getAllTasks().value ?: emptyList()
                
                val tasksWithFutureAlarms = allTasks.filter { task ->
                    !task.isCompleted && 
                    task.alarmTime != null && 
                    task.alarmTime.after(currentTime)
                }

                // Reschedule all future alarms
                tasksWithFutureAlarms.forEach { task ->
                    task.alarmTime?.let { alarmTime ->
                        alarmScheduler.scheduleAlarm(task.id, alarmTime, task.title)
                    }
                }
            } catch (e: Exception) {
                // Handle any errors during alarm restoration
                e.printStackTrace()
            }
        }
    }
}