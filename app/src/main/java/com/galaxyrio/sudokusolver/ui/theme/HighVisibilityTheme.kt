package com.galaxyrio.sudokusolver.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Fixed colors for the selected cell, every cell and note of the selected digit, and its key. */
internal data class SelectionColors(val background: Color, val text: Color)

/** Null unless the theme replaces the color scheme's own selection colors. */
internal val LocalSelectionColors = staticCompositionLocalOf<SelectionColors?> { null }

internal val HighVisibilitySelectionColors = SelectionColors(
    background = Color(0xFFFFD600),
    text = Color.Black,
)

private val SoftBlue = Color(0xFF8AB4F8)

/**
 * Black board, white grid and givens, soft blue for the player's own digits. The yellow selection
 * comes from [HighVisibilitySelectionColors], because the scheme's container roles also color
 * the keypad and other controls.
 */
internal val HighVisibilityColorScheme: ColorScheme = darkColorScheme(
    primary = SoftBlue,
    onPrimary = Color(0xFF00213F),
    primaryContainer = Color(0xFF1F3A5F),
    onPrimaryContainer = Color(0xFFD6E3FF),
    inversePrimary = Color(0xFF2B5EA7),
    secondary = Color(0xFFB8C7E0),
    onSecondary = Color(0xFF1B2B40),
    secondaryContainer = Color(0xFF2A3547),
    onSecondaryContainer = Color(0xFFDCE6F7),
    tertiary = Color(0xFFFFD54F),
    onTertiary = Color(0xFF2B2200),
    tertiaryContainer = Color(0xFF4A3F00),
    onTertiaryContainer = Color(0xFFFFE9A6),
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF262626),
    onSurfaceVariant = Color(0xFFC8C8C8),
    surfaceTint = SoftBlue,
    inverseSurface = Color(0xFFE6E6E6),
    inverseOnSurface = Color(0xFF1A1A1A),
    outline = Color(0xFF8E8E8E),
    outlineVariant = Color(0xFF444444),
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF2C2C2C),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0D0D0D),
    surfaceContainer = Color(0xFF171717),
    surfaceContainerHigh = Color(0xFF1F1F1F),
    surfaceContainerHighest = Color(0xFF2A2A2A),
)
