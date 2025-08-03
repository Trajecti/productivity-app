package com.taskapp.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.taskapp.alarms.RecurringAlarmScheduler
import com.taskapp.data.RecurringAlarm
import com.taskapp.data.TaskDatabase
import com.taskapp.repository.RecurringAlarmRepository
import kotlinx.coroutines.launch

class RecurringAlarmViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: RecurringAlarmRepository
    private val recurringAlarmScheduler: RecurringAlarmScheduler
    val allRecurringAlarms: LiveData<List<RecurringAlarm>>

    init {
        val recurringAlarmDao = TaskDatabase.getDatabase(application).recurringAlarmDao()
        repository = RecurringAlarmRepository(recurringAlarmDao)
        recurringAlarmScheduler = RecurringAlarmScheduler(application)
        allRecurringAlarms = repository.getAllRecurringAlarms()
    }

    fun insertRecurringAlarm(recurringAlarm: RecurringAlarm) = viewModelScope.launch {
        val alarmId = repository.insertRecurringAlarm(recurringAlarm)
        
        // Schedule the recurring alarm
        if (recurringAlarm.isEnabled) {
            recurringAlarmScheduler.scheduleRecurringAlarm(alarmId, recurringAlarm)
        }
    }

    fun updateRecurringAlarmEnabled(alarmId: Long, isEnabled: Boolean) = viewModelScope.launch {
        repository.updateRecurringAlarmEnabled(alarmId, isEnabled)
        
        // Get the alarm to reschedule or cancel
        val alarm = repository.getRecurringAlarmById(alarmId)
        alarm?.let {
            if (isEnabled) {
                recurringAlarmScheduler.scheduleRecurringAlarm(alarmId, it)
            } else {
                recurringAlarmScheduler.cancelRecurringAlarm(alarmId)
            }
        }
    }

    fun deleteRecurringAlarm(recurringAlarm: RecurringAlarm) = viewModelScope.launch {
        repository.deleteRecurringAlarm(recurringAlarm)
        // Cancel the recurring alarm
        recurringAlarmScheduler.cancelRecurringAlarm(recurringAlarm.id)
    }

    fun snoozeRecurringAlarm(alarmId: Long, minutes: Int) = viewModelScope.launch {
        // Get the alarm to reschedule
        val alarm = repository.getRecurringAlarmById(alarmId)
        alarm?.let {
            recurringAlarmScheduler.snoozeRecurringAlarm(alarmId, it, minutes)
        }
    }
}