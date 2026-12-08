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
import androidx.compose.material3.MaterialTheme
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

@Composable
fun ProductionCharactersScreen(
    context: Context,
    projectId: String,
    onCharactersChanged: () -> Unit = {}
) {
    var refresh by remember(projectId) { mutableStateOf(0) }
    val characters = remember(projectId, refresh) {
        ProductionCharacterStore.characters(context, projectId)
    }
    var editing by remember(projectId) { mutableStateOf<ProductionCharacter?>(null) }
    var deleting by remember(projectId) { mutableStateOf<ProductionCharacter?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("Personajes", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${characters.size} fichas en esta producción",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = {
                editing = ProductionCharacterStore.create(context, projectId)
                refresh++
            }) { Text("Nuevo personaje") }
        }

        if (characters.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Text(
                    "Crea fichas para definir apariencia, personalidad, vestuario, voz y una imagen de referencia.",
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            characters.forEach { character ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (character.visualImagePath.isNotBlank()) {
                            ProjectImagePreview(context, character.visualImagePath)
                        }
                        Text(character.name, style = MaterialTheme.typography.titleMedium)
                        if (character.ageAndRole.isNotBlank()) Text(character.ageAndRole, style = MaterialTheme.typography.labelMedium)
                        if (character.appearance.isNotBlank()) Text("Apariencia: ${character.appearance}", style = MaterialTheme.typography.bodySmall)
                        if (character.wardrobe.isNotBlank()) Text("Vestuario: ${character.wardrobe}", style = MaterialTheme.typography.bodySmall)
                        if (character.voice.isNotBlank()) Text("Voz: ${character.voice}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { editing = character }) { Text("Editar") }
                            TextButton(onClick = { deleting = character }) { Text("Eliminar") }
                        }
                    }
                }
            }
        }
    }

    editing?.let { character ->
        CharacterEditorDialog(
            context = context,
            projectId = projectId,
            character = character,
            onDismiss = { editing = null },
            onSave = {
                if (character.visualImagePath != it.visualImagePath) {
                    ProjectImageStore.delete(context, character.visualImagePath)
                }
                ProductionCharacterStore.save(context, projectId, it)
                editing = null
                refresh++
                onCharactersChanged()
            }
        )
    }

    deleting?.let { character ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Eliminar personaje") },
            text = { Text("¿Eliminar la ficha de ${character.name}? También se eliminará su imagen guardada.") },
            confirmButton = {
                TextButton(onClick = {
                    ProductionCharacterStore.delete(context, projectId, character.id)
                    ProjectImageStore.delete(context, character.visualImagePath)
                    deleting = null
                    refresh++
                    onCharactersChanged()
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun CharacterEditorDialog(
    context: Context,
    projectId: String,
    character: ProductionCharacter,
    onDismiss: () -> Unit,
    onSave: (ProductionCharacter) -> Unit
) {
    var name by remember(character.id) { mutableStateOf(character.name) }
    var ageAndRole by remember(character.id) { mutableStateOf(character.ageAndRole) }
    var appearance by remember(character.id) { mutableStateOf(character.appearance) }
    var personality by remember(character.id) { mutableStateOf(character.personality) }
    var wardrobe by remember(character.id) { mutableStateOf(character.wardrobe) }
    var voice by remember(character.id) { mutableStateOf(character.voice) }
    var reference by remember(character.id) { mutableStateOf(character.visualReference) }
    var continuity by remember(character.id) { mutableStateOf(character.continuityNotes) }
    var imagePath by remember(character.id) { mutableStateOf(character.visualImagePath) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val previous = imagePath
                imagePath = ProjectImageStore.copyIntoProject(context, projectId, uri)
                if (previous != character.visualImagePath) ProjectImageStore.delete(context, previous)
            } catch (error: Exception) {
                Toast.makeText(context, error.message ?: "No se pudo guardar la imagen", Toast.LENGTH_LONG).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (imagePath != character.visualImagePath) ProjectImageStore.delete(context, imagePath)
            onDismiss()
        },
        title = { Text("Ficha de personaje") },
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
                Text("La imagen se copia al almacenamiento privado de este proyecto.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(ageAndRole, { ageAndRole = it }, label = { Text("Edad y papel en la historia") })
                OutlinedTextField(appearance, { appearance = it }, label = { Text("Apariencia física") }, minLines = 2)
                OutlinedTextField(personality, { personality = it }, label = { Text("Personalidad") }, minLines = 2)
                OutlinedTextField(wardrobe, { wardrobe = it }, label = { Text("Vestuario y accesorios") }, minLines = 2)
                OutlinedTextField(voice, { voice = it }, label = { Text("Descripción de voz") }, minLines = 2)
                OutlinedTextField(reference, { reference = it }, label = { Text("Referencia adicional (URL o nota)") })
                OutlinedTextField(continuity, { continuity = it }, label = { Text("Reglas de continuidad") }, minLines = 2)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(character.copy(
                    name = name.trim().ifBlank { "Personaje" },
                    ageAndRole = ageAndRole,
                    appearance = appearance,
                    personality = personality,
                    wardrobe = wardrobe,
                    voice = voice,
                    visualReference = reference,
                    continuityNotes = continuity,
                    visualImagePath = imagePath
                ))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = {
            if (imagePath != character.visualImagePath) ProjectImageStore.delete(context, imagePath)
            onDismiss()
        }) { Text("Cancelar") } }
    )
}
