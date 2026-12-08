package com.solrac.aistudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.solrac.aistudio.ai.ModelCatalog
import com.solrac.aistudio.ai.ModelCategory
import com.solrac.aistudio.ai.ModelInfo
import com.solrac.aistudio.ui.ModelLibraryScreen
import com.solrac.aistudio.ui.StudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StudioTheme { StudioApp() } }
    }
}

private enum class Screen(val label: String, val icon: ImageVector) {
    HOME("Inicio", Icons.Default.Home),
    MODELS("Modelos", Icons.Default.Memory),
    WORKSPACES("Sesiones", Icons.Default.Workspaces),
    SYNC("Sincronizar", Icons.Default.Sync),
    TESTS("Pruebas", Icons.Default.Science),
    SETTINGS("Ajustes", Icons.Default.Settings)
}

@Composable
private fun StudioApp() {
    var screen by remember { mutableStateOf(Screen.HOME) }
    Scaffold(bottomBar = {
        NavigationBar {
            listOf(Screen.HOME, Screen.MODELS, Screen.WORKSPACES, Screen.SYNC, Screen.TESTS).forEach {
                NavigationBarItem(
                    selected = screen == it,
                    onClick = { screen = it },
                    icon = { Icon(it.icon, contentDescription = it.label) },
                    label = { Text(it.label) }
                )
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Movie, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("SOLRAC AI STUDIO", style = MaterialTheme.typography.titleLarge)
                    Text("Estudio audiovisual modular", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { screen = Screen.SETTINGS }) {
                    Icon(Icons.Default.Settings, contentDescription = "Ajustes")
                }
            }
            when (screen) {
                Screen.HOME -> HomeScreen({ screen = Screen.MODELS }, { screen = Screen.WORKSPACES }, { screen = Screen.TESTS })
                Screen.MODELS -> ModelLibraryScreen()
                Screen.WORKSPACES -> WorkspacesScreen()
                Screen.SYNC -> SyncScreen()
                Screen.TESTS -> TestsScreen()
                Screen.SETTINGS -> SettingsScreen()
            }
        }
    }
}

@Composable
private fun HomeScreen(onModels: () -> Unit, onSessions: () -> Unit, onTests: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Tu estudio creativo", style = MaterialTheme.typography.headlineMedium)
            Text("Organiza modelos locales y construye proyectos audiovisuales con IA.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { Card {
            Column(Modifier.padding(16.dp)) {
                Text("Estado del proyecto", style = MaterialTheme.typography.titleMedium)
                Text("Base instalada · Motores aún no conectados")
                Text("Los modelos se instalan por separado; no vienen dentro del APK.",
                    style = MaterialTheme.typography.bodySmall)
            }
        } }
        item { ActionCard("Centro de modelos", "Explora fichas y compatibilidad.", Icons.Default.Memory, onModels) }
        item { ActionCard("Sesiones especializadas", "Texto, imagen, video y voz.", Icons.Default.Workspaces, onSessions) }
        item { ActionCard("Banco de pruebas", "Pruebas individuales y colaborativas.", Icons.Default.Science, onTests) }
    }
}

@Composable
private fun ActionCard(title: String, description: String, icon: ImageVector, onClick: () -> Unit) {
    Card(onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, null)
        }
    }
}

@Composable
private fun ModelsScreen() {
    var category by remember { mutableStateOf<ModelCategory?>(null) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("Biblioteca de modelos", style = MaterialTheme.typography.headlineSmall)
        Text("Fichas de referencia. Las descargas se activarán al verificar fuentes, licencias y hashes.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = category == null, onClick = { category = null }, label = { Text("Todos") })
            ModelCategory.values().forEach { type ->
                FilterChip(selected = category == type, onClick = { category = type }, label = { Text(type.label) })
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
            items(ModelCatalog.models.filter { category == null || it.category == category }) { model ->
                ModelCard(model)
            }
        }
    }
}

@Composable
private fun ModelCard(model: ModelInfo) {
    Card {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(model.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                AssistChip(onClick = {}, label = { Text(model.status) })
            }
            Text("${model.category.label} · ${model.format}", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            Text(model.description)
            Text("Ventaja: ${model.strength}", style = MaterialTheme.typography.bodySmall)
            Text("Limitación: ${model.limitation}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Enlace oficial pendiente de verificación · No descargable todavía",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun WorkspacesScreen() {
    val entries = listOf(
        "Text Studio" to "Guiones, investigación y planificación",
        "Image Studio" to "Personajes, escenarios y referencias",
        "Video Studio" to "Animación y clips",
        "Voice Studio" to "Narración y diálogos"
    )
    LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Sesiones especializadas", style = MaterialTheme.typography.headlineSmall) }
        items(entries) { (title, description) ->
            Card {
                Column(Modifier.padding(16.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(description, style = MaterialTheme.typography.bodySmall)
                    Text("Sin motores asignados", color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun SyncScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Sincronización del proyecto", style = MaterialTheme.typography.headlineSmall)
        Text("El coordinador compartirá guion maestro, personajes, escenas, diálogos y reglas de continuidad.")
        Card {
            Column(Modifier.padding(16.dp)) {
                Text("AI Orchestrator", style = MaterialTheme.typography.titleMedium)
                Text("Pendiente de conectar motores y memoria de proyecto.")
            }
        }
        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Sync, null)
            Spacer(Modifier.width(8.dp))
            Text("Sincronizar (requiere motores)")
        }
        Text("No fusiona los modelos: coordina tareas, comparte contexto y valida resultados.",
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TestsScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Banco de pruebas", style = MaterialTheme.typography.headlineSmall)
        Card {
            Column(Modifier.padding(16.dp)) {
                Text("Prueba individual", style = MaterialTheme.typography.titleMedium)
                Text("Medirá carga, latencia, memoria, estabilidad y calidad de salida.")
                Button(onClick = {}, enabled = false) { Text("Elegir modelo") }
            }
        }
        Card {
            Column(Modifier.padding(16.dp)) {
                Text("Prueba grupal", style = MaterialTheme.typography.titleMedium)
                Text("Evaluará el flujo entre texto, imagen, video y voz con un guion común.")
                Button(onClick = {}, enabled = false) { Text("Crear prueba colaborativa") }
            }
        }
        Text("Las pruebas se habilitarán al integrar adaptadores reales.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SettingsScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Ajustes", style = MaterialTheme.typography.headlineSmall)
        Text("Gestión automática y manual")
        Text("• Recomendaciones de compatibilidad")
        Text("• Selección manual de motores")
        Text("• Preferencia CPU / GPU / NPU")
        Text("• Límites de memoria y almacenamiento")
        Text("Las opciones se conectarán progresivamente a los motores.")
    }
}
