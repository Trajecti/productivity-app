package com.taskapp.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationManagerCompat

class RecurringAlarmActionReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "RecurringAlarmActionReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra("recurring_alarm_id", -1)
        if (alarmId == -1L) {
            Log.e(TAG, "Invalid recurring alarm ID received: $alarmId")
            return
        }

        Log.d(TAG, "RecurringAlarmActionReceiver: Received action: ${intent.action} for alarm $alarmId")

        // FIRST: Stop any active alarm sound immediately
        Log.d(TAG, "RecurringAlarmActionReceiver: Attempting to stop active alarm sound...")
        AlarmSoundManager.stopAnyActiveAlarm(context)
        Log.d(TAG, "RecurringAlarmActionReceiver: stopAnyActiveAlarm(context) called")

        when (intent.action) {
            "DISMISS_RECURRING_ALARM" -> {
                Log.d(TAG, "Dismissing recurring alarm $alarmId")
                dismissNotification(context, alarmId)
            }
        }
    }

    private fun dismissNotification(context: Context, alarmId: Long) {
        with(NotificationManagerCompat.from(context)) {
            cancel(RecurringAlarmReceiver.RECURRING_ALARM_NOTIFICATION_ID + alarmId.toInt())
        }
    }
}