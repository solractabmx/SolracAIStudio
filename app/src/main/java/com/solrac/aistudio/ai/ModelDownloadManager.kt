package com.solrac.aistudio.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Descargador inicial a almacenamiento privado.
 * Acepta únicamente HTTPS y permite validar SHA-256 cuando el catálogo lo proporciona.
 * No habilita descargas desde fichas sin una fuente verificada.
 */
class ModelDownloadManager(context: Context) {
    private val modelDir = File(context.filesDir, "models").apply { mkdirs() }

    suspend fun download(modelId: String, sourceUrl: String, expectedSha256: String? = null): File =
        withContext(Dispatchers.IO) {
            validateId(modelId)
            require(sourceUrl.startsWith("https://", ignoreCase = true)) {
                "Solo se permiten fuentes HTTPS."
            }
            val target = modelFile(modelId)
            val temp = File(modelDir, "$modelId.download")
            val connection = (URL(sourceUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 60_000
                instanceFollowRedirects = true
            }
            try {
                connection.connect()
                check(connection.responseCode in 200..299) { "Error HTTP ${connection.responseCode}" }
                connection.inputStream.use { input ->
                    temp.outputStream().buffered().use { output -> input.copyTo(output) }
                }
                expectedSha256?.let {
                    require(it.matches(Regex("[A-Fa-f0-9]{64}"))) { "SHA-256 esperado inválido." }
                    check(sha256(temp).equals(it, ignoreCase = true)) { "SHA-256 no coincide." }
                }
                if (target.exists()) check(target.delete()) { "No se pudo reemplazar el modelo anterior." }
                check(temp.renameTo(target)) { "No se pudo finalizar la descarga." }
                target
            } catch (error: Exception) {
                temp.delete()
                throw error
            } finally {
                connection.disconnect()
            }
        }

    fun modelFile(modelId: String): File {
        validateId(modelId)
        return File(modelDir, "$modelId.model")
    }

    fun isInstalled(modelId: String): Boolean = modelFile(modelId).let { it.isFile && it.length() > 0L }

    fun installedModels(): Set<String> = modelDir.listFiles()
        ?.filter { it.isFile && it.extension == "model" && it.length() > 0L }
        ?.map { it.nameWithoutExtension }
        ?.toSet()
        ?: emptySet()

    fun modelSizeBytes(modelId: String): Long = modelFile(modelId).takeIf { it.isFile }?.length() ?: 0L

    fun delete(modelId: String): Boolean {
        val file = modelFile(modelId)
        return !file.exists() || file.delete()
    }

    private fun validateId(modelId: String) {
        require(modelId.matches(Regex("[A-Za-z0-9._-]+"))) { "Identificador inválido." }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
