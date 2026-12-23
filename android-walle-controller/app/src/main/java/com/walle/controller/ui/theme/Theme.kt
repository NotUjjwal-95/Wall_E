package com.walle.controller.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object WallEColors {
    val Canvas = Color(0xFF090B0E)
    val Surface = Color(0xFF11151B)
    val SurfaceWell = Color(0xFF0C0F14)
    val ButtonSurface = Color(0xFF171D26)
    val ButtonBorder = Color(0xFF2C3645)
    val Border = Color(0xFF222A36)
    val Divider = Color(0xFF1E2530)
    val Amber = Color(0xFFF59E0B)
    val AmberBright = Color(0xFFFBBF24)
    val AmberDim = Color(0x26F59E0B)
    val Red = Color(0xFFDC2626)
    val RedBright = Color(0xFFEF4444)
    val RedSoft = Color(0xFFFCA5A5)
    val Emerald = Color(0xFF10B981)
    val EmeraldText = Color(0xFF34D399)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
    val DisabledSurface = Color(0xFF12161C)
    val DisabledBorder = Color(0xFF1F2631)
    val DisabledText = Color(0xFF475569)
}

private val DarkColorScheme = darkColorScheme(
    primary = WallEColors.Amber,
    onPrimary = WallEColors.Canvas,
    secondary = WallEColors.ButtonSurface,
    onSecondary = WallEColors.TextPrimary,
    background = WallEColors.Canvas,
    onBackground = WallEColors.TextPrimary,
    surface = WallEColors.Surface,
    onSurface = WallEColors.TextPrimary,
    surfaceVariant = WallEColors.SurfaceWell,
    onSurfaceVariant = WallEColors.TextSecondary,
    error = WallEColors.RedBright,
    onError = Color.White,
    outline = WallEColors.Border
)

private val WallETypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = (-0.2).sp,
        color = WallEColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = WallEColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = WallEColors.TextSecondary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        color = WallEColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.2.sp,
        color = WallEColors.TextPrimary
    )
)

@Composable
fun WallEControllerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = WallETypography,
        content = content
    )
}
