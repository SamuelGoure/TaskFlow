package com.estiam.taskflow.data.seed

import com.estiam.taskflow.data.local.Priority
import com.estiam.taskflow.domain.TaskFormValidator
import java.time.Instant
import java.time.format.DateTimeParseException

/**
 * Validates JSON seed records before they are inserted in Room.
 * Pure Kotlin (no Android dependency) so it is covered by local JUnit tests.
 */
object SeedValidator {

    sealed interface Result {
        data class Valid(val task: ValidSeedTask) : Result
        data class Invalid(val reason: String) : Result
    }

    data class Report(val valid: List<ValidSeedTask>, val rejected: List<String>)

    fun validate(raw: RawSeedTask, knownCategories: Set<String>): Result {
        val title = raw.title?.trim().orEmpty()
        val description = raw.description?.trim().orEmpty()

        val formErrors = TaskFormValidator.validate(title, description)
        formErrors.titleError?.let { return Result.Invalid("title: $it") }
        formErrors.descriptionError?.let { return Result.Invalid("description: $it") }

        val priority = Priority.fromNameOrNull(raw.priority)
            ?: return Result.Invalid("unknown priority '${raw.priority}'")

        val category = raw.category?.trim().orEmpty()
        val canonicalCategory = knownCategories.firstOrNull { it.equals(category, ignoreCase = true) }
            ?: return Result.Invalid("unknown category '${raw.category}'")

        val createdAt = try {
            Instant.parse(raw.createdAt ?: "").toEpochMilli()
        } catch (e: DateTimeParseException) {
            return Result.Invalid("invalid createdAt '${raw.createdAt}'")
        }

        return Result.Valid(
            ValidSeedTask(
                title = title,
                description = description,
                priority = priority,
                isCompleted = raw.isCompleted ?: false,
                categoryName = canonicalCategory,
                createdAt = createdAt
            )
        )
    }

    /** Validates a whole file and also removes duplicated titles inside the file itself. */
    fun validateAll(file: SeedFile): Report {
        val categories = file.categories.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val valid = mutableListOf<ValidSeedTask>()
        val rejected = mutableListOf<String>()
        val seenTitles = mutableSetOf<String>()

        file.tasks.forEachIndexed { index, raw ->
            when (val result = validate(raw, categories)) {
                is Result.Invalid -> rejected += "#$index ${result.reason}"
                is Result.Valid -> {
                    if (seenTitles.add(result.task.title.lowercase())) {
                        valid += result.task
                    } else {
                        rejected += "#$index duplicate title '${result.task.title}'"
                    }
                }
            }
        }
        return Report(valid, rejected)
    }
}
