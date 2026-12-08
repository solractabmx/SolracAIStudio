package com.solrac.aistudio.ai

enum class ModelCategory(val label: String) {
    TEXT("Texto"), IMAGE("Imagen"), VIDEO("Video"), VOICE("Voz")
}

data class ModelInfo(
    val id: String,
    val name: String,
    val category: ModelCategory,
    val format: String,
    val description: String,
    val strength: String,
    val limitation: String,
    val status: String = "Exploración"
)

object ModelCatalog {
    // Fichas informativas; no son enlaces de descarga ni garantía de compatibilidad.
    val models = listOf(
        ModelInfo("qwen-small", "Qwen (familia compacta)", ModelCategory.TEXT, "GGUF / otros",
            "Familia de modelos de lenguaje para instrucciones y planificación.",
            "Opciones pequeñas y cuantizadas.", "La capacidad depende de la variante, cuantización y RAM."),
        ModelInfo("llama-small", "Llama (variantes compactas)", ModelCategory.TEXT, "GGUF / otros",
            "Familia de modelos para generación y revisión de texto.",
            "Ecosistema amplio.", "Revisar licencia y requisitos de cada variante."),
        ModelInfo("stable-diffusion", "Stable Diffusion (familia)", ModelCategory.IMAGE, "Formatos optimizados",
            "Generación de imágenes a partir de instrucciones.",
            "Ecosistema de modelos y estilos.", "La ejecución móvil puede ser lenta y exigir mucha memoria."),
        ModelInfo("piper-tts", "Piper TTS", ModelCategory.VOICE, "ONNX + JSON",
            "Síntesis de voz local mediante modelos de voz descargables.",
            "Enfoque local.", "Cada voz tiene archivo, idioma y licencia propios."),
        ModelInfo("image-video", "Motores Image-to-Video", ModelCategory.VIDEO, "Depende del motor",
            "Animación de imágenes de referencia.",
            "Parte de una referencia visual.", "La ejecución local en Android depende mucho del hardware.")
    )
}
