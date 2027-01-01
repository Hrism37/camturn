package com.hrism37.camturn.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightScheme = lightColorScheme(
    primary = Color(0xFF7A5F00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDF9E),
    onPrimaryContainer = Color(0xFF261A00),
    inversePrimary = Color(0xFFE7C25D),
    secondary = Color(0xFF4E5D68),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1E5F2),
    onSecondaryContainer = Color(0xFF0B1D27),
    tertiary = Color(0xFF3D665A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC0EBDB),
    onTertiaryContainer = Color(0xFF002019),
    background = Color(0xFFFCF9F2),
    onBackground = Color(0xFF1D1B16),
    surface = Color(0xFFFCF9F2),
    onSurface = Color(0xFF1D1B16),
    surfaceVariant = Color(0xFFE6E0D4),
    onSurfaceVariant = Color(0xFF4C4639),
    surfaceTint = Color(0xFF7A5F00),
    inverseSurface = Color(0xFF32302A),
    inverseOnSurface = Color(0xFFF4F0E7),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF7E7666),
    outlineVariant = Color(0xFFCFC5B2),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFCF9F2),
    surfaceContainer = Color(0xFFF1EDE6),
    surfaceContainerHigh = Color(0xFFEBE8E1),
    surfaceContainerHighest = Color(0xFFE5E2DB),
    surfaceContainerLow = Color(0xFFF6F3EC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDCD9D0),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFE7C25D),
    onPrimary = Color(0xFF3F2E00),
    primaryContainer = Color(0xFF5A4500),
    onPrimaryContainer = Color(0xFFFFDF9E),
    inversePrimary = Color(0xFF7A5F00),
    secondary = Color(0xFFB6C9D6),
    onSecondary = Color(0xFF20323D),
    secondaryContainer = Color(0xFF374955),
    onSecondaryContainer = Color(0xFFD2E6F3),
    tertiary = Color(0xFFA4D0C1),
    onTertiary = Color(0xFF0A372D),
    tertiaryContainer = Color(0xFF234F44),
    onTertiaryContainer = Color(0xFFC0ECDB),
    background = Color(0xFF12130F),
    onBackground = Color(0xFFE5E2D9),
    surface = Color(0xFF12130F),
    onSurface = Color(0xFFE5E2D9),
    surfaceVariant = Color(0xFF4C4639),
    onSurfaceVariant = Color(0xFFD0C7B7),
    surfaceTint = Color(0xFFE7C25D),
    inverseSurface = Color(0xFFE5E2D9),
    inverseOnSurface = Color(0xFF32302A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF999080),
    outlineVariant = Color(0xFF4C4639),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF383832),
    surfaceContainer = Color(0xFF1E1F1B),
    surfaceContainerHigh = Color(0xFF292A25),
    surfaceContainerHighest = Color(0xFF343530),
    surfaceContainerLow = Color(0xFF1A1B17),
    surfaceContainerLowest = Color(0xFF0D0E0A),
    surfaceDim = Color(0xFF12130F),
)

private val CamTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 60.sp,
        lineHeight = 64.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 48.sp,
        lineHeight = 54.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

private val CamShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CamTurnTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = CamTypography,
        shapes = CamShapes,
        content = content,
    )
}
