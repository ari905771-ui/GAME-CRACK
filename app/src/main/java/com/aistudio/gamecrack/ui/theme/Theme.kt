package com.aistudio.gamecrack.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GameCrackDarkColorScheme = darkColorScheme(
    primary = CyanEnergy,
    onPrimary = CyanOnPrimary,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanOnContainer,
    secondary = AmberHighlight,
    onSecondary = AmberOnSecondary,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOnContainer,
    tertiary = CobaltTertiary,
    onTertiary = ObsidianVoid,
    tertiaryContainer = CobaltContainer,
    onTertiaryContainer = CobaltOnContainer,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateContainerHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = SlateContainerLow,
    surfaceContainer = SlateContainer,
    surfaceContainerHigh = SlateContainerHigh,
    surfaceContainerHighest = SlateContainerHighest,
    outline = OutlineSubtle,
    outlineVariant = OutlineVariant,
    error = CoralError,
    onError = ObsidianVoid,
    errorContainer = CoralContainer,
    onErrorContainer = CoralOnContainer
)

@Composable
fun GameCrackTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GameCrackDarkColorScheme,
        typography = GameCrackTypography,
        shapes = GameCrackShapes,
        content = content
    )
}
