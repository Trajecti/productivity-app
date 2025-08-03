package com.taskapp.alarms

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.taskapp.R
import com.taskapp.ui.MainActivityDrawer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class RecurringAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val RECURRING_ALARM_NOTIFICATION_ID = 3001
        private const val TAG = "RecurringAlarmReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val recurringAlarmId = intent.getLongExtra("recurring_alarm_id", -1)
        val recurringAlarmTitle = intent.getStringExtra("recurring_alarm_title") ?: "Recurring Reminder"
        val recurringAlarmTime = intent.getStringExtra("recurring_alarm_time") ?: ""
        
        Log.d(TAG, "Recurring alarm received for ID $recurringAlarmId: '$recurringAlarmTitle' at $recurringAlarmTime")

        // Play alarm sound and show notification
        val soundManager = AlarmSoundManager(context)
        soundManager.playAlarmSound()
        
        // Show notification
        showRecurringAlarmNotification(context, recurringAlarmId, recurringAlarmTitle)
        
        // Reschedule the alarm for the next occurrence
        rescheduleRecurringAlarm(context, recurringAlarmId)
        
        Log.d(TAG, "Recurring alarm triggered and rescheduled for ID $recurringAlarmId")
    }

    private fun showRecurringAlarmNotification(context: Context, alarmId: Long, alarmTitle: String) {
        // Intent to open main activity with recurring alarms
        val intent = Intent(context, MainActivityDrawer::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("open_recurring_alarms", true)
        }

        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Dismiss action
        val dismissIntent = Intent(context, RecurringAlarmActionReceiver::class.java).apply {
            action = "DISMISS_RECURRING_ALARM"
            putExtra("recurring_alarm_id", alarmId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.toInt() + 3000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

        val builder = NotificationCompat.Builder(context, AlarmReceiver.ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("🔔 Recurring Alarm")
            .setContentText(alarmTitle)
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("🔔 Recurring Reminder: $alarmTitle\n\nTriggered at $currentTime\n\nTap to manage recurring alarms."))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(null) // Sound handled by AlarmSoundManager
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
            .setAutoCancel(false)
            .setOngoing(false)
            .setFullScreenIntent(pendingIntent, true)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_notification, "✓ Dismiss", dismissPendingIntent)

        with(NotificationManagerCompat.from(context)) {
            notify(RECURRING_ALARM_NOTIFICATION_ID + alarmId.toInt(), builder.build())
        }
    }

    private fun rescheduleRecurringAlarm(context: Context, alarmId: Long) {
        // This is handled by the RecurringAlarmScheduler when it sets up repeating alarms
        // For exact scheduling, we would need to query the database and reschedule
        // For now, we rely on the weekly/daily intervals set in the scheduler
        Log.d(TAG, "Recurring alarm will be automatically rescheduled by system")
    }
}