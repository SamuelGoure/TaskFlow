package com.estiam.taskflow.data.seed

import com.estiam.taskflow.data.local.Priority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedValidatorTest {

    private val categories = setOf("Work", "Home")

    private fun raw(
        title: String? = "Valid task",
        priority: String? = "HIGH",
        category: String? = "Work",
        createdAt: String? = "2026-11-18T09:00:00Z"
    ) = RawSeedTask(title, "desc", priority, false, category, createdAt)

    @Test
    fun `valid record is converted with parsed priority category and date`() {
        val result = SeedValidator.validate(raw(priority = "high", category = "work"), categories)
        assertTrue(result is SeedValidator.Result.Valid)
        val task = (result as SeedValidator.Result.Valid).task
        assertEquals(Priority.HIGH, task.priority)
        assertEquals("Work", task.categoryName)
        assertEquals(1_794_992_400_000L, task.createdAt)
    }

    @Test
    fun `invalid records are rejected`() {
        assertTrue(SeedValidator.validate(raw(title = ""), categories) is SeedValidator.Result.Invalid)
        assertTrue(SeedValidator.validate(raw(title = null), categories) is SeedValidator.Result.Invalid)
        assertTrue(SeedValidator.validate(raw(priority = "URGENT"), categories) is SeedValidator.Result.Invalid)
        assertTrue(SeedValidator.validate(raw(category = "Unknown"), categories) is SeedValidator.Result.Invalid)
        assertTrue(SeedValidator.validate(raw(createdAt = "yesterday"), categories) is SeedValidator.Result.Invalid)
    }

    @Test
    fun `duplicated titles inside the file are imported only once`() {
        val file = SeedFile(
            categories = listOf("Work", "Home"),
            tasks = listOf(raw(title = "Same"), raw(title = "same"), raw(title = "Other"))
        )
        val report = SeedValidator.validateAll(file)
        assertEquals(listOf("Same", "Other"), report.valid.map { it.title })
        assertEquals(1, report.rejected.size)
    }
}
