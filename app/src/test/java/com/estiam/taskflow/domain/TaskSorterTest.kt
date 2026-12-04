package com.estiam.taskflow.domain

import com.estiam.taskflow.data.local.Priority
import com.estiam.taskflow.data.prefs.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskSorterTest {

    private val tasks = listOf(
        item(1, "banana", Priority.LOW, createdAt = 100),
        item(2, "Apple", Priority.HIGH, createdAt = 300),
        item(3, "cherry", Priority.MEDIUM, createdAt = 200),
        item(4, "date", Priority.HIGH, createdAt = 400)
    )

    private fun sortedIds(order: SortOrder) = TaskSorter.sort(tasks, order).map { it.task.id }

    @Test
    fun `newest first and oldest first use createdAt`() {
        assertEquals(listOf(4L, 2L, 3L, 1L), sortedIds(SortOrder.NEWEST_FIRST))
        assertEquals(listOf(1L, 3L, 2L, 4L), sortedIds(SortOrder.OLDEST_FIRST))
    }

    @Test
    fun `priority sort puts HIGH first and breaks ties by newest`() {
        assertEquals(listOf(4L, 2L, 3L, 1L), sortedIds(SortOrder.PRIORITY_HIGH_FIRST))
    }

    @Test
    fun `title sort is alphabetical and case insensitive`() {
        assertEquals(listOf(2L, 1L, 3L, 4L), sortedIds(SortOrder.TITLE_A_Z))
    }

    @Test
    fun `sorting does not modify the original list`() {
        val before = tasks.toList()
        TaskSorter.sort(tasks, SortOrder.TITLE_A_Z)
        assertEquals(before, tasks)
    }
}
