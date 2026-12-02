package com.cortinazone.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NightBlue = Color(0xFF0A0F1C)
val Surface1 = Color(0xFF16233F)
val AccentOrange = Color(0xFFFF9F1C)
val LiveRed = Color(0xFFFF4D4D)
val TextSoft = Color(0xFFB8C2D9)

private val scheme = darkColorScheme(
    primary = AccentOrange,
    background = NightBlue,
    surface = Surface1,
    onPrimary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
)

@Composable
fun CortinaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
