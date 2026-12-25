package com.os8a.launcher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.os8a.launcher.model.FontScaleMode
import com.os8a.launcher.model.OsPaletteColors
import com.os8a.launcher.model.ThemeMode

object OsPalette {
    val Background = Color(0xFF090603)
    val Surface = Color(0xFF140F08)
    val Border = Color(0xFF3B2C17)
    val Ink = Color(0xFFF4D39D)
    val Muted = Color(0xFF967749)
    val Accent = Color(0xFFF2B24C)
    val Danger = Color(0xFFE67A63)
}

fun paletteFor(mode: ThemeMode): OsPaletteColors = when (mode) {
    ThemeMode.BONE -> OsPaletteColors(
        bg = Color(0xFF050607),
        surface = Color(0xFF101214),
        border = Color(0xFF2E3238),
        ink = Color(0xFFECEAE4),
        muted = Color(0xFF8B8F96),
        accent = Color(0xFFFFFFFF),
        danger = Color(0xFFE07A70)
    )
    ThemeMode.GREEN -> OsPaletteColors(
        bg = Color(0xFF040806),
        surface = Color(0xFF0B140F),
        border = Color(0xFF1F3A2B),
        ink = Color(0xFFB6F2C7),
        muted = Color(0xFF5E8C6E),
        accent = Color(0xFF7BE89A),
        danger = Color(0xFFE5957E)
    )
    ThemeMode.AMBER -> OsPaletteColors(
        bg = Color(0xFF090603),
        surface = Color(0xFF140F08),
        border = Color(0xFF3B2C17),
        ink = Color(0xFFF4D39D),
        muted = Color(0xFF967749),
        accent = Color(0xFFF2B24C),
        danger = Color(0xFFE67A63)
    )
}

fun fontScaleFactor(mode: FontScaleMode): Float = when (mode) {
    FontScaleMode.COMPACT -> 0.88f
    FontScaleMode.NORMAL -> 1.0f
    FontScaleMode.LARGE -> 1.15f
}

val OsMono: FontFamily = FontFamily.Monospace
const val OS_PROMPT: String = "os8a>"
const val SHOW_RAM_TELEMETRY: Boolean = true
const val SHOW_ASCII_FRAME: Boolean = true
