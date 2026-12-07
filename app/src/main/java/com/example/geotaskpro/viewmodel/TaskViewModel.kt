package com.example.geotaskpro.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.example.geotaskpro.data.Task
import com.example.geotaskpro.data.TaskDao
import com.example.geotaskpro.data.TaskDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val dao: TaskDao = TaskDatabase.getDatabase(application).taskDao()
    val allTasks: LiveData<List<Task>> = dao.getAllTasks()

    fun insert(task: Task) = viewModelScope.launch(Dispatchers.IO) {
        dao.insertTask(task)
    }

    fun update(task: Task) = viewModelScope.launch(Dispatchers.IO) {
        dao.updateTask(task)
    }

    fun delete(task: Task) = viewModelScope.launch(Dispatchers.IO) {
        dao.deleteTask(task)
    }
}
