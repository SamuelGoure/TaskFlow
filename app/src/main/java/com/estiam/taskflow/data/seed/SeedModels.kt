package com.estiam.taskflow.data.seed

import com.estiam.taskflow.data.local.Priority

/** Raw record as read from assets/seed_tasks.json. Every field is nullable: nothing is trusted yet. */
data class RawSeedTask(
    val title: String?,
    val description: String?,
    val priority: String?,
    val isCompleted: Boolean?,
    val category: String?,
    val createdAt: String?
)

/** A record that passed validation and can be inserted safely. */
data class ValidSeedTask(
    val title: String,
    val description: String,
    val priority: Priority,
    val isCompleted: Boolean,
    val categoryName: String,
    val createdAt: Long
)

data class SeedFile(
    val categories: List<String>,
    val tasks: List<RawSeedTask>
)
