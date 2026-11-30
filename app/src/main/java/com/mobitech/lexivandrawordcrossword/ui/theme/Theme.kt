package com.mobitech.lexivandrawordcrossword.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Palette {
    val Indigo = Color(0xFF2E2A6B)
    val IndigoDeep = Color(0xFF1E1B4B)
    val IndigoSoft = Color(0xFF5A55A0)
    val Parchment = Color(0xFFF5ECD7)
    val ParchmentDark = Color(0xFFE6D3AE)
    val Paper = Color(0xFFFFFBF2)
    val Teal = Color(0xFF2F8F83)
    val TealLight = Color(0xFFBFE3DC)
    val Coral = Color(0xFFE07A5F)
    val Gold = Color(0xFFD9A441)
    val Ink = Color(0xFF2B2340)
    val InkSoft = Color(0xFF5C5470)
    val Error = Color(0xFFB3412F)
}

private val colors = lightColorScheme(
    primary = Palette.Indigo,
    onPrimary = Palette.Parchment,
    primaryContainer = Palette.IndigoSoft,
    onPrimaryContainer = Color.White,
    secondary = Palette.Teal,
    onSecondary = Color.White,
    secondaryContainer = Palette.TealLight,
    onSecondaryContainer = Palette.Ink,
    tertiary = Palette.Coral,
    background = Palette.Parchment,
    onBackground = Palette.Ink,
    surface = Palette.Paper,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.ParchmentDark,
    onSurfaceVariant = Palette.InkSoft,
    error = Palette.Error,
    outline = Palette.InkSoft,
)

private val serif = FontFamily.Serif

private val typography = Typography(
    displaySmall = TextStyle(fontFamily = serif, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = serif, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = serif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
)

@Composable
fun LexivandraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
