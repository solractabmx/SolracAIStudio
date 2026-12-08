package com.solrac.aistudio.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun ProductionBibleScreen() {
    val context = LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    val projects = remember(context, refresh) { ProductionProjectStore.projects(context) }
    val activeProject = remember(context, refresh) { ProductionProjectStore.activeProject(context) }
    var menuExpanded by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf("") }
    var projectName by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = ProductionProjectStore.exportProject(context, activeProject.id)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                    ?: throw IllegalStateException("No se pudo crear el archivo")
                Toast.makeText(context, "Respaldo exportado correctamente", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, error.message ?: "No se pudo exportar el proyecto", Toast.LENGTH_LONG).show()
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException("No se pudo leer el archivo")
                val imported = ProductionProjectStore.importProject(context, json)
                refresh++
                Toast.makeText(context, "Proyecto importado: ${imported.name}", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, error.message ?: "No se pudo importar el respaldo", Toast.LENGTH_LONG).show()
            }
        }
    }


    val zipExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) try {
            context.contentResolver.openOutputStream(uri)?.use { ProductionProjectArchive.export(context, activeProject.id, it) }
                ?: throw IllegalStateException("No se pudo crear el ZIP")
            Toast.makeText(context, "Respaldo ZIP con imágenes exportado", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            Toast.makeText(context, error.message ?: "No se pudo exportar el ZIP", Toast.LENGTH_LONG).show()
        }
    }
    val zipImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) try {
            val imported = context.contentResolver.openInputStream(uri)?.use { ProductionProjectArchive.import(context, it) }
                ?: throw IllegalStateException("No se pudo leer el ZIP")
            refresh++
            Toast.makeText(context, "Proyecto e imágenes importados: \${imported.name}", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            Toast.makeText(context, error.message ?: "No se pudo importar el ZIP", Toast.LENGTH_LONG).show()
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("Proyectos de producción", style = MaterialTheme.typography.titleLarge)
        Text(
            "Cada proyecto mantiene su propia biblia, fichas de personajes, escenas y continuidad.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.padding(top = 4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { menuExpanded = true }, modifier = Modifier.weight(1f)) {
                Text(activeProject.name, maxLines = 1)
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                projects.forEach { project ->
                    DropdownMenuItem(
                        text = { Text(project.name) },
                        onClick = {
                            ProductionProjectStore.setActive(context, project.id)
                            menuExpanded = false
                            refresh++
                        }
                    )
                }
            }
            Button(onClick = {
                projectName = ""
                dialog = "create"
            }) { Text("Nuevo") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                projectName = activeProject.name
                dialog = "rename"
            }) { Text("Renombrar") }
            TextButton(onClick = { dialog = "delete" }, enabled = projects.size > 1) {
                Text("Eliminar")
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val safeName = activeProject.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    exportLauncher.launch("$safeName.solrac.json")
                },
                modifier = Modifier.weight(1f)
            ) { Text("Exportar respaldo") }
            Button(
                onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                modifier = Modifier.weight(1f)
            ) { Text("Importar respaldo") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val safeName = activeProject.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                zipExportLauncher.launch("$safeName.solrac.zip")
            }, modifier = Modifier.weight(1f)) { Text("Exportar ZIP + imágenes") }
            Button(onClick = { zipImportLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                modifier = Modifier.weight(1f)) { Text("Importar ZIP") }
        }
        Text(
            "El JSON conserva los datos y textos. El ZIP incluye la Biblia, personajes, escenas y sus imágenes de referencia para trasladar la producción completa.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        key(activeProject.id) {
            ProductionBibleEditor(context, activeProject.id)
        }
    }

    if (dialog == "create" || dialog == "rename") {
        val creating = dialog == "create"
        AlertDialog(
            onDismissRequest = { dialog = "" },
            title = { Text(if (creating) "Crear proyecto" else "Renombrar proyecto") },
            text = {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    label = { Text("Nombre del proyecto") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (creating) ProductionProjectStore.create(context, projectName)
                    else ProductionProjectStore.rename(context, activeProject.id, projectName)
                    dialog = ""
                    refresh++
                }, enabled = projectName.isNotBlank()) {
                    Text(if (creating) "Crear" else "Guardar")
                }
            },
            dismissButton = { TextButton(onClick = { dialog = "" }) { Text("Cancelar") } }
        )
    }

    if (dialog == "delete") {
        AlertDialog(
            onDismissRequest = { dialog = "" },
            title = { Text("Eliminar proyecto") },
            text = {
                Text("Se eliminará " + activeProject.name + " y su Biblia de producción guardada en este dispositivo. Esta acción no se puede deshacer.")
            },
            confirmButton = {
                TextButton(onClick = {
                    ProductionProjectStore.delete(context, activeProject.id)
                    dialog = ""
                    refresh++
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { dialog = "" }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun ProductionBibleEditor(context: Context, projectId: String) {
    var title by remember(projectId) { mutableStateOf(ProductionProjectStore.readBible(context, projectId, "title")) }
    var premise by remember(projectId) { mutableStateOf(ProductionProjectStore.readBible(context, projectId, "premise")) }
    var characters by remember(projectId) { mutableStateOf(ProductionProjectStore.readBible(context, projectId, "characters")) }
    var locations by remember(projectId) { mutableStateOf(ProductionProjectStore.readBible(context, projectId, "locations")) }
    var visualStyle by remember(projectId) { mutableStateOf(ProductionProjectStore.readBible(context, projectId, "visual_style")) }
    var dialogueStyle by remember(projectId) { mutableStateOf(ProductionProjectStore.readBible(context, projectId, "dialogue_style")) }
    var continuity by remember(projectId) { mutableStateOf(ProductionProjectStore.readBible(context, projectId, "continuity")) }
    var characterRevision by remember(projectId) { mutableStateOf(0) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Biblia de producción", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Memoria local activa. Los cambios se guardan automáticamente y pertenecen únicamente a este proyecto.",
                    style = MaterialTheme.typography.bodySmall
                )
                val savedAt = ProductionProjectStore.bibleUpdatedAt(context, projectId)
                Text(
                    if (savedAt > 0L) "Cambios guardados en este dispositivo." else "Aún no has escrito información.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        BibleField("Título del proyecto", title, "Nombre de la película, serie o producción", true) {
            title = it
            ProductionProjectStore.writeBible(context, projectId, "title", it)
        }
        BibleField("Premisa y sinopsis", premise, "¿De qué trata el proyecto? ¿Cuál es su historia principal?") {
            premise = it
            ProductionProjectStore.writeBible(context, projectId, "premise", it)
        }
        BibleField("Personajes", characters, "Nombres, apariencia, personalidad, vestuario y relaciones.") {
            characters = it
            ProductionProjectStore.writeBible(context, projectId, "characters", it)
        }
        BibleField("Escenarios y lugares", locations, "Describe lugares, épocas, ambientes y elementos que deben mantenerse.") {
            locations = it
            ProductionProjectStore.writeBible(context, projectId, "locations", it)
        }
        BibleField("Estilo visual", visualStyle, "Paleta de colores, iluminación, cámara, formato y referencias estéticas.") {
            visualStyle = it
            ProductionProjectStore.writeBible(context, projectId, "visual_style", it)
        }
        BibleField("Estilo de diálogos y voces", dialogueStyle, "Tono, acentos deseados, ritmo, narrador y características de las voces.") {
            dialogueStyle = it
            ProductionProjectStore.writeBible(context, projectId, "dialogue_style", it)
        }
        BibleField("Reglas de continuidad", continuity, "Detalles que nunca deben cambiar entre escenas, imágenes o clips.") {
            continuity = it
            ProductionProjectStore.writeBible(context, projectId, "continuity", it)
        }
        ProductionCharactersScreen(context, projectId) { characterRevision++ }
        ProductionScenesScreen(context, projectId, characterRevision)
        Text(
            "Privacidad: la Biblia permanece en el almacenamiento privado de la aplicación. Todavía no se envía a ningún servicio ni modelo.",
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
