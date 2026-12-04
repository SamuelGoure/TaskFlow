package com.estiam.taskflow.domain

import com.estiam.taskflow.data.local.TaskWithCategory
import com.estiam.taskflow.data.prefs.SortOrder

object TaskSorter {

    /** Sorts tasks according to the persisted [SortOrder]. Ties are broken by newest first, then id. */
    fun sort(tasks: List<TaskWithCategory>, order: SortOrder): List<TaskWithCategory> {
        val newestFirst = compareByDescending<TaskWithCategory> { it.task.createdAt }.thenByDescending { it.task.id }
        val comparator = when (order) {
            SortOrder.NEWEST_FIRST -> newestFirst
            SortOrder.OLDEST_FIRST -> compareBy<TaskWithCategory> { it.task.createdAt }.thenBy { it.task.id }
            SortOrder.PRIORITY_HIGH_FIRST ->
                compareByDescending<TaskWithCategory> { it.task.priority.weight }.then(newestFirst)
            SortOrder.TITLE_A_Z ->
                compareBy<TaskWithCategory, String>(String.CASE_INSENSITIVE_ORDER) { it.task.title }.then(newestFirst)
        }
        return tasks.sortedWith(comparator)
    }
}
