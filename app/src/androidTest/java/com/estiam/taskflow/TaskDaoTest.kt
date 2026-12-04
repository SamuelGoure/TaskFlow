package com.estiam.taskflow

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estiam.taskflow.data.local.AppDatabase
import com.estiam.taskflow.data.local.Category
import com.estiam.taskflow.data.local.Priority
import com.estiam.taskflow.data.local.Task
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Instrumented Room test on an in-memory database: CRUD + relationship. */
@RunWith(AndroidJUnit4::class)
class TaskDaoTest {

    private lateinit var db: AppDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun closeDb() = db.close()

    @Test
    fun insertTaskIsReturnedWithItsCategory() = runTest {
        val categoryId = db.categoryDao().insert(Category(name = "Work"))
        db.taskDao().insert(Task(title = "Report", description = "", priority = Priority.HIGH, categoryId = categoryId))

        val items = db.taskDao().observeAllWithCategory().first()
        assertEquals(1, items.size)
        assertEquals("Work", items[0].category?.name)
    }

    @Test
    fun deletingCategoryKeepsTaskWithoutCategory() = runTest {
        val categoryId = db.categoryDao().insert(Category(name = "Home"))
        val taskId = db.taskDao().insert(Task(title = "Clean", description = "", priority = Priority.LOW, categoryId = categoryId))

        db.categoryDao().delete(Category(id = categoryId, name = "Home"))

        val task = db.taskDao().getById(taskId)!!
        assertNull(task.categoryId) // ForeignKey.SET_NULL
    }

    @Test
    fun updateAndDeleteTask() = runTest {
        val id = db.taskDao().insert(Task(title = "Old", description = "", priority = Priority.LOW, categoryId = null))
        db.taskDao().update(db.taskDao().getById(id)!!.copy(title = "New", isCompleted = true))
        assertEquals("New", db.taskDao().getById(id)!!.title)

        db.taskDao().delete(db.taskDao().getById(id)!!)
        assertEquals(0, db.taskDao().count())
    }
}
