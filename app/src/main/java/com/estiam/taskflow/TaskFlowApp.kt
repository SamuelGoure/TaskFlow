package com.estiam.taskflow

import android.app.Application
import com.estiam.taskflow.data.local.AppDatabase
import com.estiam.taskflow.data.prefs.UserPreferencesRepository
import com.estiam.taskflow.data.prefs.taskFlowDataStore
import com.estiam.taskflow.data.repository.TaskRepository
import com.estiam.taskflow.data.seed.SeedImporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TaskFlowApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.importSeedIfNeeded()
    }
}

/** Manual dependency injection: creates the single instances shared by the whole app. */
class AppContainer(app: Application) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase = AppDatabase.getInstance(app)
    val preferences = UserPreferencesRepository(app.taskFlowDataStore)
    val taskRepository = TaskRepository(database.taskDao(), database.categoryDao())
    private val seedImporter = SeedImporter(app.assets, database, preferences)

    fun importSeedIfNeeded() {
        applicationScope.launch { seedImporter.importIfNeeded() }
    }
}
