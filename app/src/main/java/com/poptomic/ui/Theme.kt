package com.poptomic.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PopColors {
    val Cream = Color(0xFFFFF8EC)
    val Pan = Color(0xFFF1E2C8)
    val PanBorder = Color(0xFFD8C3A0)
    val Ink = Color(0xFF3B2A1A)

    /** Spielerfarben: Karamell und Blaubeere. */
    val Players = listOf(Color(0xFFD9822B), Color(0xFF3F51B5))

    fun player(id: Int): Color = Players.getOrElse(id) { Color.Gray }
}

@Composable
fun PoptomicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = PopColors.player(0),
            onPrimary = Color.White,
            secondary = PopColors.player(1),
            onSecondary = Color.White,
            background = PopColors.Cream,
            onBackground = PopColors.Ink,
            surface = PopColors.Cream,
            onSurface = PopColors.Ink,
        ),
        content = content,
    )
}
