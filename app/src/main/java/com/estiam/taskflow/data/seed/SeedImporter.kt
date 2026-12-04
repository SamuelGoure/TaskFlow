package com.estiam.taskflow.data.seed

import android.content.res.AssetManager
import android.util.Log
import androidx.room.withTransaction
import com.estiam.taskflow.data.local.AppDatabase
import com.estiam.taskflow.data.local.Category
import com.estiam.taskflow.data.local.Task
import com.estiam.taskflow.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Imports assets/seed_tasks.json into Room the very first time the app starts.
 *
 * Guarantees:
 *  - runs only once: a "seed_imported" flag is stored in DataStore after success;
 *  - never overwrites user data: if the database already contains tasks, the import is skipped;
 *  - no duplicates: everything runs in one Room transaction, categories use a unique index
 *    + INSERT OR IGNORE, and duplicated titles inside the file are filtered by [SeedValidator];
 *  - a Mutex prevents two concurrent imports.
 */
class SeedImporter(
    private val assets: AssetManager,
    private val database: AppDatabase,
    private val preferences: UserPreferencesRepository,
    private val fileName: String = "seed_tasks.json"
) {
    private val mutex = Mutex()

    suspend fun importIfNeeded() = mutex.withLock {
        if (preferences.isSeedImported()) {
            Log.d(TAG, "Seed already imported, skipping")
            return@withLock
        }
        if (database.taskDao().count() > 0) {
            Log.i(TAG, "Database already has tasks, marking seed as imported without inserting")
            preferences.markSeedImported()
            return@withLock
        }

        val report = try {
            val json = assets.open(fileName).bufferedReader().use { it.readText() }
            SeedValidator.validateAll(SeedParser.parse(json))
        } catch (e: Exception) {
            Log.e(TAG, "Could not read or parse $fileName", e)
            return@withLock
        }
        report.rejected.forEach { Log.w(TAG, "Rejected seed record $it") }

        database.withTransaction {
            val categoryDao = database.categoryDao()
            val names = report.valid.map { it.categoryName }.distinct()
            categoryDao.insertAllIgnoringConflicts(names.map { Category(name = it) })
            val idsByName = categoryDao.getAll().associate { it.name.lowercase() to it.id }

            val tasks = report.valid.map { seed ->
                Task(
                    title = seed.title,
                    description = seed.description,
                    priority = seed.priority,
                    isCompleted = seed.isCompleted,
                    categoryId = idsByName[seed.categoryName.lowercase()],
                    createdAt = seed.createdAt
                )
            }
            database.taskDao().insertAllIgnoringConflicts(tasks)
        }
        preferences.markSeedImported()
        Log.i(TAG, "Seed import done: ${report.valid.size} inserted, ${report.rejected.size} rejected")
    }

    private companion object {
        const val TAG = "SeedImporter"
    }
}
