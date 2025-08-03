package com.taskapp.alarms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import java.util.Date

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    
    companion object {
        private const val TAG = "AlarmScheduler"
    }

    fun scheduleAlarm(taskId: Long, alarmTime: Date, taskTitle: String) {
        Log.d(TAG, "Scheduling alarm for task $taskId: '$taskTitle' at $alarmTime")
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("task_id", taskId)
            putExtra("task_title", taskTitle)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (canScheduleExactAlarms()) {
                    Log.d(TAG, "Using exact alarm for task $taskId")
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        alarmTime.time,
                        pendingIntent
                    )
                } else {
                    Log.w(TAG, "Exact alarm permission not available, using approximate alarm for task $taskId")
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        alarmTime.time,
                        pendingIntent
                    )
                }
            } else {
                Log.d(TAG, "Using setExact for task $taskId (pre-M)")
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    alarmTime.time,
                    pendingIntent
                )
            }
            Log.d(TAG, "Alarm scheduled successfully for task $taskId")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException scheduling alarm for task $taskId", e)
            // Handle case where exact alarm permission is not granted
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                alarmTime.time,
                pendingIntent
            )
            Log.d(TAG, "Fallback to approximate alarm for task $taskId")
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error scheduling alarm for task $taskId", e)
        }
    }

    fun cancelAlarm(taskId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canScheduleExactAlarms()) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
            context.startActivity(intent)
        }
    }
}