package com.apex.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ApexColors {
    val Accent = Color(0xFF38BDF8)
    val AccentSoft = Color(0x3338BDF8)
    val Danger = Color(0xFFF87171)
    val DangerSoft = Color(0x44F87171)
    val SurfaceGlass = Color(0xCC0F172A)
    val SurfaceGlassElevated = Color(0xE61E293B)
    val SurfaceDrawer = Color(0xDC0B1120)
    val SurfaceCard = Color(0xCC1E293B)
    val Hairline = Color(0x28FFFFFF)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xB3F8FAFC)
    val DarkInkPrimary = Color(0xFF0F172A)
    val DarkInkSecondary = Color(0xB30F172A)
}

private val ApexDarkScheme = darkColorScheme(
    primary = ApexColors.Accent,
    onPrimary = Color(0xFF06202F),
    secondary = Color(0xFF818CF8),
    background = Color(0xFF0B1120),
    surface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFF1E293B),
    onBackground = ApexColors.TextPrimary,
    onSurface = ApexColors.TextPrimary,
    onSurfaceVariant = ApexColors.TextSecondary,
)

private val ApexTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 64.sp,
        letterSpacing = (-2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
    ),
)

@Composable
fun ApexTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ApexDarkScheme,
        typography = ApexTypography,
        content = content,
    )
}
