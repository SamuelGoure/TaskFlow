package com.estiam.taskflow.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estiam.taskflow.data.local.Category
import com.estiam.taskflow.data.local.CategoryWithCount
import com.estiam.taskflow.data.repository.TaskRepository
import com.estiam.taskflow.domain.TaskFormValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val isLoading: Boolean = true,
    val categories: List<CategoryWithCount> = emptyList(),
    val nameError: String? = null,
    /** Incremented after a successful insert so the fragment clears the input field. */
    val addedCount: Int = 0
)

class CategoriesViewModel(private val repository: TaskRepository) : ViewModel() {

    private val formState = MutableStateFlow(CategoriesUiState())

    val uiState: StateFlow<CategoriesUiState> =
        combine(repository.observeCategoriesWithCounts(), formState) { categories, form ->
            form.copy(isLoading = false, categories = categories)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesUiState())

    fun addCategory(name: String) {
        val existing = uiState.value.categories.map { it.category.name }
        val error = TaskFormValidator.validateCategoryName(name, existing)
        if (error != null) {
            formState.update { it.copy(nameError = error) }
            return
        }
        viewModelScope.launch {
            repository.addCategory(name).fold(
                onSuccess = { formState.update { it.copy(nameError = null, addedCount = it.addedCount + 1) } },
                onFailure = { formState.update { it.copy(nameError = "This category already exists") } }
            )
        }
    }

    fun clearError() = formState.update { it.copy(nameError = null) }

    fun deleteCategory(category: Category) {
        viewModelScope.launch { repository.deleteCategory(category) }
    }
}
