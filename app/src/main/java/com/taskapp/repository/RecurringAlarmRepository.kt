package com.taskapp.repository

import androidx.lifecycle.LiveData
import com.taskapp.data.RecurringAlarm
import com.taskapp.data.RecurringAlarmDao

class RecurringAlarmRepository(private val recurringAlarmDao: RecurringAlarmDao) {

    fun getAllRecurringAlarms(): LiveData<List<RecurringAlarm>> {
        return recurringAlarmDao.getAllRecurringAlarms()
    }

    fun getEnabledRecurringAlarms(): LiveData<List<RecurringAlarm>> {
        return recurringAlarmDao.getEnabledRecurringAlarms()
    }

    suspend fun getRecurringAlarmById(id: Long): RecurringAlarm? {
        return recurringAlarmDao.getRecurringAlarmById(id)
    }

    suspend fun insertRecurringAlarm(recurringAlarm: RecurringAlarm): Long {
        return recurringAlarmDao.insertRecurringAlarm(recurringAlarm)
    }

    suspend fun updateRecurringAlarm(recurringAlarm: RecurringAlarm) {
        recurringAlarmDao.updateRecurringAlarm(recurringAlarm)
    }

    suspend fun updateRecurringAlarmEnabled(id: Long, isEnabled: Boolean) {
        recurringAlarmDao.updateRecurringAlarmEnabled(id, isEnabled)
    }

    suspend fun deleteRecurringAlarm(recurringAlarm: RecurringAlarm) {
        recurringAlarmDao.deleteRecurringAlarm(recurringAlarm)
    }
}