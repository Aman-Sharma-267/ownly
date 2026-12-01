package com.ownly.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OwnlyColorScheme = lightColorScheme(
    primary = BrandNavy,
    onPrimary = BrandWhite,
    primaryContainer = BrandMist,
    onPrimaryContainer = BrandNavy,
    inversePrimary = BrandTeal,
    secondary = BrandTealDeep,
    onSecondary = BrandWhite,
    secondaryContainer = BrandMist,
    onSecondaryContainer = BrandNavy,
    tertiary = BrandTeal,
    onTertiary = BrandNavy,
    tertiaryContainer = BrandMist,
    onTertiaryContainer = BrandNavy,
    background = Cloud,
    onBackground = Ink,
    surface = BrandWhite,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEDF2F7),
    onSurfaceVariant = Slate,
    surfaceTint = BrandNavy,
    surfaceContainerLowest = BrandWhite,
    surfaceContainerLow = BrandWhite,
    surfaceContainer = Color(0xFFF7FAFC),
    surfaceContainerHigh = Color(0xFFEFF4F8),
    surfaceContainerHighest = Color(0xFFE9F0F6),
    inverseSurface = Ink,
    inverseOnSurface = BrandWhite,
    outline = Color(0xFF97A7B5),
    outlineVariant = OutlineSoft,
    error = WarrantyExpired,
    onError = BrandWhite,
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF8C1D18),
)

private val OwnlyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Ownly is a light-only app: the logo palette (navy + teal on soft grey) reads
 * the same in every lighting condition, and a fixed theme keeps screens
 * predictable for a demo.
 */
@Composable
fun OwnlyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OwnlyColorScheme,
        typography = OwnlyTypography,
        shapes = OwnlyShapes,
        content = content,
    )
}
