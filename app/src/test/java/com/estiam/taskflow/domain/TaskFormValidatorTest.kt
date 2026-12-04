package com.estiam.taskflow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class TaskFormValidatorTest {

    @Test
    fun `blank title is rejected`() {
        val errors = TaskFormValidator.validate("   ", "")
        assertFalse(errors.isValid)
        assertEquals("Title is required", errors.titleError)
    }

    @Test
    fun `too short and too long titles are rejected`() {
        assertEquals("Title must have at least 3 characters", TaskFormValidator.validate("ab", "").titleError)
        assertEquals("Title must have at most 60 characters", TaskFormValidator.validate("x".repeat(61), "").titleError)
    }

    @Test
    fun `valid title with surrounding spaces is accepted`() {
        val errors = TaskFormValidator.validate("  Buy milk  ", "Two bottles")
        assertTrue(errors.isValid)
        assertNull(errors.titleError)
    }

    @Test
    fun `description longer than 500 characters is rejected`() {
        val errors = TaskFormValidator.validate("Valid title", "d".repeat(501))
        assertEquals("Description must have at most 500 characters", errors.descriptionError)
    }

    @Test
    fun `category names must be unique ignoring case`() {
        assertEquals("This category already exists", TaskFormValidator.validateCategoryName("work", listOf("Work")))
        assertEquals("Name is required", TaskFormValidator.validateCategoryName(" ", emptyList()))
        assertNull(TaskFormValidator.validateCategoryName("Sport", listOf("Work")))
    }
}
