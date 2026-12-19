package com.mianyupro.client.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.mianyupro.client.core.ui.glass.GlassQuality
import com.mianyupro.client.core.ui.glass.GlassRoot
import com.mianyupro.client.core.ui.glass.LocalGlassQuality

private val BrandPrimary = Color(0xFF1F3A93)
private val BrandPrimaryDark = Color(0xFF162C6E)
private val BrandAccent = Color(0xFF2E86DE)

private val LightColors = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = BrandPrimaryDark,
    secondary = BrandAccent,
    surface = Color.White,
    onSurface = Color(0xFF1A1A1A),
)

private val GlassColors = LightColors.copy(
    background = Color.Transparent,
    surface = Color.White.copy(alpha = 0.74f),
    surfaceContainerLowest = Color.White.copy(alpha = 0.62f),
    surfaceContainerLow = Color.White.copy(alpha = 0.66f),
    surfaceContainer = Color.White.copy(alpha = 0.72f),
    surfaceContainerHigh = Color.White.copy(alpha = 0.82f),
    surfaceContainerHighest = Color.White.copy(alpha = 0.88f),
)

@Composable
fun IdcTheme(
    glassQuality: GlassQuality = GlassQuality.LITE,
    content: @Composable () -> Unit,
) {
    val colors = if (glassQuality == GlassQuality.LITE) LightColors else GlassColors
    CompositionLocalProvider(LocalGlassQuality provides glassQuality) {
        MaterialTheme(colorScheme = colors) {
            if (glassQuality == GlassQuality.LITE) {
                content()
            } else {
                GlassRoot(glassQuality, content)
            }
        }
    }
}
