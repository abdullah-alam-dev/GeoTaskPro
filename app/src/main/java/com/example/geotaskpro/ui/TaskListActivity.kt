package com.example.geotaskpro.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.geotaskpro.MainActivity
import com.example.geotaskpro.R
import com.example.geotaskpro.data.Task
import com.example.geotaskpro.viewmodel.TaskViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class TaskListActivity : AppCompatActivity() {

    private val taskViewModel: TaskViewModel by viewModels()
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: TaskAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task_list)

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = TaskAdapter(emptyList()) { task ->
            showManageOptionsDialog(task)
        }
        recyclerView.adapter = adapter

        val tvEmpty = findViewById<TextView>(R.id.tvEmpty)
        taskViewModel.allTasks.observe(this) { tasks ->
            adapter.updateData(tasks)
            tvEmpty.visibility = if (tasks.isEmpty()) View.VISIBLE else View.GONE
        }

        setupSwipeToDelete()
    }

    private fun showManageOptionsDialog(task: Task) {
        val options = arrayOf("View on Map", "Edit Task", "Delete Task")
        MaterialAlertDialogBuilder(this)
            .setTitle("Manage Task")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val intent = Intent(this, MainActivity::class.java).apply {
                            putExtra("LAT", task.latitude)
                            putExtra("LON", task.longitude)
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        startActivity(intent)
                        finish()
                    }
                    1 -> showEditDialog(task)
                    2 -> showConfirmDeleteDialog(task)
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showEditDialog(task: Task) {
        val view = layoutInflater.inflate(R.layout.dialog_add_task, null)
        val etTitle = view.findViewById<EditText>(R.id.etTitle)
        val etDesc = view.findViewById<EditText>(R.id.etDescription)
        val cbCompleted = view.findViewById<CheckBox>(R.id.cbCompleted)

        etTitle.setText(task.title)
        etDesc.setText(task.description)
        cbCompleted.isChecked = task.isCompleted

        MaterialAlertDialogBuilder(this)
            .setTitle("Edit Task Details")
            .setView(view)
            .setPositiveButton("Update") { _, _ ->
                val title = etTitle.text.toString()
                if (title.isNotEmpty()) {
                    val updatedTask = task.copy(
                        title = title,
                        description = etDesc.text.toString(),
                        isCompleted = cbCompleted.isChecked
                    )
                    taskViewModel.update(updatedTask)
                    Toast.makeText(this, "Task updated successfully", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Title cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showConfirmDeleteDialog(task: Task) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Delete Task")
            .setMessage("Are you sure you want to delete '${task.title}'?")
            .setPositiveButton("Delete") { _, _ ->
                taskViewModel.delete(task)
                Toast.makeText(this, "Task removed", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Keep", null)
            .show()
    }

    private fun setupSwipeToDelete() {
        val itemTouchHelper = ItemTouchHelper(object :
            ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {

            override fun onMove(
                r: RecyclerView,
                vh: RecyclerView.ViewHolder,
                t: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                val task = adapter.getTaskAt(position)
                taskViewModel.delete(task)
                Toast.makeText(this@TaskListActivity, "Task deleted", Toast.LENGTH_SHORT).show()
            }
        })
        itemTouchHelper.attachToRecyclerView(recyclerView)
    }
}
