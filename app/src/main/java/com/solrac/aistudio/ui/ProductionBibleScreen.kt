package com.solrac.aistudio.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private class ProductionBibleStore(context: Context) {
    private val preferences = context.getSharedPreferences("production_bible", Context.MODE_PRIVATE)

    fun read(key: String): String = preferences.getString(key, "") ?: ""

    fun write(key: String, value: String) {
        preferences.edit()
            .putString(key, value)
            .putLong("updated_at", System.currentTimeMillis())
            .apply()
    }

    fun updatedAt(): Long = preferences.getLong("updated_at", 0L)
}

@Composable
fun ProductionBibleScreen() {
    val context = LocalContext.current
    val store = remember(context) { ProductionBibleStore(context.applicationContext) }

    var title by remember(store) { mutableStateOf(store.read("title")) }
    var premise by remember(store) { mutableStateOf(store.read("premise")) }
    var characters by remember(store) { mutableStateOf(store.read("characters")) }
    var locations by remember(store) { mutableStateOf(store.read("locations")) }
    var visualStyle by remember(store) { mutableStateOf(store.read("visual_style")) }
    var dialogueStyle by remember(store) { mutableStateOf(store.read("dialogue_style")) }
    var continuity by remember(store) { mutableStateOf(store.read("continuity")) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Biblia de producción", style = MaterialTheme.typography.headlineSmall)
        Text(
            "La memoria central de tu proyecto. Los cambios se guardan automáticamente en este dispositivo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Memoria local activa", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Este contenido servirá como contexto común para los futuros motores de texto, imagen, video y voz.",
                    style = MaterialTheme.typography.bodySmall
                )
                val savedAt = store.updatedAt()
                Text(
                    if (savedAt > 0L) "Último cambio guardado en este dispositivo." else "Aún no has escrito información.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        BibleField("Título del proyecto", title, "Nombre de la película, serie o producción", true) {
            title = it
            store.write("title", it)
        }
        BibleField("Premisa y sinopsis", premise, "¿De qué trata el proyecto? ¿Cuál es su historia principal?") {
            premise = it
            store.write("premise", it)
        }
        BibleField("Personajes", characters, "Nombres, apariencia, personalidad, edad ficticia, vestuario y relaciones.") {
            characters = it
            store.write("characters", it)
        }
        BibleField("Escenarios y lugares", locations, "Describe lugares, épocas, ambientes y elementos que deben mantenerse.") {
            locations = it
            store.write("locations", it)
        }
        BibleField("Estilo visual", visualStyle, "Paleta de colores, iluminación, cámara, formato y referencias estéticas.") {
            visualStyle = it
            store.write("visual_style", it)
        }
        BibleField("Estilo de diálogos y voces", dialogueStyle, "Tono, acentos deseados, ritmo, narrador y características de las voces.") {
            dialogueStyle = it
            store.write("dialogue_style", it)
        }
        BibleField("Reglas de continuidad", continuity, "Detalles que nunca deben cambiar entre escenas, imágenes o clips.") {
            continuity = it
            store.write("continuity", it)
        }

        Text(
            "Privacidad: la biblia permanece en el almacenamiento privado de la aplicación. Todavía no se envía a ningún servicio ni modelo.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BibleField(
    label: String,
    value: String,
    hint: String,
    singleLine: Boolean = false,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { Text(hint) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        maxLines = if (singleLine) 1 else 7
    )
}
