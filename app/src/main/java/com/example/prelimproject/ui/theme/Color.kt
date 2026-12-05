package com.example.prelimproject.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * iOS system semantic colors (UIKit), with systemBlue as the app tint.
 */
@Immutable
data class IosColors(
    val isDark: Boolean,
    val groupedBackground: Color,
    val background: Color,
    val cell: Color,
    val cellPressed: Color,
    val elevated: Color,
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val separator: Color,
    val fill: Color,
    val chrome: Color,
    val segmentSelected: Color,
    val alertBackground: Color,
    val accent: Color,
    val onAccent: Color,
    val red: Color,
    val green: Color,
    val blue: Color,
    val orange: Color,
    val yellow: Color,
    val purple: Color,
    val indigo: Color,
    val teal: Color,
    val pink: Color,
    val gray: Color
) {
    /** Colors offered for decks, in picker order (like Reminders list colors). */
    val deckPalette: List<Color>
        get() = listOf(blue, indigo, purple, pink, red, orange, yellow, green, teal, gray)
}

val LightIosColors = IosColors(
    isDark = false,
    groupedBackground = Color(0xFFF2F2F7),
    background = Color(0xFFFFFFFF),
    cell = Color(0xFFFFFFFF),
    cellPressed = Color(0xFFE5E5EA),
    elevated = Color(0xFFFFFFFF),
    label = Color(0xFF000000),
    secondaryLabel = Color(0x993C3C43),
    tertiaryLabel = Color(0x4D3C3C43),
    separator = Color(0x4A3C3C43),
    fill = Color(0x1F767680),
    chrome = Color(0xF2F9F9F9),
    segmentSelected = Color(0xFFFFFFFF),
    alertBackground = Color(0xFFF2F2F2),
    accent = Color(0xFF007AFF),
    onAccent = Color(0xFFFFFFFF),
    red = Color(0xFFFF3B30),
    green = Color(0xFF34C759),
    blue = Color(0xFF007AFF),
    orange = Color(0xFFFF9500),
    yellow = Color(0xFFFFCC00),
    purple = Color(0xFFAF52DE),
    indigo = Color(0xFF5856D6),
    teal = Color(0xFF30B0C7),
    pink = Color(0xFFFF2D55),
    gray = Color(0xFF8E8E93)
)

val DarkIosColors = IosColors(
    isDark = true,
    groupedBackground = Color(0xFF000000),
    background = Color(0xFF000000),
    cell = Color(0xFF1C1C1E),
    cellPressed = Color(0xFF2C2C2E),
    elevated = Color(0xFF2C2C2E),
    label = Color(0xFFFFFFFF),
    secondaryLabel = Color(0x99EBEBF5),
    tertiaryLabel = Color(0x4DEBEBF5),
    separator = Color(0xA6545458),
    fill = Color(0x3D767680),
    chrome = Color(0xF21C1C1E),
    segmentSelected = Color(0xFF636366),
    alertBackground = Color(0xFF2C2C2E),
    accent = Color(0xFF0A84FF),
    onAccent = Color(0xFFFFFFFF),
    red = Color(0xFFFF453A),
    green = Color(0xFF30D158),
    blue = Color(0xFF0A84FF),
    orange = Color(0xFFFF9F0A),
    yellow = Color(0xFFFFD60A),
    purple = Color(0xFFBF5AF2),
    indigo = Color(0xFF5E5CE6),
    teal = Color(0xFF40C8E0),
    pink = Color(0xFFFF375F),
    gray = Color(0xFF8E8E93)
)
