package ru.university.taskcalendar

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class TaskAdapter(
    private val onEdit: (Task) -> Unit,
    private val onDetails: (Task) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(object : DiffUtil.ItemCallback<Task>() {
    override fun areItemsTheSame(oldItem: Task, newItem: Task) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: Task, newItem: Task) = oldItem == newItem
}) {

    class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        val details: ImageButton = itemView.findViewById(R.id.btnDetails)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = getItem(position)
        val context = holder.itemView.context

        holder.tvTitle.text = task.title
        val date = DateUtils.toUi(task.date)
        holder.tvDate.text = task.time?.let { context.getString(R.string.date_and_time, date, it) } ?: date

        if (task.isDone) {
            holder.tvStatus.setText(R.string.status_done)
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_done))
        } else {
            holder.tvStatus.setText(R.string.status_not_done)
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_not_done))
        }

        holder.itemView.setOnClickListener { onEdit(task) }
        holder.details.contentDescription = context.getString(R.string.task_details_for, task.title)
        holder.details.setOnClickListener { onDetails(task) }
    }
}
