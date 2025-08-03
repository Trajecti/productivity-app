package com.taskapp.alarms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.taskapp.data.DayOfWeek
import com.taskapp.data.RecurrenceType
import com.taskapp.data.RecurringAlarm
import java.text.SimpleDateFormat
import java.util.*

class RecurringAlarmScheduler(private val context: Context) {
    
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val time24Format = SimpleDateFormat("HH:mm", Locale.getDefault())
    
    companion object {
        private const val TAG = "RecurringAlarmScheduler"
        private const val RECURRING_ALARM_REQUEST_CODE_BASE = 10000
    }
    
    fun scheduleRecurringAlarm(alarmId: Long, recurringAlarm: RecurringAlarm) {
        Log.d(TAG, "Scheduling recurring alarm: ${recurringAlarm.title} (${recurringAlarm.time})")
        
        when (recurringAlarm.recurrenceType) {
            RecurrenceType.DAILY -> {
                scheduleDailyAlarm(alarmId, recurringAlarm)
            }
            RecurrenceType.WEEKDAYS -> {
                scheduleWeekdayAlarms(alarmId, recurringAlarm)
            }
            RecurrenceType.WEEKENDS -> {
                scheduleWeekendAlarms(alarmId, recurringAlarm)
            }
            RecurrenceType.WEEKLY -> {
                scheduleWeeklyAlarms(alarmId, recurringAlarm)
            }
        }
    }
    
    fun cancelRecurringAlarm(alarmId: Long) {
        Log.d(TAG, "Cancelling recurring alarm with ID: $alarmId")
        
        // Cancel all possible scheduled alarms for this recurring alarm
        // We cancel for all days of the week since we don't know which were scheduled
        for (dayOffset in 0..6) {
            val requestCode = (RECURRING_ALARM_REQUEST_CODE_BASE + alarmId * 10 + dayOffset).toInt()
            val intent = Intent(context, RecurringAlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
            Log.d(TAG, "Cancelled alarm with request code: $requestCode")
        }
    }
    
    private fun scheduleDailyAlarm(alarmId: Long, recurringAlarm: RecurringAlarm) {
        val nextAlarmTime = getNextAlarmTime(recurringAlarm.time)
        scheduleAlarm(alarmId, 0, nextAlarmTime, recurringAlarm, AlarmManager.INTERVAL_DAY)
    }
    
    private fun scheduleWeekdayAlarms(alarmId: Long, recurringAlarm: RecurringAlarm) {
        val weekdays = listOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, 
            Calendar.THURSDAY, Calendar.FRIDAY
        )
        
        weekdays.forEachIndexed { index, dayOfWeek ->
            val nextAlarmTime = getNextAlarmTimeForDay(recurringAlarm.time, dayOfWeek)
            scheduleAlarm(alarmId, index, nextAlarmTime, recurringAlarm, AlarmManager.INTERVAL_DAY * 7)
        }
    }
    
    private fun scheduleWeekendAlarms(alarmId: Long, recurringAlarm: RecurringAlarm) {
        val weekends = listOf(Calendar.SATURDAY, Calendar.SUNDAY)
        
        weekends.forEachIndexed { index, dayOfWeek ->
            val nextAlarmTime = getNextAlarmTimeForDay(recurringAlarm.time, dayOfWeek)
            scheduleAlarm(alarmId, index, nextAlarmTime, recurringAlarm, AlarmManager.INTERVAL_DAY * 7)
        }
    }
    
    private fun scheduleWeeklyAlarms(alarmId: Long, recurringAlarm: RecurringAlarm) {
        if (recurringAlarm.daysOfWeek.isEmpty()) return
        
        val selectedDays = recurringAlarm.daysOfWeek.split(",").mapNotNull { dayValue ->
            DayOfWeek.values().find { it.value == dayValue }
        }.map { dayOfWeek ->
            when (dayOfWeek) {
                DayOfWeek.MONDAY -> Calendar.MONDAY
                DayOfWeek.TUESDAY -> Calendar.TUESDAY
                DayOfWeek.WEDNESDAY -> Calendar.WEDNESDAY
                DayOfWeek.THURSDAY -> Calendar.THURSDAY
                DayOfWeek.FRIDAY -> Calendar.FRIDAY
                DayOfWeek.SATURDAY -> Calendar.SATURDAY
                DayOfWeek.SUNDAY -> Calendar.SUNDAY
            }
        }
        
        selectedDays.forEachIndexed { index, dayOfWeek ->
            val nextAlarmTime = getNextAlarmTimeForDay(recurringAlarm.time, dayOfWeek)
            scheduleAlarm(alarmId, index, nextAlarmTime, recurringAlarm, AlarmManager.INTERVAL_DAY * 7)
        }
    }
    
