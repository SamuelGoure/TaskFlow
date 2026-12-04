package com.estiam.taskflow.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estiam.taskflow.data.prefs.SortOrder
import com.estiam.taskflow.data.prefs.UserPreferences
import com.estiam.taskflow.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val preferences: UserPreferencesRepository) : ViewModel() {

    /** null until DataStore has been read once (avoids flashing the default values). */
    val uiState: StateFlow<UserPreferences?> =
        preferences.preferences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { preferences.setSortOrder(order) }
    }

    fun setShowCompleted(show: Boolean) {
        viewModelScope.launch { preferences.setShowCompleted(show) }
    }
}
