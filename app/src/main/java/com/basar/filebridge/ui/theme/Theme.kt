package com.basar.filebridge.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val DeepNavy = Color(0xFF0A0E2A)
val DarkCard = Color(0xFF151A3D)
val ElectricBlue = Color(0xFF2E5BFF)
val VividPurple = Color(0xFF8A2EFF)
val CyanAccent = Color(0xFF4FD8FF)
val TextWhite = Color(0xFFF5F6FF)
val TextMuted = Color(0xFFB4B8D9)

val FileBridgeButtonGradient = Brush.horizontalGradient(
    colors = listOf(ElectricBlue, VividPurple)
)

val FileBridgeBackgroundGradient = Brush.verticalGradient(
    colors = listOf(DeepNavy, Color(0xFF1B1450), DeepNavy)
)

private val FileBridgeDarkColors = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    secondary = VividPurple,
    onSecondary = Color.White,
    tertiary = CyanAccent,
    background = DeepNavy,
    onBackground = TextWhite,
    surface = DarkCard,
    onSurface = TextWhite,
    surfaceVariant = DarkCard,
    onSurfaceVariant = TextMuted
)

@Composable
fun FileBridgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FileBridgeDarkColors,
        content = content
    )
}
