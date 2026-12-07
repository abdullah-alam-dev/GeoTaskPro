package com.example.geotaskpro.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.geotaskpro.R
import com.example.geotaskpro.data.Task

class TaskAdapter(
    private var taskList: List<Task>,
    private val onTaskSelected: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val titleText: TextView = itemView.findViewById(R.id.tvTitle)
        val descText: TextView = itemView.findViewById(R.id.tvDescription)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = taskList[position]
        holder.titleText.text = task.title
        holder.descText.text = task.description
        holder.itemView.setOnClickListener { onTaskSelected(task) }
    }

    fun updateData(newList: List<Task>) {
        taskList = newList
        notifyDataSetChanged()
    }

    fun getTaskAt(position: Int): Task = taskList[position]

    override fun getItemCount(): Int = taskList.size
}
