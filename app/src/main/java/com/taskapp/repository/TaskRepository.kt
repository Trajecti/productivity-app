package com.taskapp.repository

import androidx.lifecycle.LiveData
import com.taskapp.data.Task
import com.taskapp.data.TaskDao

class TaskRepository(private val taskDao: TaskDao) {
    
    fun getAllTasks(): LiveData<List<Task>> = taskDao.getAllTasks()
    
    fun getActiveTasks(): LiveData<List<Task>> = taskDao.getActiveTasks()
    
    suspend fun insertTask(task: Task): Long = taskDao.insertTask(task)
    
    suspend fun updateTask(task: Task) = taskDao.updateTask(task)
    
    suspend fun deleteTask(task: Task) = taskDao.deleteTask(task)
    
    suspend fun updateTaskCompletion(taskId: Long, isCompleted: Boolean) {
        taskDao.updateTaskCompletion(taskId, isCompleted)
    }
}