package com.estiam.taskflow.data.prefs

/** How the task list is ordered. Persisted in DataStore by name. */
enum class SortOrder {
    NEWEST_FIRST,
    OLDEST_FIRST,
    PRIORITY_HIGH_FIRST,
    TITLE_A_Z;

    companion object {
        fun fromNameOrDefault(value: String?): SortOrder =
            entries.firstOrNull { it.name == value } ?: NEWEST_FIRST
    }
}

/** User preferences that visibly change the task list. */
data class UserPreferences(
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val showCompleted: Boolean = true
)
