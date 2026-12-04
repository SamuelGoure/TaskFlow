package com.estiam.taskflow.data.local

/**
 * Task priority. Room stores enums as TEXT (their name) automatically.
 * [weight] is used for priority-based sorting.
 */
enum class Priority(val weight: Int) {
    LOW(1),
    MEDIUM(2),
    HIGH(3);

    companion object {
        /** Returns the matching priority or null if [value] is not a valid name (case-insensitive). */
        fun fromNameOrNull(value: String?): Priority? =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
    }
}
