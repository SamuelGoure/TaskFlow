package com.estiam.taskflow.ui.categories

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.estiam.taskflow.R
import com.estiam.taskflow.data.local.Category
import com.estiam.taskflow.data.local.CategoryWithCount
import com.estiam.taskflow.databinding.ItemCategoryBinding

class CategoryAdapter(
    private val onDelete: (Category) -> Unit
) : ListAdapter<CategoryWithCount, CategoryAdapter.ViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    inner class ViewHolder(private val binding: ItemCategoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CategoryWithCount) {
            val res = binding.root.resources
            binding.textName.text = item.category.name
            binding.textCount.text = res.getQuantityString(
                R.plurals.category_task_count, item.taskCount, item.taskCount, item.completedCount
            )
            binding.progressCategory.max = maxOf(item.taskCount, 1)
            binding.progressCategory.progress = item.completedCount
            binding.buttonDelete.contentDescription = res.getString(R.string.cd_delete_category, item.category.name)
            binding.buttonDelete.setOnClickListener { onDelete(item.category) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<CategoryWithCount>() {
        override fun areItemsTheSame(old: CategoryWithCount, new: CategoryWithCount) = old.category.id == new.category.id
        override fun areContentsTheSame(old: CategoryWithCount, new: CategoryWithCount) = old == new
    }
}
