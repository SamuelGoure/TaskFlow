package com.estiam.taskflow.data.local

import androidx.room.Embedded
import androidx.room.Relation

/** A task together with its (optional) category, loaded by Room through @Relation. */
data class TaskWithCategory(
    @Embedded val task: Task,
    @Relation(parentColumn = "categoryId", entityColumn = "id")
    val category: Category?
)

/** A category with the number of tasks it contains (LEFT JOIN + COUNT). */
data class CategoryWithCount(
    @Embedded val category: Category,
    val taskCount: Int,
    val completedCount: Int
)
