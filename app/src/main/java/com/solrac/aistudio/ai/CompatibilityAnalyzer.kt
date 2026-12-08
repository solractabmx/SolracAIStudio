package com.solrac.aistudio.ai

enum class CompatibilityLevel(val label: String) {
    RECOMMENDED("Buena base"),
    LIMITED("Posible con limitaciones"),
    UNSUITABLE("Recursos insuficientes")
}

data class ModelCompatibility(
    val level: CompatibilityLevel,
    val explanation: String,
    val minimumRamGb: Int,
    val suggestedFreeStorageGb: Int
)

object CompatibilityAnalyzer {
    /**
     * Estimaciones conservadoras para orientar la selección.
     * No sustituyen los requisitos del modelo concreto ni una prueba de ejecución.
     */
    fun analyze(modelId: String, device: DeviceProfile): ModelCompatibility {
        val requirements = when (modelId) {
            "qwen-small" -> Requirements(6, 3, true, "Texto compacto")
            "llama-small" -> Requirements(6, 4, true, "Texto compacto")
            "stable-diffusion" -> Requirements(8, 6, true, "Generación de imagen")
            "piper-tts" -> Requirements(3, 1, false, "Síntesis de voz")
            "image-video" -> Requirements(12, 10, true, "Generación de video")
            else -> Requirements(8, 4, false, "Modelo sin perfil")
        }

        val ramEnough = device.totalRamGb >= requirements.ramGb
        val storageEnough = device.freeStorageGb >= requirements.storageGb
        val abiEnough = !requirements.needs64Bit || device.has64BitAbi

        val level = when {
            !ramEnough || !storageEnough || !abiEnough -> CompatibilityLevel.UNSUITABLE
            device.availableRamGb < 1.0 -> CompatibilityLevel.LIMITED
            else -> CompatibilityLevel.RECOMMENDED
        }

        val explanation = when {
            !abiEnough -> "El perfil requiere ABI de 64 bits; no se detectó una compatible."
            !ramEnough -> "Se estiman al menos ${requirements.ramGb} GB de RAM total para esta categoría."
            !storageEnough -> "Conviene disponer de al menos ${requirements.storageGb} GB libres para archivos y temporales."
            device.availableRamGb < 1.0 -> "La RAM libre está baja ahora mismo. Cierra otras apps y vuelve a comprobar."
            else -> "El dispositivo cumple los mínimos orientativos de esta categoría. La variante real puede exigir más."
        }

        return ModelCompatibility(level, explanation, requirements.ramGb, requirements.storageGb)
    }

    private data class Requirements(
        val ramGb: Int,
        val storageGb: Int,
        val needs64Bit: Boolean,
        val label: String
    )
}
