package com.mianyupro.client.core.ui.glass

import androidx.compose.runtime.staticCompositionLocalOf

enum class GlassQuality(val label: String, val summary: String) {
    FULL("完整液态玻璃", "背景模糊 + 透镜弹性滑动 + 放大回落 + 折射涟漪"),
    STANDARD("标准玻璃", "背景模糊玻璃，透镜仅滑动，关闭放大回落与折射涟漪"),
    LITE("精简版", "关闭玻璃效果，使用经典实心卡片"),
}

enum class GlassMode(val label: String, val summary: String) {
    AUTO("自动检测（推荐）", "按设备型号、内存与处理器自动分档，卡顿时自动降档"),
    FULL("完整液态玻璃", "背景模糊 + 透镜弹性滑动 + 放大回落 + 折射涟漪"),
    STANDARD("标准玻璃", "背景模糊玻璃，透镜仅滑动，关闭放大回落与折射涟漪"),
    LITE("精简版", "关闭玻璃效果，使用经典实心卡片，省电流畅"),
}

fun resolveGlassQuality(
    mode: GlassMode,
    detected: GlassQuality,
    downgradeSteps: Int,
): GlassQuality {
    val base = when (mode) {
        GlassMode.AUTO -> detected
        GlassMode.FULL -> GlassQuality.FULL
        GlassMode.STANDARD -> GlassQuality.STANDARD
        GlassMode.LITE -> GlassQuality.LITE
    }
    if (mode != GlassMode.AUTO) return base
    var result = base
    repeat(downgradeSteps.coerceAtLeast(0)) {
        result = when (result) {
            GlassQuality.FULL -> GlassQuality.STANDARD
            GlassQuality.STANDARD -> GlassQuality.LITE
            GlassQuality.LITE -> GlassQuality.LITE
        }
    }
    return result
}

val LocalGlassQuality = staticCompositionLocalOf { GlassQuality.LITE }
