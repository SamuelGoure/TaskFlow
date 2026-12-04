package com.estiam.taskflow.data.seed

import org.json.JSONObject

/** Converts the JSON text into raw models. Malformed fields become null and are rejected by [SeedValidator]. */
object SeedParser {

    fun parse(json: String): SeedFile {
        val root = JSONObject(json)
        val categoriesJson = root.optJSONArray("categories")
        val tasksJson = root.optJSONArray("tasks")

        val categories = buildList {
            if (categoriesJson != null) {
                for (i in 0 until categoriesJson.length()) {
                    categoriesJson.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }

        val tasks = buildList {
            if (tasksJson != null) {
                for (i in 0 until tasksJson.length()) {
                    val obj = tasksJson.optJSONObject(i) ?: continue
                    add(
                        RawSeedTask(
                            title = obj.optStringOrNull("title"),
                            description = obj.optStringOrNull("description"),
                            priority = obj.optStringOrNull("priority"),
                            isCompleted = if (obj.has("isCompleted")) obj.optBoolean("isCompleted") else null,
                            category = obj.optStringOrNull("category"),
                            createdAt = obj.optStringOrNull("createdAt")
                        )
                    )
                }
            }
        }
        return SeedFile(categories, tasks)
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) optString(key) else null
}
