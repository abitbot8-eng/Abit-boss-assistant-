package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeStyle

private val LumiLightColorScheme = lightColorScheme(
    primary = LumiPurple,
    onPrimary = Color.White,
    primaryContainer = LavenderSurface,
    onPrimaryContainer = LumiPurple,
    secondary = LumiPink,
    onSecondary = Color.White,
    secondaryContainer = LumiSoftPink,
    onSecondaryContainer = Color(0xFF9D174D),
    tertiary = LumiCyan,
    onTertiary = Color.White,
    tertiaryContainer = LumiSoftCyan,
    onTertiaryContainer = Color(0xFF0E7490),
    background = PearlBackground,
    onBackground = InkPrimary,
    surface = PureWhiteCard,
    onSurface = InkPrimary,
    surfaceVariant = LavenderSurface,
    onSurfaceVariant = InkSecondary,
    outline = LavenderBorder,
    error = RoseAlert,
    onError = Color.White
)

private val LumiAuroraDarkColorScheme = darkColorScheme(
    primary = LumiLavender,
    onPrimary = Color(0xFF1A1033),
    primaryContainer = AuroraDarkSurface,
    onPrimaryContainer = AuroraTextPrimary,
    secondary = Color(0xFFF472B6),
    onSecondary = Color(0xFF3B0722),
    secondaryContainer = Color(0xFF4A1942),
    onSecondaryContainer = Color(0xFFFCE7F3),
    tertiary = Color(0xFF22D3EE),
    onTertiary = Color(0xFF083344),
    tertiaryContainer = Color(0xFF164E63),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = AuroraDarkBg,
    onBackground = AuroraTextPrimary,
    surface = AuroraDarkCard,
    onSurface = AuroraTextPrimary,
    surfaceVariant = AuroraDarkSurface,
    onSurfaceVariant = AuroraTextSecondary,
    outline = AuroraDarkBorder,
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519)
)

val LumiShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun LumiAiTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.CUTE_PEARL,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeStyle) {
        AppThemeStyle.CUTE_PEARL -> LumiLightColorScheme
        AppThemeStyle.FUTURISTIC_AURORA -> LumiAuroraDarkColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LumiTypography,
        shapes = LumiShapes,
        content = content
    )
}
