package com.estiam.taskflow.domain

/** Validation rules shared by the task form and the JSON import. */
object TaskFormValidator {
    const val TITLE_MIN = 3
    const val TITLE_MAX = 60
    const val DESCRIPTION_MAX = 500

    data class Errors(val titleError: String? = null, val descriptionError: String? = null) {
        val isValid: Boolean get() = titleError == null && descriptionError == null
    }

    fun validate(title: String, description: String): Errors {
        val t = title.trim()
        val titleError = when {
            t.isEmpty() -> "Title is required"
            t.length < TITLE_MIN -> "Title must have at least $TITLE_MIN characters"
            t.length > TITLE_MAX -> "Title must have at most $TITLE_MAX characters"
            else -> null
        }
        val descriptionError =
            if (description.trim().length > DESCRIPTION_MAX) "Description must have at most $DESCRIPTION_MAX characters" else null
        return Errors(titleError, descriptionError)
    }

    /** Category names: required, max 30 characters, unique (case-insensitive). */
    fun validateCategoryName(name: String, existing: Collection<String>): String? {
        val n = name.trim()
        return when {
            n.isEmpty() -> "Name is required"
            n.length > 30 -> "Name must have at most 30 characters"
            existing.any { it.equals(n, ignoreCase = true) } -> "This category already exists"
            else -> null
        }
    }
}
