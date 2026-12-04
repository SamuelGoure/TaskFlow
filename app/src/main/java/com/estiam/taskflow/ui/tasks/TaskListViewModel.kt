package com.estiam.taskflow.ui.tasks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estiam.taskflow.data.local.Category
import com.estiam.taskflow.data.local.Task
import com.estiam.taskflow.data.local.TaskWithCategory
import com.estiam.taskflow.data.prefs.SortOrder
import com.estiam.taskflow.data.prefs.UserPreferencesRepository
import com.estiam.taskflow.data.repository.TaskRepository
import com.estiam.taskflow.domain.StatusFilter
import com.estiam.taskflow.domain.TaskFilter
import com.estiam.taskflow.domain.TaskQuery
import com.estiam.taskflow.domain.TaskSorter
import com.estiam.taskflow.domain.TaskStats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class EmptyReason { NONE, NO_TASKS, NO_MATCH }

data class TaskListUiState(
    val isLoading: Boolean = true,
    val tasks: List<TaskWithCategory> = emptyList(),
    val categories: List<Category> = emptyList(),
    val query: TaskQuery = TaskQuery(),
    val stats: TaskStats = TaskStats.EMPTY,
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val showCompleted: Boolean = true,
    val emptyReason: EmptyReason = EmptyReason.NONE
)

class TaskListViewModel(
    private val repository: TaskRepository,
    preferences: UserPreferencesRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    // Filter criteria live in SavedStateHandle: they survive rotation AND process death.
    private val search = savedState.getStateFlow(KEY_SEARCH, "")
    private val status = savedState.getStateFlow(KEY_STATUS, StatusFilter.ALL.name)
    private val categoryId = savedState.getStateFlow(KEY_CATEGORY, NO_CATEGORY)

    private val query = combine(search, status, categoryId) { s, st, cat ->
        TaskQuery(s, StatusFilter.valueOf(st), cat.takeIf { it != NO_CATEGORY })
    }

    /** One reactive pipeline: Room Flow + DataStore Flow + filter criteria -> UI state. */
    val uiState: StateFlow<TaskListUiState> = combine(
        repository.observeTasks(),
        repository.observeCategories(),
        preferences.preferences,
        query
    ) { allTasks, categories, prefs, q ->
        // If the selected category was deleted, fall back to "all categories".
        val effectiveQuery = if (q.categoryId != null && categories.none { it.id == q.categoryId }) {
            q.copy(categoryId = null)
        } else q
        val visible = TaskSorter.sort(TaskFilter.apply(allTasks, effectiveQuery, prefs.showCompleted), prefs.sortOrder)
        TaskListUiState(
            isLoading = false,
            tasks = visible,
            categories = categories,
            query = effectiveQuery,
            stats = TaskStats.from(allTasks.map { it.task }),
            sortOrder = prefs.sortOrder,
            showCompleted = prefs.showCompleted,
            emptyReason = when {
                allTasks.isEmpty() -> EmptyReason.NO_TASKS
                visible.isEmpty() -> EmptyReason.NO_MATCH
                else -> EmptyReason.NONE
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskListUiState())

    fun onSearchChanged(text: String) {
        savedState[KEY_SEARCH] = text
    }

    fun onStatusSelected(filter: StatusFilter) {
        savedState[KEY_STATUS] = filter.name
    }

    fun onCategorySelected(id: Long?) {
        savedState[KEY_CATEGORY] = id ?: NO_CATEGORY
    }

    fun onTaskCheckedChanged(task: Task, completed: Boolean) {
        if (task.isCompleted == completed) return
        viewModelScope.launch { repository.setTaskCompleted(task.id, completed) }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch { repository.deleteTask(task) }
    }

    fun undoDelete(task: Task) {
        viewModelScope.launch { repository.restoreTask(task) }
    }

    private companion object {
        const val KEY_SEARCH = "search"
        const val KEY_STATUS = "status"
        const val KEY_CATEGORY = "categoryId"
        const val NO_CATEGORY = -1L
    }
}
