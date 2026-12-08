package com.solrac.aistudio.ui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ProductionCharacter(
    val id: String,
    val name: String,
    val ageAndRole: String,
    val appearance: String,
    val personality: String,
    val wardrobe: String,
    val voice: String,
    val visualReference: String,
    val continuityNotes: String,
    val visualImagePath: String = ""
)

object ProductionCharacterStore {
    private const val PREFS = "production_characters"
    private fun key(projectId: String) = "characters_$projectId"

    fun characters(context: Context, projectId: String): List<ProductionCharacter> {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(projectId), null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                ProductionCharacter(
                    id = id,
                    name = item.optString("name"),
                    ageAndRole = item.optString("ageAndRole"),
                    appearance = item.optString("appearance"),
                    personality = item.optString("personality"),
                    wardrobe = item.optString("wardrobe"),
                    voice = item.optString("voice"),
                    visualReference = item.optString("visualReference"),
                    continuityNotes = item.optString("continuityNotes"),
                    visualImagePath = item.optString("visualImagePath")
                )
            }.sortedBy { it.name.lowercase() }
        } catch (_: Exception) { emptyList() }
    }

    fun save(context: Context, projectId: String, character: ProductionCharacter) {
        val all = characters(context, projectId).toMutableList()
        val index = all.indexOfFirst { it.id == character.id }
        if (index >= 0) all[index] = character else all.add(character)
        persist(context, projectId, all)
    }

    fun create(context: Context, projectId: String): ProductionCharacter {
        val character = ProductionCharacter(
            id = UUID.randomUUID().toString(),
            name = "Nuevo personaje",
            ageAndRole = "", appearance = "", personality = "", wardrobe = "",
            voice = "", visualReference = "", continuityNotes = "", visualImagePath = ""
        )
        save(context, projectId, character)
        return character
    }

    fun delete(context: Context, projectId: String, characterId: String) {
        persist(context, projectId, characters(context, projectId).filterNot { it.id == characterId })
    }

    fun exportCharacters(context: Context, projectId: String): JSONArray {
        val result = JSONArray()
        characters(context, projectId).forEach { character ->
            result.put(toJson(character).apply { remove("visualImagePath") })
        }
        return result
    }

    fun importCharacters(
        context: Context,
        projectId: String,
        array: JSONArray?
    ): Map<String, String> {
        if (array == null) return emptyMap()
        val remapped = linkedMapOf<String, String>()
        val imported = (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val oldId = item.optString("id")
            val newId = oldId.takeIf { it.matches(Regex("[0-9a-fA-F-]{36}")) } ?: UUID.randomUUID().toString()
            if (oldId.isNotBlank()) remapped[oldId] = newId
            fromJson(item, newId)
        }
        persist(context, projectId, imported)
        return remapped
    }

    private fun toJson(character: ProductionCharacter) = JSONObject().apply {
        put("id", character.id)
        put("name", character.name)
        put("ageAndRole", character.ageAndRole)
        put("appearance", character.appearance)
        put("personality", character.personality)
        put("wardrobe", character.wardrobe)
        put("voice", character.voice)
        put("visualReference", character.visualReference)
        put("continuityNotes", character.continuityNotes)
        put("visualImagePath", character.visualImagePath)
    }

    private fun fromJson(item: JSONObject, id: String) = ProductionCharacter(
        id = id,
        name = item.optString("name", "Personaje"),
        ageAndRole = item.optString("ageAndRole"),
        appearance = item.optString("appearance"),
        personality = item.optString("personality"),
        wardrobe = item.optString("wardrobe"),
        voice = item.optString("voice"),
        visualReference = item.optString("visualReference"),
        continuityNotes = item.optString("continuityNotes"),
        visualImagePath = item.optString("visualImagePath")
    )

    private fun persist(context: Context, projectId: String, characters: List<ProductionCharacter>) {
        val array = JSONArray()
        characters.forEach { array.put(toJson(it)) }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(key(projectId), array.toString()).apply()
    }
}
