package com.mianyupro.client.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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

@Composable
fun IdcTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}