package com.ml.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Purple = Color(0xFF7C5CFF)
val PurpleDeep = Color(0xFF4A3AFF)
val Blue = Color(0xFF4E9BFF)
val Bg = Color(0xFF0B0C12)
val CardBg = Color(0xFF171926)
val CardBg2 = Color(0xFF1F2231)
val TextMain = Color(0xFFF3F4F8)
val TextDim = Color(0xFF8B90A6)
val Divide = Color(0xFF262A3A)
val Online = Color(0xFF37D67A)

private val DarkColors = darkColorScheme(
    primary = Purple,
    onPrimary = Color.White,
    primaryContainer = PurpleDeep,
    secondary = Blue,
    background = Bg,
    onBackground = TextMain,
    surface = CardBg,
    onSurface = TextMain,
    surfaceVariant = CardBg2,
    onSurfaceVariant = TextDim,
    outline = Divide
)

@Composable
fun MlTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
