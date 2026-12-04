package com.estiam.taskflow.data.prefs

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Single DataStore instance for the whole app (the delegate guarantees a singleton per process). */
val Context.taskFlowDataStore: DataStore<Preferences> by preferencesDataStore(name = "taskflow_settings")

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    private object Keys {
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val SHOW_COMPLETED = booleanPreferencesKey("show_completed")
        val SEED_IMPORTED = booleanPreferencesKey("seed_imported")
    }

    private val safeData: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) {
            Log.e(TAG, "Error reading preferences, using defaults", e)
            emit(emptyPreferences())
        } else {
            throw e
        }
    }

    val preferences: Flow<UserPreferences> = safeData
        .map { prefs ->
            UserPreferences(
                sortOrder = SortOrder.fromNameOrDefault(prefs[Keys.SORT_ORDER]),
                showCompleted = prefs[Keys.SHOW_COMPLETED] ?: true
            )
        }
        .distinctUntilChanged()

    suspend fun setSortOrder(order: SortOrder) {
        dataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun setShowCompleted(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_COMPLETED] = show }
    }

    suspend fun isSeedImported(): Boolean = safeData.first()[Keys.SEED_IMPORTED] ?: false

    suspend fun markSeedImported() {
        dataStore.edit { it[Keys.SEED_IMPORTED] = true }
    }

    private companion object {
        const val TAG = "UserPrefsRepo"
    }
}
