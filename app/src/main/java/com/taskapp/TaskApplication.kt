package com.taskapp

import android.app.Application
import androidx.work.*
import com.taskapp.notifications.TaskNotificationWorker
import java.util.concurrent.TimeUnit

class TaskApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        scheduleTaskNotifications()
    }

    private fun scheduleTaskNotifications() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build()

        val notificationWork = PeriodicWorkRequestBuilder<TaskNotificationWorker>(
            1, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "task_notifications",
            ExistingPeriodicWorkPolicy.KEEP,
            notificationWork
        )
    }
}