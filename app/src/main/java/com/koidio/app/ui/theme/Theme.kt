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

val KoiVermilion = Color(0xFFFF6B4A)
val KoiGold = Color(0xFFFFD54F)
val KoiAqua = Color(0xFF4DD0E1)
val PondDeep = Color(0xFF06161D)
val PondSurface = Color(0xFF0C222C)
val PondSurfaceContainerLow = Color(0xFF0F2935)
val PondSurfaceContainer = Color(0xFF133240)
val PondSurfaceContainerHigh = Color(0xFF1A3E4F)
val PondSurfaceContainerHighest = Color(0xFF224B5E)
val LotusPink = Color(0xFFF8BBD0)

private val KoidioExpressiveColorScheme = darkColorScheme(
    primary = KoiAqua,
    onPrimary = Color(0xFF002026),
    primaryContainer = Color(0xFF0A4D5E),
    onPrimaryContainer = Color(0xFFC2F5FF),
    secondary = KoiVermilion,
    onSecondary = Color(0xFF330A02),
    secondaryContainer = Color(0xFF662214),
    onSecondaryContainer = Color(0xFFFFDBD3),
    tertiary = KoiGold,
    onTertiary = Color(0xFF2E2200),
    tertiaryContainer = Color(0xFF564200),
    onTertiaryContainer = Color(0xFFFFEBA8),
    background = PondDeep,
    onBackground = Color(0xFFEAF7F9),
    surface = PondSurface,
    onSurface = Color(0xFFEAF7F9),
    surfaceVariant = PondSurfaceContainerHigh,
    onSurfaceVariant = Color(0xFFB4CFD6),
    surfaceContainerLowest = PondDeep,
    surfaceContainerLow = PondSurfaceContainerLow,
    surfaceContainer = PondSurfaceContainer,
    surfaceContainerHigh = PondSurfaceContainerHigh,
    surfaceContainerHighest = PondSurfaceContainerHighest,
    outline = Color(0xFF3E6A7A),
    outlineVariant = Color(0xFF234754)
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
