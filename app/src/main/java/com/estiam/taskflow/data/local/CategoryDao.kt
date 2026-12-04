package com.estiam.taskflow.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Category>>

    @Query(
        """
        SELECT c.*, COUNT(t.id) AS taskCount,
               COALESCE(SUM(CASE WHEN t.isCompleted THEN 1 ELSE 0 END), 0) AS completedCount
        FROM categories c
        LEFT JOIN tasks t ON t.categoryId = c.id
        GROUP BY c.id
        ORDER BY c.name COLLATE NOCASE
        """
    )
    fun observeWithCounts(): Flow<List<CategoryWithCount>>

    @Query("SELECT * FROM categories")
    suspend fun getAll(): List<Category>

    @Query("SELECT * FROM categories WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): Category?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: Category): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoringConflicts(categories: List<Category>): List<Long>

    @Delete
    suspend fun delete(category: Category)
}
