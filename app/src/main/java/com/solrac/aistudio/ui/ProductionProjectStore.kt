package com.solrac.aistudio.ui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ProductionProject(
    val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long
)

object ProductionProjectStore {
    private const val PREFS = "production_projects"
    private const val BIBLE_PREFIX = "bible_"
    private val bibleFields = listOf(
        "title", "premise", "characters", "locations",
        "visual_style", "dialogue_style", "continuity"
    )

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun projects(context: Context): List<ProductionProject> {
        val p = prefs(context)
        val raw = p.getString("projects", null)
        val result = mutableListOf<ProductionProject>()
        if (!raw.isNullOrBlank()) {
            try {
                val array = JSONArray(raw)
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    val name = item.optString("name")
                    if (id.isNotBlank() && name.isNotBlank()) {
                        result += ProductionProject(
                            id, name,
                            item.optLong("createdAt", System.currentTimeMillis()),
                            item.optLong("updatedAt", 0L)
                        )
                    }
                }
            } catch (_: Exception) { }
        }
        if (result.isEmpty()) {
            val now = System.currentTimeMillis()
            result += ProductionProject("default", "Mi primera producción", now, now)
            saveProjects(context, result)
            migrateLegacyBible(context, "default")
        }
        if (result.none { it.id == p.getString("active_project_id", "default") }) {
            p.edit().putString("active_project_id", result.first().id).apply()
        }
        return result
    }

    fun activeProject(context: Context): ProductionProject {
        val all = projects(context)
        val activeId = prefs(context).getString("active_project_id", null)
        return all.firstOrNull { it.id == activeId } ?: all.first()
    }

    fun setActive(context: Context, id: String) {
        if (projects(context).any { it.id == id }) {
            prefs(context).edit().putString("active_project_id", id).apply()
        }
    }

    fun create(context: Context, name: String): ProductionProject? {
        val clean = name.trim().take(80)
        if (clean.isBlank()) return null
        val now = System.currentTimeMillis()
        val project = ProductionProject(UUID.randomUUID().toString(), clean, now, now)
        saveProjects(context, projects(context) + project)
        setActive(context, project.id)
        return project
    }

    fun rename(context: Context, id: String, name: String): Boolean {
        val clean = name.trim().take(80)
        if (clean.isBlank()) return false
        val updated = projects(context).map {
            if (it.id == id) it.copy(name = clean, updatedAt = System.currentTimeMillis()) else it
        }
        saveProjects(context, updated)
        return true
    }

    fun delete(context: Context, id: String): Boolean {
        val all = projects(context)
        if (all.size <= 1 || all.none { it.id == id }) return false
        val remaining = all.filterNot { it.id == id }
        val p = prefs(context)
        val editor = p.edit()
        bibleFields.forEach { editor.remove("${BIBLE_PREFIX}${id}_$it") }
        editor.remove("${BIBLE_PREFIX}${id}_updated_at")
        editor.apply()
        context.applicationContext.getSharedPreferences("production_scenes", Context.MODE_PRIVATE)
            .edit().remove("scenes_${id}").apply()
        saveProjects(context, remaining)
        if (p.getString("active_project_id", null) == id) {
            p.edit().putString("active_project_id", remaining.first().id).apply()
        }
        return true
    }

    fun readBible(context: Context, projectId: String, field: String): String {
        migrateLegacyBible(context, projectId)
        return prefs(context).getString("${BIBLE_PREFIX}${projectId}_$field", "") ?: ""
    }

    fun writeBible(context: Context, projectId: String, field: String, value: String) {
        prefs(context).edit()
            .putString("${BIBLE_PREFIX}${projectId}_$field", value)
            .putLong("${BIBLE_PREFIX}${projectId}_updated_at", System.currentTimeMillis())
            .apply()
    }

    fun bibleUpdatedAt(context: Context, projectId: String): Long =
        prefs(context).getLong("${BIBLE_PREFIX}${projectId}_updated_at", 0L)

    private fun migrateLegacyBible(context: Context, projectId: String) {
        if (projectId != "default") return
        val old = context.applicationContext.getSharedPreferences("production_bible", Context.MODE_PRIVATE)
        val target = prefs(context)
        val marker = "${BIBLE_PREFIX}default_migrated"
        if (target.getBoolean(marker, false)) return
        val editor = target.edit()
        bibleFields.forEach { field ->
            val value = old.getString(field, null)
            if (value != null && !target.contains("${BIBLE_PREFIX}default_$field")) {
                editor.putString("${BIBLE_PREFIX}default_$field", value)
            }
        }
        editor.putLong("${BIBLE_PREFIX}default_updated_at", old.getLong("updated_at", 0L))
        editor.putBoolean(marker, true).apply()
    }

    fun exportProject(context: Context, projectId: String): String {
        val project = projects(context).firstOrNull { it.id == projectId }
            ?: throw IllegalArgumentException("El proyecto ya no existe")
        val bible = JSONObject()
        bibleFields.forEach { field -> bible.put(field, readBible(context, projectId, field)) }
        return JSONObject().apply {
            put("format", "solrac-ai-studio-project")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("project", JSONObject().apply {
                put("name", project.name)
                put("createdAt", project.createdAt)
                put("bible", bible)
            })
        }.toString(2)
    }

    fun importProject(context: Context, jsonText: String): ProductionProject {
        require(jsonText.length <= 5_000_000) { "El respaldo supera el límite de 5 MB" }
        val root = JSONObject(jsonText)
        require(root.optString("format") == "solrac-ai-studio-project") {
            "El archivo no es un respaldo de Solrac AI Studio"
        }
        require(root.optInt("version") == 1) { "La versión del respaldo no es compatible" }
        val source = root.getJSONObject("project")
        val name = source.optString("name").trim().take(80)
        require(name.isNotBlank()) { "El respaldo no contiene un nombre de proyecto" }
        val bible = source.optJSONObject("bible") ?: JSONObject()
        val now = System.currentTimeMillis()
        val imported = ProductionProject(UUID.randomUUID().toString(), name, now, now)
        val all = projects(context)
        val editor = prefs(context).edit()
        bibleFields.forEach { field ->
            editor.putString("${BIBLE_PREFIX}${imported.id}_$field", bible.optString(field, ""))
        }
        editor.putLong("${BIBLE_PREFIX}${imported.id}_updated_at", now)
        editor.putString("active_project_id", imported.id)
        editor.apply()
        saveProjects(context, all + imported)
        return imported
    }

    fun exportProject(context: Context, projectId: String): String {
        val project = projects(context).firstOrNull { it.id == projectId }
            ?: throw IllegalArgumentException("El proyecto ya no existe")
        val bible = JSONObject()
        bibleFields.forEach { field -> bible.put(field, readBible(context, projectId, field)) }
        return JSONObject().apply {
            put("format", "solrac-ai-studio-project")
            put("version", 2)
            put("exportedAt", System.currentTimeMillis())
            put("project", JSONObject().apply {
                put("name", project.name)
                put("createdAt", project.createdAt)
                put("bible", bible)
                put("scenes", ProductionSceneStore.exportScenes(context, projectId))
            })
        }.toString(2)
    }

    fun importProject(context: Context, jsonText: String): ProductionProject {
        require(jsonText.length <= 5_000_000) { "El respaldo supera el límite de 5 MB" }
        val root = JSONObject(jsonText)
        require(root.optString("format") == "solrac-ai-studio-project") {
            "El archivo no es un respaldo de Solrac AI Studio"
        }
        val version = root.optInt("version")
        require(version in 1..2) { "La versión del respaldo no es compatible" }
        val source = root.getJSONObject("project")
        val name = source.optString("name").trim().take(80)
        require(name.isNotBlank()) { "El respaldo no contiene un nombre de proyecto" }
        val bible = source.optJSONObject("bible") ?: JSONObject()
        val now = System.currentTimeMillis()
        val imported = ProductionProject(UUID.randomUUID().toString(), name, now, now)
        val all = projects(context)
        val editor = prefs(context).edit()
        bibleFields.forEach { field ->
            editor.putString("${BIBLE_PREFIX}${imported.id}_$field", bible.optString(field, ""))
        }
        editor.putLong("${BIBLE_PREFIX}${imported.id}_updated_at", now)
        editor.putString("active_project_id", imported.id)
        editor.apply()
        saveProjects(context, all + imported)
        ProductionSceneStore.importScenes(context, imported.id, source.optJSONArray("scenes"))
        return imported
    }

    private fun saveProjects(context: Context, projects: List<ProductionProject>) {
        val array = JSONArray()
        projects.forEach { project ->
            array.put(JSONObject().apply {
                put("id", project.id)
                put("name", project.name)
                put("createdAt", project.createdAt)
                put("updatedAt", project.updatedAt)
            })
        }
        prefs(context).edit().putString("projects", array.toString()).apply()
    }
}
