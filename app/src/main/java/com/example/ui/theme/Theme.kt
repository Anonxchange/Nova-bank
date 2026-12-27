package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldPrimaryContainer,
    secondary = SageSecondary,
    onSecondary = Color.White,
    secondaryContainer = SageSecondaryContainer,
    onSecondaryContainer = OnSageSecondaryContainer,
    tertiary = ChampagneTertiary,
    onTertiary = Color.White,
    tertiaryContainer = ChampagneTertiaryContainer,
    onTertiaryContainer = OnChampagneTertiaryContainer,
    background = IvoryBackground,
    onBackground = CharcoalInk,
    surface = PureSurface,
    onSurface = CharcoalInk,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = PureSurface,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SoftSurfaceVariant,
    outline = HairlineOutline,
    outlineVariant = SoftOutlineVariant,
    error = NegativeTerracotta,
    onError = Color.White,
    errorContainer = NegativeTerracottaContainer,
    onErrorContainer = Color(0xFF5D120B),
)

private val DarkColors = darkColorScheme(
    primary = MintPrimaryDark,
    onPrimary = OnMintPrimaryDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnEmeraldContainerDark,
    secondary = SageSecondaryDark,
    onSecondary = Color(0xFF102A21),
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = MistInk,
    tertiary = ChampagneDark,
    onTertiary = OnChampagneDark,
    tertiaryContainer = ChampagneContainerDark,
    onTertiaryContainer = Color(0xFFFDEBC0),
    background = ObsidianBackground,
    onBackground = MistInk,
    surface = ObsidianSurface,
    onSurface = MistInk,
    surfaceVariant = ObsidianCardHigh,
    onSurfaceVariant = MistMuted,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    surfaceContainerHighest = Color(0xFF213C34),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = Color(0xFFF2968A),
    onError = Color(0xFF4F130D),
    errorContainer = Color(0xFF6B1E17),
    onErrorContainer = Color(0xFFFFDAD5),
)

val ClearLedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun ClearLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ClearLedgerTypography,
        shapes = ClearLedgerShapes,
        content = content,
    )
}
