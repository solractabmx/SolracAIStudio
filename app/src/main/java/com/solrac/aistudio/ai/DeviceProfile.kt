package com.solrac.aistudio.ai

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import java.util.Locale

data class DeviceProfile(
    val deviceName: String,
    val manufacturer: String,
    val androidVersion: String,
    val apiLevel: Int,
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val freeStorageBytes: Long,
    val cpuCores: Int,
    val supportedAbis: List<String>,
    val openGlVersion: String
) {
    val totalRamGb: Double get() = totalRamBytes / 1_073_741_824.0
    val availableRamGb: Double get() = availableRamBytes / 1_073_741_824.0
    val freeStorageGb: Double get() = freeStorageBytes / 1_073_741_824.0
    val has64BitAbi: Boolean get() = supportedAbis.any { it.contains("64") }
}

object DeviceProfileReader {
    fun read(context: Context): DeviceProfile {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memory)

        val storage = StatFs(context.filesDir.absolutePath)
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()

        return DeviceProfile(
            deviceName = listOf(Build.MODEL, Build.DEVICE)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" · "),
            manufacturer = Build.MANUFACTURER.orEmpty()
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() },
            androidVersion = Build.VERSION.RELEASE ?: "Desconocida",
            apiLevel = Build.VERSION.SDK_INT,
            totalRamBytes = memory.totalMem,
            availableRamBytes = memory.availMem,
            freeStorageBytes = storage.availableBytes,
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            supportedAbis = abis,
            openGlVersion = activityManager.deviceConfigurationInfo?.glEsVersion ?: "No disponible"
        )
    }
}
