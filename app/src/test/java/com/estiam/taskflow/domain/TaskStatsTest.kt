package com.estiam.taskflow.domain

import com.estiam.taskflow.data.local.Priority
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskStatsTest {

    @Test
    fun `empty list gives zero percent without dividing by zero`() {
        val stats = TaskStats.from(emptyList())
        assertEquals(0, stats.total)
        assertEquals(0, stats.completionPercent)
    }

    @Test
    fun `counts completed pending and high priority pending tasks`() {
        val tasks = listOf(
            item(1, "a", Priority.HIGH, done = false),
            item(2, "b", Priority.HIGH, done = true),
            item(3, "c", Priority.LOW, done = true),
        ).map { it.task }
        val stats = TaskStats.from(tasks)
        assertEquals(3, stats.total)
        assertEquals(2, stats.completed)
        assertEquals(1, stats.pending)
        assertEquals(1, stats.highPriorityPending)
        assertEquals(67, stats.completionPercent) // 2/3 = 66.67 rounded
    }
}
