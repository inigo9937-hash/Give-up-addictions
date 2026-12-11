package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RebornLightColors = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = SageSoft,
    onPrimaryContainer = ForestDeep,
    secondary = DawnAmber,
    onSecondary = ForestDeep,
    secondaryContainer = DawnAmberSoft,
    onSecondaryContainer = ForestDeep,
    tertiary = SageGlow,
    onTertiary = Color.White,
    tertiaryContainer = MistCard,
    onTertiaryContainer = ForestDeep,
    background = MistLight,
    onBackground = TextDark,
    surface = MistSurface,
    onSurface = TextDark,
    surfaceVariant = MistCard,
    onSurfaceVariant = TextMutedDark,
    outline = LightOutline,
    error = TerracottaAlert,
    onError = Color.White,
    errorContainer = TerracottaSoft,
    onErrorContainer = TerracottaAlert,
)

private val RebornDarkColors = darkColorScheme(
    primary = SageGlow,
    onPrimary = ForestDeep,
    primaryContainer = ForestPrimary,
    onPrimaryContainer = SageSoft,
    secondary = DawnAmber,
    onSecondary = ForestDeep,
    secondaryContainer = Color(0xFF4A3514),
    onSecondaryContainer = DawnAmberSoft,
    tertiary = SageSoft,
    onTertiary = ForestDeep,
    tertiaryContainer = NightCard,
    onTertiaryContainer = TextLight,
    background = NightCanvas,
    onBackground = TextLight,
    surface = NightSurface,
    onSurface = TextLight,
    surfaceVariant = NightCard,
    onSurfaceVariant = TextMutedLight,
    outline = NightOutline,
    error = Color(0xFFF27D6D),
    onError = NightCanvas,
    errorContainer = Color(0xFF4D1E18),
    onErrorContainer = Color(0xFFFFDAD4),
)

val RebornShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun RebornTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (isDark) RebornDarkColors else RebornLightColors,
        typography = RebornTypography,
        shapes = RebornShapes,
        content = content,
    )
}
