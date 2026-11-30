package com.example.applenotes.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/*
 * Mapping of iOS semantic colors onto Material slots (used consistently by
 * the UI code):
 *   background              → grouped canvas behind lists
 *   surface                 → inset card / row background
 *   surfaceContainerLowest  → note editor "paper" (white / black)
 *   surfaceVariant          → search field + subtle fills
 *   onSurfaceVariant        → secondary label (dates, snippets, counts)
 *   outlineVariant          → hairline separators
 *   primary                 → Notes yellow tint
 */

private val LightColorScheme = lightColorScheme(
    primary = NotesTintLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF1C2),
    onPrimaryContainer = Color(0xFF3D2E00),
    secondary = NotesTintLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF1C2),
    onSecondaryContainer = Color(0xFF3D2E00),
    tertiary = NotesTintLight,
    background = GroupedBackgroundLight,
    onBackground = LabelLight,
    surface = CardLight,
    onSurface = LabelLight,
    surfaceVariant = FillLight,
    onSurfaceVariant = SecondaryLabelLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CardLight,
    surfaceContainer = CardLight,
    surfaceContainerHigh = FillLight,
    surfaceContainerHighest = FillLight,
    outline = SeparatorLight,
    outlineVariant = SeparatorLight,
    error = DestructiveRed,
)

private val DarkColorScheme = darkColorScheme(
    primary = NotesTintDark,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF4A3B00),
    onPrimaryContainer = Color(0xFFFFE58A),
    secondary = NotesTintDark,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF4A3B00),
    onSecondaryContainer = Color(0xFFFFE58A),
    tertiary = NotesTintDark,
    background = GroupedBackgroundDark,
    onBackground = LabelDark,
    surface = CardDark,
    onSurface = LabelDark,
    surfaceVariant = FillDark,
    onSurfaceVariant = SecondaryLabelDark,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = CardDark,
    surfaceContainer = CardDark,
    surfaceContainerHigh = ElevatedDark,
    surfaceContainerHighest = ElevatedDark,
    outline = SeparatorDark,
    outlineVariant = SeparatorDark,
    error = Color(0xFFFF453A),
)

private val NotesShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = NotesShapes,
        content = content,
    )
}
