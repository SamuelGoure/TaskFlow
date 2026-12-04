package com.estiam.taskflow.domain

import com.estiam.taskflow.data.local.Priority
import com.estiam.taskflow.data.local.Task

/** Progress statistics displayed at the top of the task list. */
data class TaskStats(
    val total: Int,
    val completed: Int,
    val highPriorityPending: Int
) {
    val pending: Int get() = total - completed

    /** Rounded completion percentage, 0 when there is no task. */
    val completionPercent: Int get() = if (total == 0) 0 else Math.round(completed * 100f / total)

    companion object {
        val EMPTY = TaskStats(0, 0, 0)

        fun from(tasks: List<Task>): TaskStats = TaskStats(
            total = tasks.size,
            completed = tasks.count { it.isCompleted },
            highPriorityPending = tasks.count { !it.isCompleted && it.priority == Priority.HIGH }
        )
    }
}
