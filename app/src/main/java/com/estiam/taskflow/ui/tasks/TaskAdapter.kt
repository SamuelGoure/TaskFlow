package com.estiam.taskflow.ui.tasks

import android.content.res.ColorStateList
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.estiam.taskflow.R
import com.estiam.taskflow.data.local.Priority
import com.estiam.taskflow.data.local.Task
import com.estiam.taskflow.data.local.TaskWithCategory
import com.estiam.taskflow.databinding.ItemTaskBinding
import com.estiam.taskflow.util.formatDate

class TaskAdapter(
    private val onClick: (Task) -> Unit,
    private val onCheckedChange: (Task, Boolean) -> Unit
) : ListAdapter<TaskWithCategory, TaskAdapter.TaskViewHolder>(Diff) {

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = getItem(position).task.id

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder =
        TaskViewHolder(ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) = holder.bind(getItem(position))

    inner class TaskViewHolder(private val binding: ItemTaskBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TaskWithCategory) {
            val task = item.task
            val ctx = binding.root.context
            binding.root.setOnClickListener { onClick(task) }

            // Remove the listener before setting the state, otherwise recycling a view triggers a fake toggle.
            binding.checkCompleted.setOnCheckedChangeListener(null)
            binding.checkCompleted.isChecked = task.isCompleted
            binding.checkCompleted.setOnCheckedChangeListener { _, checked -> onCheckedChange(task, checked) }
            binding.checkCompleted.contentDescription = ctx.getString(R.string.cd_mark_completed, task.title)

            binding.textTitle.text = task.title
            binding.textTitle.paintFlags = if (task.isCompleted) {
                binding.textTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                binding.textTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }
            binding.root.alpha = if (task.isCompleted) 0.6f else 1f

            binding.textDescription.text = task.description
            binding.textDescription.isVisible = task.description.isNotBlank()

            binding.textCategory.text = item.category?.name ?: ctx.getString(R.string.uncategorized)
            binding.textDate.text = formatDate(task.createdAt)

            val (label, color) = when (task.priority) {
                Priority.HIGH -> R.string.priority_high to R.color.priority_high
                Priority.MEDIUM -> R.string.priority_medium to R.color.priority_medium
                Priority.LOW -> R.string.priority_low to R.color.priority_low
            }
            binding.textPriority.setText(label)
            binding.textPriority.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, color))
        }
    }

    private object Diff : DiffUtil.ItemCallback<TaskWithCategory>() {
        override fun areItemsTheSame(old: TaskWithCategory, new: TaskWithCategory) = old.task.id == new.task.id
        override fun areContentsTheSame(old: TaskWithCategory, new: TaskWithCategory) = old == new
    }
}
