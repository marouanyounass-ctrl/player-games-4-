package com.example.ui.theme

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

val LocalIsDarkTheme = staticCompositionLocalOf { true }

private val PartyDarkColorScheme = darkColorScheme(
    primary = PlayerBlue,
    onPrimary = ArcadeBgDeep,
    secondary = PlayerGreen,
    onSecondary = ArcadeBgDeep,
    tertiary = PlayerYellow,
    onTertiary = ArcadeBgDeep,
    error = ArcadeDanger,
    onError = ArcadeTextPrimary,
    background = ArcadeBg,
    onBackground = ArcadeTextPrimary,
    surface = ArcadeSurface,
    onSurface = ArcadeTextPrimary,
    surfaceVariant = ArcadeSurfaceHigh,
    onSurfaceVariant = ArcadeTextSecondary,
    outline = ArcadeBorder
)

private val PartyLightColorScheme = lightColorScheme(
    primary = Color(0xFF0288D1),
    onPrimary = Color.White,
    secondary = Color(0xFF00A152),
    onSecondary = Color.White,
    tertiary = Color(0xFFF5A623),
    onTertiary = Color(0xFF1A1E36),
    error = Color(0xFFD9264B),
    onError = Color.White,
    background = Color(0xFFF1F4FF),
    onBackground = Color(0xFF141936),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141936),
    surfaceVariant = Color(0xFFE6ECFF),
    onSurfaceVariant = Color(0xFF4F5A82),
    outline = Color(0xFFC5CEE8)
)

private val PartyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PartyBattleTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) PartyDarkColorScheme else PartyLightColorScheme
    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = scheme,
            typography = PartyTypography,
            shapes = PartyShapes,
            content = content
        )
    }
}
