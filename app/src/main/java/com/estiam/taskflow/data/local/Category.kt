package com.estiam.taskflow.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A category groups several tasks (one-to-many relationship with [Task]). */
@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)
