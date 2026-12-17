package com.ujjwal.vek.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AmoledBlack = Color(0xFF000000)
val SurfaceDark = Color(0xFF121212)
val CardDark = Color(0xFF181818)
val GoldPrimary = Color(0xFFE5B84B)
val GoldSoft = Color(0xFFF3D27A)
val GoldBorder = Color(0xFF3A301A)
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFF9E9E9E)

private val VekDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = Color.Black,
    background = AmoledBlack,
    surface = SurfaceDark,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    surfaceVariant = CardDark
)

@Composable
fun VekTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VekDarkColorScheme,
        content = content
    )
}
