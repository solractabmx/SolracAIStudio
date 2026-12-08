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
 * Antes de producción hay que añadir descarga reanudable, cuotas, cancelación y catálogo firmado.
 */
class ModelDownloadManager(context: Context) {
    private val modelDir = File(context.filesDir, "models").apply { mkdirs() }

    suspend fun download(modelId: String, sourceUrl: String, expectedSha256: String? = null): File =
        withContext(Dispatchers.IO) {
            require(sourceUrl.startsWith("https://")) { "Solo se permiten fuentes HTTPS." }
            require(modelId.matches(Regex("[A-Za-z0-9._-]+"))) { "Identificador inválido." }
            val target = File(modelDir, "$modelId.model")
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
                    check(sha256(temp).equals(it, ignoreCase = true)) { "SHA-256 no coincide." }
                }
                check(temp.renameTo(target)) { "No se pudo finalizar la descarga." }
                target
            } catch (error: Exception) {
                temp.delete()
                throw error
            } finally {
                connection.disconnect()
            }
        }

    fun delete(modelId: String): Boolean {
        require(modelId.matches(Regex("[A-Za-z0-9._-]+")))
        return File(modelDir, "$modelId.model").delete()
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
