package com.koidio.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val KoiLavender = Color(0xFFC5A3F7)
val KoiCoral = Color(0xFFD96977)
val KoiSage = Color(0xFF83AD54)
val PondObsidian = Color(0xFF1A1722)
val PondCanvas = Color(0xFF211E2A)
val PondSurfaceLow = Color(0xFF252130)
val PondSurface = Color(0xFF2B2738)
val PondSurfaceHigh = Color(0xFF342F44)
val PondSurfaceHighest = Color(0xFF3E3852)

private val KoidioExpressiveColorScheme = darkColorScheme(
    primary = KoiLavender,
    onPrimary = Color(0xFF231438),
    primaryContainer = Color(0xFF423163),
    onPrimaryContainer = Color(0xFFEBDFFF),
    secondary = KoiCoral,
    onSecondary = Color(0xFF3B0E16),
    secondaryContainer = Color(0xFF5D2631),
    onSecondaryContainer = Color(0xFFFFDADE),
    tertiary = KoiSage,
    onTertiary = Color(0xFF192B0B),
    tertiaryContainer = Color(0xFF334A22),
    onTertiaryContainer = Color(0xFFDDF5C1),
    background = PondObsidian,
    onBackground = Color(0xFFEEEAF7),
    surface = PondCanvas,
    onSurface = Color(0xFFEEEAF7),
    surfaceVariant = PondSurfaceHigh,
    onSurfaceVariant = Color(0xFFB8B0C9),
    surfaceContainerLowest = PondObsidian,
    surfaceContainerLow = PondSurfaceLow,
    surfaceContainer = PondSurface,
    surfaceContainerHigh = PondSurfaceHigh,
    surfaceContainerHighest = PondSurfaceHighest,
    outline = Color(0xFF5A5270),
    outlineVariant = Color(0xFF393349)
)

private val KoidioExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

private val KoidioExpressiveTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 23.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun KoidioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KoidioExpressiveColorScheme,
        shapes = KoidioExpressiveShapes,
        typography = KoidioExpressiveTypography,
        content = content
    )
}
