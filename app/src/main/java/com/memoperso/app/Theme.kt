package com.memoperso.app

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Palette « encre & parchemin »
val Encre = Color(0xFF14100D)
val EncreProfonde = Color(0xFF0E0B09)
val Parchemin = Color(0xFFF2E9DA)
val Sable = Color(0xFFCDBFA8)
val Ambre = Color(0xFFE7B65A)
val Braise = Color(0xFFE05A6D)

private val Couleurs = darkColorScheme(
    primary = Ambre,
    onPrimary = Color(0xFF241B0E),
    primaryContainer = Color(0xFF3A2C15),
    onPrimaryContainer = Color(0xFFF5D9A0),
    secondary = Color(0xFFB8A98E),
    onSecondary = Color(0xFF241B0E),
    secondaryContainer = Color(0xFF493316),
    onSecondaryContainer = Color(0xFFFFDA92),
    background = Encre,
    onBackground = Parchemin,
    surface = Color(0xFF1D1712),
    onSurface = Parchemin,
    surfaceVariant = Color(0xFF2A2119),
    onSurfaceVariant = Sable,
    outline = Color(0xFF4A3E31),
    error = Color(0xFFE08A80),
)

private val Typographie = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontSize = 17.sp,
        lineHeight = 26.sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.6.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.4.sp,
    ),
)

private val Formes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun MemoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Couleurs,
        typography = Typographie,
        shapes = Formes,
        content = content,
    )
}
