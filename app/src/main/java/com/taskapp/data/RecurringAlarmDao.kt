package com.taskapp.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface RecurringAlarmDao {
    
    @Query("SELECT * FROM recurring_alarms ORDER BY time ASC")
    fun getAllRecurringAlarms(): LiveData<List<RecurringAlarm>>
    
    @Query("SELECT * FROM recurring_alarms WHERE isEnabled = 1 ORDER BY time ASC")
    fun getEnabledRecurringAlarms(): LiveData<List<RecurringAlarm>>
    
    @Query("SELECT * FROM recurring_alarms WHERE id = :id")
    suspend fun getRecurringAlarmById(id: Long): RecurringAlarm?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringAlarm(recurringAlarm: RecurringAlarm): Long
    
    @Update
    suspend fun updateRecurringAlarm(recurringAlarm: RecurringAlarm)
    
    @Query("UPDATE recurring_alarms SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun updateRecurringAlarmEnabled(id: Long, isEnabled: Boolean)
    
    @Delete
    suspend fun deleteRecurringAlarm(recurringAlarm: RecurringAlarm)
    
    @Query("DELETE FROM recurring_alarms WHERE id = :id")
    suspend fun deleteRecurringAlarmById(id: Long)
}