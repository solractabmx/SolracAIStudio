package com.solrac.aistudio.ui

import android.content.Context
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
                    "Crea fichas para definir la apariencia, personalidad, vestuario y voz de cada personaje.",
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            characters.forEach { character ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
            character = character,
            onDismiss = { editing = null },
            onSave = {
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
            text = { Text("¿Eliminar la ficha de ${character.name}? Las escenas conservarán el nombre escrito, pero se quitará su vínculo con esta ficha.") },
            confirmButton = {
                TextButton(onClick = {
                    ProductionCharacterStore.delete(context, projectId, character.id)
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ficha de personaje") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(ageAndRole, { ageAndRole = it }, label = { Text("Edad y papel en la historia") })
                OutlinedTextField(appearance, { appearance = it }, label = { Text("Apariencia física") }, minLines = 2)
                OutlinedTextField(personality, { personality = it }, label = { Text("Personalidad") }, minLines = 2)
                OutlinedTextField(wardrobe, { wardrobe = it }, label = { Text("Vestuario y accesorios") }, minLines = 2)
                OutlinedTextField(voice, { voice = it }, label = { Text("Descripción de voz") }, minLines = 2)
                OutlinedTextField(reference, { reference = it }, label = { Text("Referencia visual (URL o nota)") })
                OutlinedTextField(continuity, { continuity = it }, label = { Text("Reglas de continuidad") }, minLines = 2)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(character.copy(
                        name = name.trim().ifBlank { "Personaje" },
                        ageAndRole = ageAndRole,
                        appearance = appearance,
                        personality = personality,
                        wardrobe = wardrobe,
                        voice = voice,
                        visualReference = reference,
                        continuityNotes = continuity
                    ))
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
