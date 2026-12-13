package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppAppearance(val key: String) {
    OBSIDIAN("obsidian"),
    MIDNIGHT("midnight"),
    LIGHT("light");

    companion object {
        fun fromKey(key: String?): AppAppearance =
            entries.firstOrNull { it.key == key } ?: OBSIDIAN
    }
}

private val ObsidianColorScheme = darkColorScheme(
    primary = TagwatPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2E1E5C),
    onPrimaryContainer = TagwatPurpleGlow,
    secondary = TagwatCyan,
    onSecondary = Color(0xFF001F26),
    secondaryContainer = Color(0xFF0B3642),
    onSecondaryContainer = TagwatCyanGlow,
    tertiary = TagwatBlue,
    onTertiary = Color.White,
    background = TagwatObsidian,
    onBackground = TagwatTextPrimary,
    surface = TagwatSurfaceDark,
    onSurface = TagwatTextPrimary,
    surfaceVariant = TagwatSurfaceElevated,
    onSurfaceVariant = TagwatTextSecondary,
    outline = Color(0xFF2D3250),
    outlineVariant = Color(0xFF1E2238),
    error = TagwatError,
    onError = Color.White
)

private val MidnightColorScheme = darkColorScheme(
    primary = TagwatBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF172C57),
    onPrimaryContainer = Color(0xFF93C5FD),
    secondary = TagwatCyan,
    onSecondary = Color(0xFF001F26),
    secondaryContainer = Color(0xFF0D3D4F),
    onSecondaryContainer = TagwatCyanGlow,
    tertiary = TagwatPurple,
    onTertiary = Color.White,
    background = MidnightBg,
    onBackground = TagwatTextPrimary,
    surface = MidnightSurface,
    onSurface = TagwatTextPrimary,
    surfaceVariant = MidnightElevated,
    onSurfaceVariant = TagwatTextSecondary,
    outline = Color(0xFF293B63),
    outlineVariant = Color(0xFF1C2B4B),
    error = TagwatError,
    onError = Color.White
)

private val TagwatLightColorScheme = lightColorScheme(
    primary = Color(0xFF6D28D9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF083344),
    tertiary = Color(0xFF2563EB),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val TagwatShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TagwatTheme(
    appearance: AppAppearance = AppAppearance.OBSIDIAN,
    content: @Composable () -> Unit
) {
    val colorScheme = when (appearance) {
        AppAppearance.OBSIDIAN -> ObsidianColorScheme
        AppAppearance.MIDNIGHT -> MidnightColorScheme
        AppAppearance.LIGHT -> TagwatLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = TagwatShapes,
        content = content
    )
}
