package com.solrac.aistudio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import android.content.Context

@Composable
fun ProductionScenesScreen(context: Context, projectId: String) {
    var refresh by remember(projectId) { mutableStateOf(0) }
    val scenes = remember(projectId, refresh) { ProductionSceneStore.scenes(context, projectId) }
    var editing by remember(projectId) { mutableStateOf<ProductionScene?>(null) }
    var deleting by remember(projectId) { mutableStateOf<ProductionScene?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("Escenas", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${scenes.size} escenas en esta producción",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = {
                editing = ProductionSceneStore.create(context, projectId)
                refresh++
            }) { Text("Nueva escena") }
        }

        if (scenes.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Text(
                    "Todavía no hay escenas. Crea la primera para comenzar a organizar la producción.",
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            scenes.forEach { scene ->
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "Escena ${scene.number}: ${scene.title}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            scene.status,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium
                        )
                        if (scene.description.isNotBlank()) {
                            Text(scene.description, style = MaterialTheme.typography.bodySmall)
                        }
                        val linkedNames = ProductionCharacterStore.characters(context, projectId)
                            .filter { it.id in scene.characterIds }.joinToString { it.name }
                        if (linkedNames.isNotBlank()) {
                            Text("Fichas vinculadas: $linkedNames", style = MaterialTheme.typography.bodySmall)
                        }
                        if (scene.characters.isNotBlank()) {
                            Text("Personajes: ${scene.characters}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (scene.referenceImage.isNotBlank()) {
                            Text("Referencia: ${scene.referenceImage}", style = MaterialTheme.typography.bodySmall)
                        }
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
            scene = scene,
            onDismiss = { editing = null },
            onSave = {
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
                    deleting = null
                    refresh++
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SceneEditorDialog(
    scene: ProductionScene,
    onDismiss: () -> Unit,
    onSave: (ProductionScene) -> Unit
) {
    var title by remember(scene.id) { mutableStateOf(scene.title) }
    var description by remember(scene.id) { mutableStateOf(scene.description) }
    var characters by remember(scene.id) { mutableStateOf(scene.characters) }
    var dialogue by remember(scene.id) { mutableStateOf(scene.dialogue) }
    var reference by remember(scene.id) { mutableStateOf(scene.referenceImage) }
    var status by remember(scene.id) { mutableStateOf(scene.status) }\n    var selectedCharacterIds by remember(scene.id) { mutableStateOf(scene.characterIds.toSet()) }
    var statusMenu by remember { mutableStateOf(false) }
    val statuses = listOf("Idea", "Guion", "Lista para producir", "En producción", "Revisión", "Aprobada")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar escena ${scene.number}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción y acción") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = characters,
                    onValueChange = { characters = it },
                    label = { Text("Personajes participantes") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = dialogue,
                    onValueChange = { dialogue = it },
                    label = { Text("Diálogos y narración") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("Referencia visual (URL o nota)") },
                    singleLine = true
                )
                Text("Estado", style = MaterialTheme.typography.labelMedium)
                OutlinedButton(onClick = { statusMenu = true }) { Text(status) }
                DropdownMenu(
                    expanded = statusMenu,
                    onDismissRequest = { statusMenu = false }
                ) {
                    statuses.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                status = option
                                statusMenu = false
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        scene.copy(
                            title = title.trim().ifBlank { "Escena ${scene.number}" },
                            description = description,
                            characters = characters,
                            dialogue = dialogue,
                            referenceImage = reference,
                            status = status
                        )
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
