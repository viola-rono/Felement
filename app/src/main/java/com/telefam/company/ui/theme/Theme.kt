package com.telefam.company.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Immutable
data class TelefamExtendedColors(
    val isDark: Boolean,
    val fieldFill: Color,
    val fieldBorder: Color,
    val cardSurface: Color,
    val divider: Color,
    val textMuted: Color,
    val textSecondary: Color,
    val verified: Color,
    val crimsonBright: Color,
    val crimsonDeep: Color,
    val blushWash: Color,
    val pinkPlane: Color
)

private val LightExtended = TelefamExtendedColors(
    isDark = false,
    fieldFill = LightFieldFill,
    fieldBorder = LightFieldBorder,
    cardSurface = LightSurface,
    divider = LightDivider,
    textMuted = LightTextMuted,
    textSecondary = LightTextSecondary,
    verified = VerifiedEmerald,
    crimsonBright = TelefamCrimsonBright,
    crimsonDeep = TelefamCrimsonDeep,
    blushWash = TelefamBlush,
    pinkPlane = TelefamPinkPlane
)

private val DarkExtended = TelefamExtendedColors(
    isDark = true,
    fieldFill = DarkFieldFill,
    fieldBorder = DarkFieldBorder,
    cardSurface = DarkSurfaceElevated,
    divider = DarkDivider,
    textMuted = DarkTextMuted,
    textSecondary = DarkTextSecondary,
    verified = VerifiedEmerald,
    crimsonBright = TelefamCrimsonBright,
    crimsonDeep = TelefamCrimsonDeep,
    blushWash = Color(0xFF1A0B0E),
    pinkPlane = Color(0xFF5A1622)
)

val LocalTelefamColors = staticCompositionLocalOf { LightExtended }

private val LightScheme = lightColorScheme(
    primary = TelefamCrimson,
    onPrimary = Color.White,
    primaryContainer = TelefamBlushSoft,
    onPrimaryContainer = TelefamCrimsonDeep,
    secondary = TelefamCrimsonBright,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightFieldBorder,
    error = ErrorCrimson,
    onError = Color.White
)

private val DarkScheme = darkColorScheme(
    primary = TelefamCrimsonBright,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF330A11),
    onPrimaryContainer = Color(0xFFFFB4BE),
    secondary = TelefamCrimson,
    onSecondary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkFieldBorder,
    error = ErrorCrimson,
    onError = Color.White
)

val TelefamShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TelefamTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val extended = if (useDark) DarkExtended else LightExtended
    val scheme = if (useDark) DarkScheme else LightScheme

    CompositionLocalProvider(LocalTelefamColors provides extended) {
        MaterialTheme(
            colorScheme = scheme,
            typography = TelefamTypography,
            shapes = TelefamShapes,
            content = content
        )
    }
}
