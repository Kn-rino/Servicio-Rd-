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
    primary = PurplePrimary,
    onPrimary = Color.White,
    primaryContainer = PurpleSoft,
    onPrimaryContainer = PurplePrimaryDark,
    secondary = SlateDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3F4F6),
    onSecondaryContainer = SlateDark,
    tertiary = WhatsAppGreen,
    onTertiary = Color.White,
    tertiaryContainer = WhatsAppGreenSoft,
    onTertiaryContainer = Color(0xFF14532D),
    background = BackgroundLight,
    onBackground = SlateDark,
    surface = SurfaceCard,
    onSurface = SlateDark,
    surfaceVariant = Color(0xFFF3F4F6),
    onSurfaceVariant = SlateMuted,
    outline = BorderLight,
    outlineVariant = Color(0xFFD1D5DB),
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = PurpleLightAccent,
    onPrimary = SlateDark,
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = PurpleSoft,
    secondary = Color(0xFFE5E7EB),
    onSecondary = SlateDark,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = Color(0xFFF9FAFB),
    tertiary = Color(0xFF4ADE80),
    onTertiary = SlateDark,
    tertiaryContainer = Color(0xFF14532D),
    onTertiaryContainer = WhatsAppGreenSoft,
    background = DarkBackground,
    onBackground = Color(0xFFF9FAFB),
    surface = DarkSurface,
    onSurface = Color(0xFFF9FAFB),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFD1D5DB),
    outline = Color(0xFF374151),
    outlineVariant = Color(0xFF4B5563),
    error = Color(0xFFF87171),
    onError = SlateDark,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = ErrorRedSoft
)

val ServicioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ServicioRdTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ServicioTypography,
        shapes = ServicioShapes,
        content = content
    )
}
