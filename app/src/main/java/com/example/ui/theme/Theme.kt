package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode { LIGHT, DARK, SYSTEM }

private val ColorSurfaceLowLight = androidx.compose.ui.graphics.Color(0xFFFCF9F5)

private val BecomeLightColorScheme = lightColorScheme(
    primary = DeepBurgundy,
    onPrimary = PureWhite,
    primaryContainer = SoftBlush,
    onPrimaryContainer = DeepBurgundy,
    secondary = ChampagneGold,
    onSecondary = Charcoal,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = Charcoal,
    tertiary = Wine,
    onTertiary = PureWhite,
    tertiaryContainer = BlushMuted,
    onTertiaryContainer = Wine,
    background = WarmCream,
    onBackground = Charcoal,
    surface = PureWhite,
    onSurface = Charcoal,
    surfaceVariant = Beige,
    onSurfaceVariant = CharcoalSoft,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = ColorSurfaceLowLight,
    surfaceContainer = Beige,
    surfaceContainerHigh = BeigeDeep,
    surfaceContainerHighest = SoftBlush,
    outline = BeigeDeep,
    outlineVariant = Beige,
    error = ErrorCrimson,
    onError = PureWhite
)

private val BecomeDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = Wine,
    onPrimaryContainer = WarmCream,
    secondary = DarkSecondary,
    onSecondary = Charcoal,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF3E3121),
    onSecondaryContainer = GoldSoft,
    tertiary = SoftBlush,
    onTertiary = DeepBurgundy,
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF3C232D),
    onTertiaryContainer = SoftBlush,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = androidx.compose.ui.graphics.Color(0xFF120F12),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFF372C35),
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFF42343F),
    outline = DarkOutline,
    outlineVariant = androidx.compose.ui.graphics.Color(0xFF352A33),
    error = androidx.compose.ui.graphics.Color(0xFFEF7A8A),
    onError = androidx.compose.ui.graphics.Color(0xFF4B0B15)
)

val BecomeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BecomeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) BecomeDarkColorScheme else BecomeLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BecomeTypography,
        shapes = BecomeShapes,
        content = content
    )
}
