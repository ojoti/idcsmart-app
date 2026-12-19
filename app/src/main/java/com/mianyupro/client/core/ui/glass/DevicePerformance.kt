package com.mianyupro.client.core.ui.glass

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.util.Locale

data class DeviceSnapshot(
    val sdkInt: Int,
    val manufacturer: String,
    val model: String,
    val socModel: String,
    val totalMemBytes: Long,
    val cores: Int,
    val lowRamDevice: Boolean,
)

object DevicePerformance {

    const val MIN_GLASS_SDK = 31

    private const val GIB = 1024L * 1024 * 1024

    private val FlagshipSocPrefixes = listOf(
        "SM8450", "SM8475", "SM8550", "SM8580", "SM8650", "SM8750",
        "MT6985", "MT6989", "MT6991",
        "Kirin 9000", "Kirin 9010", "Kirin 9020",
        "Exynos 2200", "Exynos 2400", "Exynos 2500",
        "Tensor G2", "Tensor G3", "Tensor G4",
    )

    private val FlagshipModelKeywords = listOf(
        "ultra", "pro max", "pro+", "fold", "mate 60", "mate 70", "find x",
        "x100", "x200", "xiaomi 13", "xiaomi 14", "xiaomi 15",
        "galaxy s23", "galaxy s24", "galaxy s25", "galaxy z",
        "iqoo 11", "iqoo 12", "iqoo 13", "oneplus 11", "oneplus 12", "oneplus 13",
        "k60 pro", "k70 pro", "k80 pro", "magic 5", "magic 6", "magic 7",
        "gt 5 pro", "gt 7 pro", "pixel 8", "pixel 9",
    )

    fun snapshot(context: Context): DeviceSnapshot {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        return DeviceSnapshot(
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            socModel = if (Build.VERSION.SDK_INT >= MIN_GLASS_SDK) Build.SOC_MODEL.orEmpty() else "",
            totalMemBytes = memInfo.totalMem,
            cores = Runtime.getRuntime().availableProcessors(),
            lowRamDevice = activityManager?.isLowRamDevice == true,
        )
    }

    fun detect(snapshot: DeviceSnapshot): GlassQuality {
        if (snapshot.sdkInt < MIN_GLASS_SDK) return GlassQuality.LITE
        if (snapshot.lowRamDevice) return GlassQuality.LITE
        val memGib = snapshot.totalMemBytes.toDouble() / GIB
        if (memGib < 4.0 || snapshot.cores <= 4) return GlassQuality.LITE
        val flagship = isFlagshipSoc(snapshot.socModel) ||
            isFlagshipModel(snapshot.manufacturer, snapshot.model)
        return when {
            snapshot.cores >= 8 && ((flagship && memGib >= 8.0) || memGib >= 12.0) -> GlassQuality.FULL
            else -> GlassQuality.STANDARD
        }
    }

    fun isFlagshipSoc(socModel: String): Boolean {
        val value = socModel.trim()
        if (value.isEmpty()) return false
        return FlagshipSocPrefixes.any { value.startsWith(it, ignoreCase = true) }
    }

    fun isFlagshipModel(manufacturer: String, model: String): Boolean {
        val name = "$manufacturer $model".lowercase(Locale.ROOT)
        return FlagshipModelKeywords.any { name.contains(it) }
    }

    fun describe(snapshot: DeviceSnapshot): String {
        val memGib = (snapshot.totalMemBytes.toDouble() / GIB)
        val mem = if (memGib >= 1.0) String.format(Locale.US, "%.0f GB", memGib) else "-"
        val parts = mutableListOf<String>()
        val device = listOf(snapshot.manufacturer, snapshot.model)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (device.isNotBlank()) parts += device
        if (snapshot.socModel.isNotBlank()) parts += snapshot.socModel
        parts += "$mem 内存"
        parts += "${snapshot.cores} 核"
        parts += "Android ${snapshot.sdkInt}"
        return parts.joinToString(" · ")
    }
}
