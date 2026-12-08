package com.solrac.aistudio.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ProductionScenesScreen(context: Context, projectId: String, characterRevision: Int = 0) {
    var refresh by remember(projectId) { mutableStateOf(0) }
    val scenes = remember(projectId, refresh) { ProductionSceneStore.scenes(context, projectId) }
    val characterList = remember(projectId, refresh, characterRevision) {
        ProductionCharacterStore.characters(context, projectId)
    }
    var editing by remember(projectId) { mutableStateOf<ProductionScene?>(null) }
    var deleting by remember(projectId) { mutableStateOf<ProductionScene?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("Escenas", style = MaterialTheme.typography.titleLarge)
                Text("${scenes.size} escenas en esta producción", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = {
                editing = ProductionSceneStore.create(context, projectId)
                refresh++
            }) { Text("Nueva escena") }
        }

        if (scenes.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Text("Todavía no hay escenas. Crea la primera para comenzar a organizar la producción.",
                    Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            scenes.forEach { scene ->
                val linkedNames = characterList.filter { it.id in scene.characterIds }.joinToString { it.name }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (scene.visualImagePath.isNotBlank()) ProjectImagePreview(context, scene.visualImagePath)
                        Text("Escena ${scene.number}: ${scene.title}", style = MaterialTheme.typography.titleMedium)
                        Text(scene.status, color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium)
                        if (scene.description.isNotBlank()) Text(scene.description, style = MaterialTheme.typography.bodySmall)
                        if (linkedNames.isNotBlank()) Text("Fichas vinculadas: $linkedNames", style = MaterialTheme.typography.bodySmall)
                        if (scene.characters.isNotBlank()) Text("Notas de personajes: ${scene.characters}", style = MaterialTheme.typography.bodySmall)
                        if (scene.referenceImage.isNotBlank()) Text("Referencia: ${scene.referenceImage}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { editing = scene }) { Text("Editar") }
                            TextButton(onClick = { deleting = scene }) { Text("Eliminar") }
                        }
                    }
                }
            }
        }
    }

    editing?.let { scene ->
        SceneEditorDialog(
            context = context,
            projectId = projectId,
            scene = scene,
            availableCharacters = characterList,
            onDismiss = { editing = null },
            onSave = {
                if (scene.visualImagePath != it.visualImagePath) {
                    ProjectImageStore.delete(context, scene.visualImagePath)
                }
                ProductionSceneStore.save(context, projectId, it)
                editing = null
                refresh++
            }
        )
    }

    deleting?.let { scene ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Eliminar escena") },
            text = { Text("¿Eliminar la escena ${scene.number}: ${scene.title}?") },
            confirmButton = {
                TextButton(onClick = {
                    ProductionSceneStore.delete(context, projectId, scene.id)
                    ProjectImageStore.delete(context, scene.visualImagePath)
                    deleting = null
                    refresh++
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun SceneEditorDialog(
    context: Context,
    projectId: String,
    scene: ProductionScene,
    availableCharacters: List<ProductionCharacter>,
    onDismiss: () -> Unit,
    onSave: (ProductionScene) -> Unit
) {
    var title by remember(scene.id) { mutableStateOf(scene.title) }
    var description by remember(scene.id) { mutableStateOf(scene.description) }
    var characterNotes by remember(scene.id) { mutableStateOf(scene.characters) }
    var dialogue by remember(scene.id) { mutableStateOf(scene.dialogue) }
    var reference by remember(scene.id) { mutableStateOf(scene.referenceImage) }
    var imagePath by remember(scene.id) { mutableStateOf(scene.visualImagePath) }
    var status by remember(scene.id) { mutableStateOf(scene.status) }
    var selectedCharacterIds by remember(scene.id) { mutableStateOf(scene.characterIds.toSet()) }
    var statusMenu by remember { mutableStateOf(false) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val previous = imagePath
                imagePath = ProjectImageStore.copyIntoProject(context, projectId, uri)
                if (previous != scene.visualImagePath) ProjectImageStore.delete(context, previous)
            } catch (error: Exception) {
                Toast.makeText(context, error.message ?: "No se pudo guardar la imagen", Toast.LENGTH_LONG).show()
            }
        }
    }
    val statuses = listOf("Idea", "Guion", "Lista para producir", "En producción", "Revisión", "Aprobada")

    AlertDialog(
        onDismissRequest = {
            if (imagePath != scene.visualImagePath) ProjectImageStore.delete(context, imagePath)
            onDismiss()
        },
        title = { Text("Editar escena ${scene.number}") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (imagePath.isNotBlank()) ProjectImagePreview(context, imagePath)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { imagePicker.launch("image/*") }) {
                        Text(if (imagePath.isBlank()) "Elegir imagen" else "Cambiar imagen")
                    }
                    if (imagePath.isNotBlank()) {
                        TextButton(onClick = { imagePath = "" }) { Text("Quitar") }
                    }
                }
                Text("Referencia visual guardada localmente en este proyecto.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(title, { title = it }, label = { Text("Título") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("Descripción y acción") },
                    minLines = 2, modifier = Modifier.fillMaxWidth())
                if (availableCharacters.isNotEmpty()) {
                    Text("Vincular fichas de personajes", style = MaterialTheme.typography.labelLarge)
                    availableCharacters.forEach { character ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = character.id in selectedCharacterIds,
                                onCheckedChange = { checked ->
                                    selectedCharacterIds = if (checked) selectedCharacterIds + character.id
                                    else selectedCharacterIds - character.id
                                }
                            )
                            Text(character.name)
                        }
                    }
                } else {
                    Text("Primero crea fichas en la sección Personajes para poder vincularlas.",
                        style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(characterNotes, { characterNotes = it },
                    label = { Text("Notas adicionales de personajes") }, minLines = 2,
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(dialogue, { dialogue = it }, label = { Text("Diálogos y narración") },
                    minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(reference, { reference = it },
                    label = { Text("Referencia adicional (URL o nota)") },
                    modifier = Modifier.fillMaxWidth())
                Text("Estado", style = MaterialTheme.typography.labelMedium)
                OutlinedButton(onClick = { statusMenu = true }) { Text(status) }
                DropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                    statuses.forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = {
                            status = option
                            statusMenu = false
                        })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(scene.copy(
                    title = title.trim().ifBlank { "Escena ${scene.number}" },
                    description = description,
                    characters = characterNotes,
                    dialogue = dialogue,
                    referenceImage = reference,
                    status = status,
                    characterIds = selectedCharacterIds.toList(),
                    visualImagePath = imagePath
                ))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = {
            if (imagePath != scene.visualImagePath) ProjectImageStore.delete(context, imagePath)
            onDismiss()
        }) { Text("Cancelar") } }
    )
}
