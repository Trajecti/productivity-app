package com.taskapp.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.taskapp.data.TaskDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*

class TaskNotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val database = TaskDatabase.getDatabase(applicationContext)
            val taskDao = database.taskDao()
            
            // Get today's date range
            val startOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.time
            
            val endOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.time

            // This is a simplified version - in a real app you'd want a more sophisticated query
            val allTasks = taskDao.getActiveTasks().value ?: emptyList()
            val dueTasks = allTasks.filter { task ->
                task.dueDate != null && 
                !task.isCompleted &&
                task.dueDate >= startOfDay && 
                task.dueDate <= endOfDay
            }

            if (dueTasks.isNotEmpty()) {
                val notificationHelper = NotificationHelper(applicationContext)
                if (dueTasks.size == 1) {
                    notificationHelper.showTaskDueNotification(dueTasks.first().title)
                } else {
                    notificationHelper.showTaskDueNotification("", dueTasks.size)
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }
}