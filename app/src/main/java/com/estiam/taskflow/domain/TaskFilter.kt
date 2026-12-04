package com.estiam.taskflow.domain

import com.estiam.taskflow.data.local.TaskWithCategory

enum class StatusFilter { ALL, PENDING, COMPLETED }

/** Current search/filter criteria selected in the task list. [categoryId] = null means "all categories". */
data class TaskQuery(
    val search: String = "",
    val status: StatusFilter = StatusFilter.ALL,
    val categoryId: Long? = null
)

object TaskFilter {

    /**
     * Applies search text (title or description), status and category filters.
     * When [showCompleted] is false (DataStore preference) completed tasks are hidden from the "All" view;
     * explicitly choosing the "Done" filter still shows them.
     */
    fun apply(tasks: List<TaskWithCategory>, query: TaskQuery, showCompleted: Boolean): List<TaskWithCategory> {
        val search = query.search.trim()
        return tasks.filter { item ->
            val task = item.task
            val matchesSearch = search.isEmpty() ||
                task.title.contains(search, ignoreCase = true) ||
                task.description.contains(search, ignoreCase = true)
            val matchesStatus = when (query.status) {
                StatusFilter.ALL -> showCompleted || !task.isCompleted
                StatusFilter.PENDING -> !task.isCompleted
                StatusFilter.COMPLETED -> task.isCompleted
            }
            val matchesCategory = query.categoryId == null || task.categoryId == query.categoryId
            matchesSearch && matchesStatus && matchesCategory
        }
    }
}
