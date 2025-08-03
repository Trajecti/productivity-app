package com.taskapp.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.taskapp.alarms.AlarmScheduler
import com.taskapp.alarms.AlarmSoundManager
import com.taskapp.data.Task
import com.taskapp.data.TaskDatabase
import com.taskapp.repository.TaskRepository
import kotlinx.coroutines.launch

class TaskViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: TaskRepository
    private val alarmScheduler: AlarmScheduler
    val allTasks: LiveData<List<Task>>

    init {
        val taskDao = TaskDatabase.getDatabase(application).taskDao()
        repository = TaskRepository(taskDao)
        alarmScheduler = AlarmScheduler(application)
        allTasks = repository.getAllTasks()
    }

    fun insertTask(task: Task) = viewModelScope.launch {
        val taskId = repository.insertTask(task)
        
        // Schedule alarm if task has alarm time
        task.alarmTime?.let { alarmTime ->
            alarmScheduler.scheduleAlarm(taskId, alarmTime, task.title)
        }
    }

    fun updateTaskCompletion(taskId: Long, isCompleted: Boolean) = viewModelScope.launch {
        repository.updateTaskCompletion(taskId, isCompleted)
        
        // Cancel alarm if task is completed
        if (isCompleted) {
            alarmScheduler.cancelAlarm(taskId)
            // Also stop any active alarm sound immediately
            AlarmSoundManager.stopAnyActiveAlarm()
        }
    }

    fun deleteTask(task: Task) = viewModelScope.launch {
        repository.deleteTask(task)
        // Cancel alarm when task is deleted
        alarmScheduler.cancelAlarm(task.id)
    }
}