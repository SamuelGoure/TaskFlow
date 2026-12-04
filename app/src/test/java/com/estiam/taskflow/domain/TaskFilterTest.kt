package com.estiam.taskflow.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskFilterTest {

    private val tasks = listOf(
        item(1, "Write report", done = false, category = WORK, description = "quarterly numbers"),
        item(2, "Send invoice", done = true, category = WORK),
        item(3, "Clean kitchen", done = false, category = HOME),
        item(4, "Water plants", done = true, category = null)
    )

    private fun ids(result: List<com.estiam.taskflow.data.local.TaskWithCategory>) = result.map { it.task.id }

    @Test
    fun `search matches title and description ignoring case`() {
        assertEquals(listOf(3L), ids(TaskFilter.apply(tasks, TaskQuery(search = "KITCHEN"), true)))
        assertEquals(listOf(1L), ids(TaskFilter.apply(tasks, TaskQuery(search = "quarterly"), true)))
    }

    @Test
    fun `status filter keeps only pending or completed tasks`() {
        assertEquals(listOf(1L, 3L), ids(TaskFilter.apply(tasks, TaskQuery(status = StatusFilter.PENDING), true)))
        assertEquals(listOf(2L, 4L), ids(TaskFilter.apply(tasks, TaskQuery(status = StatusFilter.COMPLETED), true)))
    }

    @Test
    fun `category filter combined with status filter`() {
        val query = TaskQuery(status = StatusFilter.PENDING, categoryId = WORK.id)
        assertEquals(listOf(1L), ids(TaskFilter.apply(tasks, query, true)))
    }

    @Test
    fun `hide completed preference only affects the All filter`() {
        assertEquals(listOf(1L, 3L), ids(TaskFilter.apply(tasks, TaskQuery(), showCompleted = false)))
        // Explicitly asking for completed tasks still shows them.
        assertEquals(
            listOf(2L, 4L),
            ids(TaskFilter.apply(tasks, TaskQuery(status = StatusFilter.COMPLETED), showCompleted = false))
        )
    }
}
