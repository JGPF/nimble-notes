package com.jg.nimble.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val NimbleColorScheme = lightColorScheme(
    primary = NimbleYellow,
    onPrimary = NimbleBlack,
    secondary = NimbleBlack,
    onSecondary = NimbleWhite,
    background = NimbleGrayBackground,
    onBackground = NimbleBlack,
    surface = NimbleWhite,
    onSurface = NimbleBlack,
    onSurfaceVariant = NimbleGrayMuted,
    outline = NimbleBlack
)

@Composable
fun NimbleNotesTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NimbleColorScheme,
        typography = Typography,
        content = content
    )
}