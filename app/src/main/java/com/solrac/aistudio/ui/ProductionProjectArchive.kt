package com.solrac.aistudio.ui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object ProductionProjectArchive {
    private const val MAX_ARCHIVE_BYTES = 100L * 1024L * 1024L
    private const val MAX_ENTRIES = 600
    private const val MAX_IMAGE_BYTES = 15L * 1024L * 1024L
    private const val MAX_JSON_BYTES = 5L * 1024L * 1024L

    fun export(context: Context, projectId: String, output: OutputStream) {
        val root = JSONObject(ProductionProjectStore.exportProject(context, projectId))
        val project = root.getJSONObject("project")
        val media = JSONArray()

        val characterRecords = project.optJSONArray("characters") ?: JSONArray()
        val charactersById = ProductionCharacterStore.characters(context, projectId).associateBy { it.id }
        for (i in 0 until characterRecords.length()) {
            val record = characterRecords.optJSONObject(i) ?: continue
            val character = charactersById[record.optString("id")] ?: continue
            addMedia(context, record, "character", character.id, character.visualImagePath, media)
        }

        val sceneRecords = project.optJSONArray("scenes") ?: JSONArray()
        val scenesById = ProductionSceneStore.scenes(context, projectId).associateBy { it.id }
        for (i in 0 until sceneRecords.length()) {
            val record = sceneRecords.optJSONObject(i) ?: continue
            val scene = scenesById[record.optString("id")] ?: continue
            addMedia(context, record, "scene", scene.id, scene.visualImagePath, media)
        }

        root.put("archiveFormat", "solrac-ai-studio-archive")
        root.put("media", media)

        ZipOutputStream(output).use { zip ->
            var archiveBytes = 0L
            for (i in 0 until media.length()) {
                val item = media.getJSONObject(i)
                val file = ProjectImageStore.resolve(context, item.getString("sourcePath")) ?: continue
                require(file.length() <= MAX_IMAGE_BYTES) { "Una imagen supera el límite de 15 MB" }
                archiveBytes += file.length()
                require(archiveBytes <= MAX_ARCHIVE_BYTES) { "El respaldo supera el límite de 100 MB" }
                zip.putNextEntry(ZipEntry(item.getString("entry")))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                item.remove("sourcePath")
            }

            val jsonBytes = root.toString().toByteArray(Charsets.UTF_8)
            require(archiveBytes + jsonBytes.size <= MAX_ARCHIVE_BYTES) {
                "El respaldo supera el límite de 100 MB"
            }
            zip.putNextEntry(ZipEntry("project.json"))
            zip.write(jsonBytes)
            zip.closeEntry()
            zip.finish()
        }
    }

    private fun addMedia(
        context: Context,
        record: JSONObject,
        type: String,
        id: String,
        sourcePath: String,
        media: JSONArray
    ) {
        if (sourcePath.isBlank() || ProjectImageStore.resolve(context, sourcePath) == null) return
        val fileName = sourcePath.substringAfterLast('/')
        if (!fileName.matches(Regex("[A-Za-z0-9._-]{1,120}"))) return
        val entry = "media/$type-$id-$fileName"
        record.put("visualImagePath", "")
        media.put(JSONObject().apply {
            put("type", type)
            put("id", id)
            put("entry", entry)
            put("sourcePath", sourcePath)
        })
    }

    fun import(context: Context, input: InputStream): ProductionProject {
        val entries = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L

        ZipInputStream(input).use { zip ->
            var entryCount = 0
            while (true) {
                val entry = zip.nextEntry ?: break
                entryCount++
                require(entryCount <= MAX_ENTRIES) { "El ZIP contiene demasiados archivos" }
                require(!entry.isDirectory &&
                    !entry.name.startsWith("/") &&
                    !entry.name.contains("..") &&
                    entry.name.matches(Regex("[A-Za-z0-9._/-]{1,180}"))) {
                    "El ZIP contiene una ruta no permitida"
                }
                require(entry.name == "project.json" ||
                    entry.name.matches(Regex("media/[A-Za-z0-9._/-]{1,160}"))) {
                    "El ZIP contiene un archivo no reconocido"
                }

                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var entryBytes = 0L
                while (true) {
                    val count = zip.read(chunk)
                    if (count < 0) break
                    entryBytes += count
                    totalBytes += count
                    require(totalBytes <= MAX_ARCHIVE_BYTES) { "El ZIP supera el límite de 100 MB" }
                    if (entry.name != "project.json") {
                        require(entryBytes <= MAX_IMAGE_BYTES) { "Una imagen supera el límite de 15 MB" }
                    } else {
                        require(entryBytes <= MAX_JSON_BYTES) { "Los datos del proyecto superan 5 MB" }
                    }
                    buffer.write(chunk, 0, count)
                }
                require(entries.put(entry.name, buffer.toByteArray()) == null) {
                    "El ZIP contiene archivos duplicados"
                }
                zip.closeEntry()
            }
        }

        val jsonBytes = entries["project.json"]
            ?: throw IllegalArgumentException("El ZIP no contiene project.json")
        val root = JSONObject(String(jsonBytes, Charsets.UTF_8))
        require(root.optString("format") == "solrac-ai-studio-project" &&
            root.optInt("version") in 1..3 &&
            root.optString("archiveFormat") == "solrac-ai-studio-archive") {
            "El archivo no es un respaldo ZIP compatible de Solrac AI Studio"
        }

        val projectId = UUID.randomUUID().toString()
        try {
            val project = root.getJSONObject("project")
            val media = root.optJSONArray("media") ?: JSONArray()

            for (i in 0 until media.length()) {
                val item = media.optJSONObject(i) ?: continue
                val type = item.optString("type")
                require(type == "character" || type == "scene") { "Tipo de imagen no válido" }
                val recordId = item.optString("id")
                require(recordId.matches(Regex("[0-9a-fA-F-]{36}"))) { "Referencia de imagen no válida" }
                val entryName = item.optString("entry")
                require(entryName.matches(Regex("media/[A-Za-z0-9._/-]{1,160}")) &&
                    !entryName.contains("..")) { "Ruta de imagen no válida" }
                val bytes = entries[entryName] ?: continue
                val extension = entryName.substringAfterLast('.', "img").takeIf {
                    it.matches(Regex("[A-Za-z0-9]{1,8}"))
                } ?: "img"
                val localPath = ProjectImageStore.copyBytesIntoProject(
                    context, projectId, "$recordId.$extension", bytes
                )

                val arrayName = if (type == "character") "characters" else "scenes"
                val records = project.optJSONArray(arrayName) ?: JSONArray()
                for (recordIndex in 0 until records.length()) {
                    val record = records.optJSONObject(recordIndex) ?: continue
                    if (record.optString("id") == recordId) {
                        record.put("visualImagePath", localPath)
                        break
                    }
                }
            }

            return ProductionProjectStore.importProject(context, root.toString(), projectId)
        } catch (error: Exception) {
            ProjectImageStore.deleteProject(context, projectId)
            throw error
        }
    }
}
