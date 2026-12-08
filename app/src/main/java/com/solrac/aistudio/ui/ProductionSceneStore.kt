package com.solrac.aistudio.ui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ProductionScene(
    val id: String,
    val number: Int,
    val title: String,
    val description: String,
    val characters: String,
    val dialogue: String,
    val referenceImage: String,
    val status: String,
    val characterIds: List<String> = emptyList(),
    val visualImagePath: String = ""
)

object ProductionSceneStore {
    private const val PREFS = "production_scenes"

    private fun key(projectId: String) = "scenes_$projectId"

    fun scenes(context: Context, projectId: String): List<ProductionScene> {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(projectId), null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                ProductionScene(
                    id = id,
                    number = item.optInt("number", index + 1),
                    title = item.optString("title"),
                    description = item.optString("description"),
                    characters = item.optString("characters"),
                    dialogue = item.optString("dialogue"),
                    referenceImage = item.optString("referenceImage"),
                    status = item.optString("status", "Idea"),
                    characterIds = item.optJSONArray("characterIds")?.let { ids -> (0 until ids.length()).map { ids.optString(it) } } ?: emptyList(),
                    visualImagePath = item.optString("visualImagePath")
                )
            }.sortedBy { it.number }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, projectId: String, scene: ProductionScene) {
        val all = scenes(context, projectId).toMutableList()
        val index = all.indexOfFirst { it.id == scene.id }
        if (index >= 0) all[index] = scene else all.add(scene)
        persist(context, projectId, all.sortedBy { it.number })
    }

    fun create(context: Context, projectId: String): ProductionScene {
        val all = scenes(context, projectId)
        val scene = ProductionScene(
            id = UUID.randomUUID().toString(),
            number = (all.maxOfOrNull { it.number } ?: 0) + 1,
            title = "Nueva escena",
            description = "",
            characters = "",
            dialogue = "",
            referenceImage = "",
            status = "Idea"
        )
        persist(context, projectId, all + scene)
        return scene
    }

    fun delete(context: Context, projectId: String, sceneId: String) {
        persist(context, projectId, scenes(context, projectId).filterNot { it.id == sceneId })
    }

    fun exportScenes(context: Context, projectId: String): JSONArray {
        val result = JSONArray()
        scenes(context, projectId).forEach { scene ->
            result.put(JSONObject().apply {
                put("id", scene.id)
                put("number", scene.number)
                put("title", scene.title)
                put("description", scene.description)
                put("characters", scene.characters)
                put("dialogue", scene.dialogue)
                put("referenceImage", scene.referenceImage)
                put("status", scene.status)
                put("characterIds", JSONArray(scene.characterIds))
            })
        }
        return result
    }

    fun importScenes(context: Context, projectId: String, array: JSONArray?, characterIdMap: Map<String, String> = emptyMap()) {
        if (array == null) return
        val imported = (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            ProductionScene(
                id = item.optString("id").takeIf { it.matches(Regex("[0-9a-fA-F-]{36}")) } ?: UUID.randomUUID().toString(),
                number = index + 1,
                title = item.optString("title", "Escena ${index + 1}"),
                description = item.optString("description"),
                characters = item.optString("characters"),
                dialogue = item.optString("dialogue"),
                referenceImage = item.optString("referenceImage"),
                status = item.optString("status", "Idea"),
                characterIds = item.optJSONArray("characterIds")?.let { ids ->
                    (0 until ids.length()).mapNotNull { characterIdMap[ids.optString(it)] }
                } ?: emptyList(),
                visualImagePath = item.optString("visualImagePath")
            )
        }
        persist(context, projectId, imported)
    }

    private fun persist(context: Context, projectId: String, scenes: List<ProductionScene>) {
        val array = JSONArray()
        scenes.forEach { scene ->
            array.put(JSONObject().apply {
                put("id", scene.id)
                put("number", scene.number)
                put("title", scene.title)
                put("description", scene.description)
                put("characters", scene.characters)
                put("dialogue", scene.dialogue)
                put("referenceImage", scene.referenceImage)
                put("status", scene.status)
                put("characterIds", JSONArray(scene.characterIds))
                put("visualImagePath", scene.visualImagePath)
            })
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(key(projectId), array.toString()).apply()
    }
}
