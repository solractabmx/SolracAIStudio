package com.solrac.aistudio.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.ImageView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ProjectImageStore {
    private const val MAX_IMAGE_BYTES = 15L * 1024L * 1024L

    fun copyIntoProject(context: Context, projectId: String, uri: Uri): String {
        require(projectId.matches(Regex("[A-Za-z0-9._-]+"))) { "Identificador de proyecto no válido" }
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        require(mime.startsWith("image/")) { "Selecciona un archivo de imagen" }
        val extension = when (mime.lowercase()) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/heic", "image/heif" -> "heic"
            else -> "img"
        }
        val directory = File(context.filesDir, "production_media/$projectId")
        if (!directory.exists() && !directory.mkdirs()) {
            throw IllegalStateException("No se pudo crear la carpeta de imágenes")
        }
        val target = File(directory, "${UUID.randomUUID()}.$extension")
        try {
            val input = resolver.openInputStream(uri)
                ?: throw IllegalStateException("No se pudo abrir la imagen seleccionada")
            input.use { source ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_IMAGE_BYTES) { "La imagen supera el límite de 15 MB" }
                        output.write(buffer, 0, count)
                    }
                }
            }
            return "production_media/$projectId/${target.name}"
        } catch (error: Exception) {
            target.delete()
            throw error
        }
    }


    fun copyBytesIntoProject(context: Context, projectId: String, fileName: String, bytes: ByteArray): String {
        require(projectId.matches(Regex("[A-Za-z0-9._-]+"))) { "Identificador de proyecto no válido" }
        require(fileName.matches(Regex("[A-Za-z0-9._-]{1,100}"))) { "Nombre de imagen no válido" }
        require(bytes.isNotEmpty() && bytes.size <= MAX_IMAGE_BYTES) { "La imagen supera el límite de 15 MB o está vacía" }
        val directory = File(context.filesDir, "production_media/$projectId")
        if (!directory.exists() && !directory.mkdirs()) throw IllegalStateException("No se pudo crear la carpeta de imágenes")
        val extension = fileName.substringAfterLast('.', "img").takeIf { it.matches(Regex("[A-Za-z0-9]{1,8}")) } ?: "img"
        val target = File(directory, "\${UUID.randomUUID()}.$extension")
        FileOutputStream(target).use { it.write(bytes) }
        return "production_media/$projectId/\${target.name}"
    }

    fun resolve(context: Context, relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.contains("..")) return null
        val root = File(context.filesDir, "production_media").canonicalFile
        val file = File(context.filesDir, relativePath).canonicalFile
        return file.takeIf { it.path.startsWith(root.path + File.separator) && it.isFile }
    }

    fun delete(context: Context, relativePath: String) {
        resolve(context, relativePath)?.delete()
    }

    fun deleteProject(context: Context, projectId: String) {
        if (!projectId.matches(Regex("[A-Za-z0-9._-]+"))) return
        File(context.filesDir, "production_media/$projectId").deleteRecursively()
    }
}

@Composable
fun ProjectImagePreview(
    context: Context,
    relativePath: String,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(relativePath) {
        ProjectImageStore.resolve(context, relativePath)?.let { file ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1200) {
                sample *= 2
            }
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }
    }
    if (bitmap != null) {
        AndroidView(
            modifier = modifier.fillMaxWidth().heightIn(max = 240.dp),
            factory = { viewContext ->
                ImageView(viewContext).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    adjustViewBounds = true
                }
            },
            update = { it.setImageBitmap(bitmap) }
        )
    }
}
