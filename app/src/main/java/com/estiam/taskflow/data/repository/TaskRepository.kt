package com.estiam.taskflow.data.repository

import android.database.sqlite.SQLiteConstraintException
import android.util.Log
import com.estiam.taskflow.data.local.Category
import com.estiam.taskflow.data.local.CategoryDao
import com.estiam.taskflow.data.local.CategoryWithCount
import com.estiam.taskflow.data.local.Task
import com.estiam.taskflow.data.local.TaskDao
import com.estiam.taskflow.data.local.TaskWithCategory
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for tasks and categories.
 * ViewModels never talk to the DAOs directly: they go through this class.
 */
class TaskRepository(
    private val taskDao: TaskDao,
    private val categoryDao: CategoryDao
) {
    fun observeTasks(): Flow<List<TaskWithCategory>> = taskDao.observeAllWithCategory()

    fun observeCategories(): Flow<List<Category>> = categoryDao.observeAll()

    fun observeCategoriesWithCounts(): Flow<List<CategoryWithCount>> = categoryDao.observeWithCounts()

    suspend fun getTask(id: Long): Task? = taskDao.getById(id)

    suspend fun addTask(task: Task): Long {
        val id = taskDao.insert(task)
        Log.d(TAG, "Inserted task id=$id title='${task.title}'")
        return id
    }

    suspend fun updateTask(task: Task) {
        taskDao.update(task)
        Log.d(TAG, "Updated task id=${task.id}")
    }

    suspend fun deleteTask(task: Task) {
        taskDao.delete(task)
        Log.d(TAG, "Deleted task id=${task.id}")
    }

    /** Re-inserts a task with its original id (used by "Undo" after a swipe-to-delete). */
    suspend fun restoreTask(task: Task) {
        taskDao.insertAllIgnoringConflicts(listOf(task))
    }

    suspend fun setTaskCompleted(id: Long, completed: Boolean) = taskDao.setCompleted(id, completed)

    /**
     * Adds a category. Returns a failure if the name already exists (unique index),
     * so the UI can display an error instead of crashing.
     */
    suspend fun addCategory(name: String): Result<Long> = try {
        Result.success(categoryDao.insert(Category(name = name.trim())))
    } catch (e: SQLiteConstraintException) {
        Log.w(TAG, "Duplicate category '$name'", e)
        Result.failure(DuplicateCategoryException(name))
    }

    suspend fun deleteCategory(category: Category) = categoryDao.delete(category)

    private companion object {
        const val TAG = "TaskRepository"
    }
}

class DuplicateCategoryException(name: String) : Exception("Category '$name' already exists")
