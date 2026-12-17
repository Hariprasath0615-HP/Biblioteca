package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalReducedMotion = staticCompositionLocalOf { false }

private val BiblioticaLightColors = lightColorScheme(
    primary = RoyalLavender,
    onPrimary = Color.White,
    primaryContainer = LavenderMist,
    onPrimaryContainer = Color(0xFF2B1C54),
    secondary = ArcaneBlue,
    onSecondary = Color.White,
    secondaryContainer = PowderBlue,
    onSecondaryContainer = Color(0xFF14364E),
    tertiary = RoseQuartz,
    onTertiary = Color.White,
    tertiaryContainer = BlushPink,
    onTertiaryContainer = Color(0xFF541C32),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = Color(0xFFD0C4EB),
    error = Color(0xFFC94A4A),
    onError = Color.White
)

private val BiblioticaDarkColors = darkColorScheme(
    primary = Color(0xFFCBB6FF),
    onPrimary = Color(0xFF2A1854),
    primaryContainer = Color(0xFF473775),
    onPrimaryContainer = Color(0xFFEBE2FF),
    secondary = Color(0xFF93CCF5),
    onSecondary = Color(0xFF0E2C42),
    secondaryContainer = Color(0xFF234766),
    onSecondaryContainer = Color(0xFFD9EEFF),
    tertiary = Color(0xFFF3A7C1),
    onTertiary = Color(0xFF4D182C),
    tertiaryContainer = Color(0xFF5D2A42),
    onTertiaryContainer = Color(0xFFFFDCE8),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = Color(0xFF574C7D),
    error = Color(0xFFF28B82),
    onError = Color(0xFF421010)
)

val BiblioticaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun BiblioticaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BiblioticaDarkColors else BiblioticaLightColors
    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BiblioticaTypography,
            shapes = BiblioticaShapes,
            content = content
        )
    }
}
