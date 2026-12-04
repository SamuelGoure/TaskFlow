package com.estiam.taskflow.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estiam.taskflow.data.local.Category
import com.estiam.taskflow.data.local.Priority
import com.estiam.taskflow.data.local.Task
import com.estiam.taskflow.data.repository.TaskRepository
import com.estiam.taskflow.domain.TaskFormValidator
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Values typed in the form. Kept in SavedStateHandle so nothing is lost on rotation or process death. */
data class TaskForm(
    val title: String = "",
    val description: String = "",
    val priority: Priority = Priority.MEDIUM,
    val categoryId: Long? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = 0L
)

data class TaskEditUiState(
    val isNewTask: Boolean = true,
    val isLoading: Boolean = false,
    val form: TaskForm = TaskForm(),
    /** Incremented when the form is (re)loaded from the database, so the fragment refills its text fields. */
    val formVersion: Int = 0,
    val categories: List<Category> = emptyList(),
    val titleError: String? = null,
    val descriptionError: String? = null,
    val isSaving: Boolean = false
)

sealed interface TaskEditEvent {
    data object Saved : TaskEditEvent
    data object Deleted : TaskEditEvent
    data object NotFound : TaskEditEvent
}

class TaskEditViewModel(
    private val repository: TaskRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val taskId: Long = savedState.get<Long>(TaskEditFragment.ARG_TASK_ID) ?: TaskEditFragment.NEW_TASK_ID
    private val isNew = taskId == TaskEditFragment.NEW_TASK_ID

    private val local = MutableStateFlow(
        TaskEditUiState(
            isNewTask = isNew,
            form = restoreForm(),
            isLoading = !isNew && savedState.get<Boolean>(KEY_LOADED) != true,
            formVersion = 1
        )
    )

    val uiState: StateFlow<TaskEditUiState> =
        combine(local, repository.observeCategories()) { state, categories ->
            // If the selected category no longer exists, display "None".
            val form = if (state.form.categoryId != null && categories.none { it.id == state.form.categoryId }) {
                state.form.copy(categoryId = null)
            } else state.form
            state.copy(categories = categories, form = form)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), local.value)

    private val _events = Channel<TaskEditEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        if (local.value.isLoading) loadTask()
    }

    private fun loadTask() = viewModelScope.launch {
        val task = repository.getTask(taskId)
        if (task == null) {
            _events.send(TaskEditEvent.NotFound)
            return@launch
        }
        val form = TaskForm(task.title, task.description, task.priority, task.categoryId, task.isCompleted, task.createdAt)
        persist(form)
        savedState[KEY_LOADED] = true
        local.update { it.copy(form = form, isLoading = false, formVersion = it.formVersion + 1) }
    }

    fun onTitleChanged(value: String) = updateForm { it.copy(title = value) }.also {
        if (local.value.titleError != null) local.update { s -> s.copy(titleError = null) }
    }

    fun onDescriptionChanged(value: String) = updateForm { it.copy(description = value) }
    fun onPrioritySelected(priority: Priority) = updateForm { it.copy(priority = priority) }
    fun onCategorySelected(id: Long?) = updateForm { it.copy(categoryId = id) }
    fun onCompletedChanged(done: Boolean) = updateForm { it.copy(isCompleted = done) }

    fun save() {
        val state = local.value
        if (state.isSaving || state.isLoading) return
        val form = uiState.value.form
        val errors = TaskFormValidator.validate(form.title, form.description)
        if (!errors.isValid) {
            local.update { it.copy(titleError = errors.titleError, descriptionError = errors.descriptionError) }
            return
        }
        local.update { it.copy(isSaving = true, titleError = null, descriptionError = null) }
        viewModelScope.launch {
            val task = Task(
                id = if (isNew) 0 else taskId,
                title = form.title.trim(),
                description = form.description.trim(),
                priority = form.priority,
                isCompleted = form.isCompleted,
                categoryId = form.categoryId,
                createdAt = if (isNew || form.createdAt == 0L) System.currentTimeMillis() else form.createdAt
            )
            if (isNew) repository.addTask(task) else repository.updateTask(task)
            _events.send(TaskEditEvent.Saved)
        }
    }

    fun delete() {
        if (isNew) return
        viewModelScope.launch {
            repository.getTask(taskId)?.let { repository.deleteTask(it) }
            _events.send(TaskEditEvent.Deleted)
        }
    }

    private fun updateForm(transform: (TaskForm) -> TaskForm) {
        val newForm = transform(local.value.form)
        if (newForm == local.value.form) return
        persist(newForm)
        local.update { it.copy(form = newForm) }
    }

    private fun persist(form: TaskForm) {
        savedState[KEY_TITLE] = form.title
        savedState[KEY_DESCRIPTION] = form.description
        savedState[KEY_PRIORITY] = form.priority.name
        savedState[KEY_CATEGORY] = form.categoryId ?: -1L
        savedState[KEY_COMPLETED] = form.isCompleted
        savedState[KEY_CREATED_AT] = form.createdAt
    }

    private fun restoreForm(): TaskForm = TaskForm(
        title = savedState[KEY_TITLE] ?: "",
        description = savedState[KEY_DESCRIPTION] ?: "",
        priority = Priority.fromNameOrNull(savedState[KEY_PRIORITY]) ?: Priority.MEDIUM,
        categoryId = savedState.get<Long>(KEY_CATEGORY)?.takeIf { it != -1L },
        isCompleted = savedState[KEY_COMPLETED] ?: false,
        createdAt = savedState[KEY_CREATED_AT] ?: 0L
    )

    private companion object {
        const val KEY_LOADED = "form_loaded"
        const val KEY_TITLE = "form_title"
        const val KEY_DESCRIPTION = "form_description"
        const val KEY_PRIORITY = "form_priority"
        const val KEY_CATEGORY = "form_category"
        const val KEY_COMPLETED = "form_completed"
        const val KEY_CREATED_AT = "form_created_at"
    }
}
