package com.estiam.taskflow.domain

import com.estiam.taskflow.data.local.Category
import com.estiam.taskflow.data.local.Priority
import com.estiam.taskflow.data.local.Task
import com.estiam.taskflow.data.local.TaskWithCategory

val WORK = Category(id = 1, name = "Work")
val HOME = Category(id = 2, name = "Home")

fun item(
    id: Long,
    title: String,
    priority: Priority = Priority.MEDIUM,
    done: Boolean = false,
    category: Category? = WORK,
    createdAt: Long = id * 1000,
    description: String = ""
) = TaskWithCategory(
    Task(id, title, description, priority, done, category?.id, createdAt),
    category
)
