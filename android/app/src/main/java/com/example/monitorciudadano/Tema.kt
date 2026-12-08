package com.example.monitorciudadano

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EsquemaClaro = lightColorScheme(
    primary = Color(0xFF00796B),            // verde azulado
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB2DFDB),
    onPrimaryContainer = Color(0xFF00352F),
    secondary = Color(0xFF455A64),
    tertiary = Color(0xFFF9A825),
    background = Color(0xFFF4F9F8),
    surface = Color.White,
    surfaceVariant = Color(0xFFE3EEEC),
    error = Color(0xFFC62828)
)

@Composable
fun MonitorTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = EsquemaClaro, content = content)
}
