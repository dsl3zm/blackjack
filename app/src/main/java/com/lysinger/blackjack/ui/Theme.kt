package com.lysinger.blackjack.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Palette {
    val FeltCenter = Color(0xFF138A55)
    val FeltMid = Color(0xFF0C6B41)
    val FeltEdge = Color(0xFF053B23)
    val Gold = Color(0xFFE8C46A)
    val GoldDeep = Color(0xFFB8913A)
    val GoldFaint = Color(0x55E8C46A)
    val Ivory = Color(0xFFFBF8F1)
    val CardRed = Color(0xFFC62828)
    val CardBlack = Color(0xFF1C1C1E)
    val CardBack = Color(0xFF7A1424)
    val CardBackDeep = Color(0xFF4E0B16)
    val Ink = Color(0xFF0B1F15)
    val Win = Color(0xFF7CF0A6)
    val Lose = Color(0xFFFF8A80)
    val Push = Color(0xFFE0E0E0)
}

@Composable
fun BlackjackTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Gold,
            onPrimary = Palette.Ink,
            surface = Color(0xFF0E2A1D),
            onSurface = Palette.Ivory,
            background = Palette.FeltEdge,
        ),
        content = content,
    )
}