    private fun scheduleAlarm(
        alarmId: Long, 
        dayOffset: Int, 
        triggerTime: Long, 
        recurringAlarm: RecurringAlarm,
        repeatInterval: Long
    ) {
        val requestCode = (RECURRING_ALARM_REQUEST_CODE_BASE + alarmId * 10 + dayOffset).toInt()
        
        val intent = Intent(context, RecurringAlarmReceiver::class.java).apply {
            putExtra("recurring_alarm_id", alarmId)
            putExtra("recurring_alarm_title", recurringAlarm.title)
            putExtra("recurring_alarm_time", recurringAlarm.time)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            }
            
            val calendar = Calendar.getInstance().apply { timeInMillis = triggerTime }
            Log.d(TAG, "Scheduled recurring alarm '${recurringAlarm.title}' for ${calendar.time} (request code: $requestCode)")
            
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to schedule exact alarm - permission denied", e)
        }
    }
    
    private fun getNextAlarmTime(timeString: String): Long {
        val currentTime = Calendar.getInstance()
        val alarmTime = Calendar.getInstance()
        
        try {
            val parsedTime = time24Format.parse(timeString)!!
            val timeCalendar = Calendar.getInstance().apply { time = parsedTime }
            
            alarmTime.apply {
                set(Calendar.HOUR_OF_DAY, timeCalendar.get(Calendar.HOUR_OF_DAY))
                set(Calendar.MINUTE, timeCalendar.get(Calendar.MINUTE))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            
            // If the time has passed today, schedule for tomorrow
            if (alarmTime.timeInMillis <= currentTime.timeInMillis) {
                alarmTime.add(Calendar.DAY_OF_MONTH, 1)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing time: $timeString", e)
            // Default to current time + 1 minute if parsing fails
            alarmTime.timeInMillis = currentTime.timeInMillis + 60000
        }
        
        return alarmTime.timeInMillis
    }
    
    private fun getNextAlarmTimeForDay(timeString: String, targetDayOfWeek: Int): Long {
        val currentTime = Calendar.getInstance()
        val alarmTime = Calendar.getInstance()
        
        try {
            val parsedTime = time24Format.parse(timeString)!!
            val timeCalendar = Calendar.getInstance().apply { time = parsedTime }
            
            alarmTime.apply {
                set(Calendar.HOUR_OF_DAY, timeCalendar.get(Calendar.HOUR_OF_DAY))
                set(Calendar.MINUTE, timeCalendar.get(Calendar.MINUTE))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            
            // Calculate days until target day
            val currentDayOfWeek = currentTime.get(Calendar.DAY_OF_WEEK)
            var daysUntilTarget = targetDayOfWeek - currentDayOfWeek
            
            if (daysUntilTarget < 0) {
                daysUntilTarget += 7
            } else if (daysUntilTarget == 0 && alarmTime.timeInMillis <= currentTime.timeInMillis) {
                // If it's the same day but time has passed, schedule for next week
                daysUntilTarget = 7
            }
            
            alarmTime.add(Calendar.DAY_OF_MONTH, daysUntilTarget)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing time for day: $timeString", e)
            // Default to current time + 1 minute if parsing fails
            alarmTime.timeInMillis = currentTime.timeInMillis + 60000
        }
        
        return alarmTime.timeInMillis
    }
    
    fun snoozeRecurringAlarm(alarmId: Long, recurringAlarm: RecurringAlarm, minutes: Int) {
        Log.d(TAG, "Snoozing recurring alarm: ${recurringAlarm.title} for $minutes minutes")
        
        val snoozeTime = Calendar.getInstance().apply {
            add(Calendar.MINUTE, minutes)
        }
        
        // Schedule a one-time alarm for the snooze
        val requestCode = (RECURRING_ALARM_REQUEST_CODE_BASE + alarmId * 10 + 999).toInt() // Special code for snooze
        
        val intent = Intent(context, RecurringAlarmReceiver::class.java).apply {
            putExtra("recurring_alarm_id", alarmId)
            putExtra("recurring_alarm_title", "${recurringAlarm.title} (Snoozed)")
            putExtra("recurring_alarm_time", recurringAlarm.time)
            putExtra("is_snooze", true)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    snoozeTime.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    snoozeTime.timeInMillis,
                    pendingIntent
                )
            }
            
            Log.d(TAG, "Snoozed recurring alarm '${recurringAlarm.title}' until ${snoozeTime.time}")
            
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to schedule snooze alarm - permission denied", e)
        }
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }
}