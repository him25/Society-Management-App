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

private val LightColorScheme = lightColorScheme(
    primary = ForestTeal,
    onPrimary = Color.White,
    primaryContainer = MintContainer,
    onPrimaryContainer = OnMintContainer,
    secondary = Terracotta,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = OchreGold,
    onTertiary = Color.White,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = OnOchreContainer,
    background = AlabasterBg,
    onBackground = CharcoalInk,
    surface = IvorySurface,
    onSurface = CharcoalInk,
    surfaceVariant = SageSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    outline = HairlineOutline,
    outlineVariant = HairlineOutline,
    error = StatusDanger,
    onError = Color.White,
    errorContainer = StatusDangerBg
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = OnMintContainer,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = MintContainer,
    secondary = DarkSecondary,
    onSecondary = OnTerracottaContainer,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = TerracottaContainer,
    tertiary = OchreContainer,
    onTertiary = OnOchreContainer,
    background = DarkBg,
    onBackground = Color(0xFFE7ECEA),
    surface = DarkSurface,
    onSurface = Color(0xFFE7ECEA),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB3C0BC),
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

val CivicShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CivicNestTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = CivicShapes,
        content = content
    )
}
