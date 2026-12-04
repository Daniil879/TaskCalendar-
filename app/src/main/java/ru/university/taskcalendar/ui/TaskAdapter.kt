package ru.university.taskcalendar.ui

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.widget.AppCompatCheckBox
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import ru.university.taskcalendar.R
import ru.university.taskcalendar.data.Task
import ru.university.taskcalendar.util.isoToDisplayOrNull

class TaskAdapter(
    private val onItemClick: (Task) -> Unit,
    private val onToggleDone: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    private val items: MutableList<Task> = mutableListOf()

    class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val card: MaterialCardView = itemView.findViewById(R.id.cardTask)
        val check: AppCompatCheckBox = itemView.findViewById(R.id.checkTask)
        val title: TextView = itemView.findViewById(R.id.tvTaskTitle)
        val description: TextView = itemView.findViewById(R.id.tvTaskDescription)
        val date: TextView = itemView.findViewById(R.id.tvTaskDate)
        val status: TextView = itemView.findViewById(R.id.tvTaskStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = items[position]
        val context = holder.itemView.context

        holder.title.text = task.title
        holder.description.text = task.description

        val dateText = task.date.isoToDisplayOrNull() ?: task.date
        holder.date.text = if (task.time.isBlank()) dateText else "$dateText · ${task.time}"


        holder.check.setOnCheckedChangeListener(null)
        holder.check.isChecked = task.isDone
        holder.check.setOnCheckedChangeListener { _, _ ->
            onToggleDone(task)
        }


        holder.title.paintFlags = if (task.isDone) {
            holder.title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            holder.title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }
        holder.title.alpha = if (task.isDone) 0.5f else 1f


        if (task.isDone) {
            holder.status.setText(R.string.task_status_done)
            holder.status.setBackgroundResource(R.drawable.bg_status_done)
            holder.status.setTextColor(context.getColor(R.color.status_done_text))
        } else {
            holder.status.setText(R.string.task_status_pending)
            holder.status.setBackgroundResource(R.drawable.bg_status_pending)
            holder.status.setTextColor(context.getColor(R.color.status_pending_text))
        }

        holder.itemView.setOnClickListener { onItemClick(task) }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<Task>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }


    fun itemAt(position: Int): Task? = items.getOrNull(position)
}