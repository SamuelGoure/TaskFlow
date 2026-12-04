package com.estiam.taskflow.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.estiam.taskflow.AppContainer
import com.estiam.taskflow.TaskFlowApp
import com.estiam.taskflow.ui.categories.CategoriesViewModel
import com.estiam.taskflow.ui.edit.TaskEditViewModel
import com.estiam.taskflow.ui.settings.SettingsViewModel
import com.estiam.taskflow.ui.tasks.TaskListViewModel

private fun CreationExtras.container(): AppContainer = (this[APPLICATION_KEY] as TaskFlowApp).container

/** Builds every ViewModel with its dependencies taken from the [AppContainer]. */
object AppViewModelFactory {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = container()
            TaskListViewModel(c.taskRepository, c.preferences, createSavedStateHandle())
        }
        initializer { TaskEditViewModel(container().taskRepository, createSavedStateHandle()) }
        initializer { CategoriesViewModel(container().taskRepository) }
        initializer { SettingsViewModel(container().preferences) }
    }
}
