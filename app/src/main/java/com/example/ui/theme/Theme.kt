package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LocalNovaSemanticColors = staticCompositionLocalOf { LightNovaSemanticColors }

object NovaThemeDefaults {
    val colors: NovaSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalNovaSemanticColors.current
}

private val NovaDarkColorScheme = darkColorScheme(
    primary = NovaPrimaryDark,
    onPrimary = NovaOnPrimaryDark,
    primaryContainer = NovaPrimaryContainerDark,
    onPrimaryContainer = NovaOnPrimaryContainerDark,
    secondary = NovaSecondaryDark,
    onSecondary = NovaOnPrimaryDark,
    secondaryContainer = NovaSecondaryContainerDark,
    onSecondaryContainer = NovaOnSecondaryContainerDark,
    tertiary = NovaSkyLight,
    onTertiary = NovaNavyDeep,
    background = NovaBackgroundDark,
    onBackground = NovaTextPrimaryDark,
    surface = NovaSurfaceDark,
    onSurface = NovaTextPrimaryDark,
    surfaceVariant = NovaSurfaceVariantDark,
    onSurfaceVariant = NovaTextSecondaryDark,
    surfaceContainerLowest = NovaBackgroundDark,
    surfaceContainerLow = Color(0xFF061538),
    surfaceContainer = NovaSurfaceDark,
    surfaceContainerHigh = NovaSurfaceVariantDark,
    surfaceContainerHighest = Color(0xFF173672),
    outline = NovaOutlineDark,
    outlineVariant = NovaOutlineVariantDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

private val NovaLightColorScheme = lightColorScheme(
    primary = NovaNavy,
    onPrimary = Color.White,
    primaryContainer = NovaNavyContainer,
    onPrimaryContainer = NovaOnNavyContainer,
    secondary = NovaSky,
    onSecondary = Color.White,
    secondaryContainer = NovaSkyContainer,
    onSecondaryContainer = NovaOnSkyContainer,
    tertiary = NovaTeal,
    onTertiary = Color.White,
    background = NovaBackgroundLight,
    onBackground = NovaTextPrimaryLight,
    surface = NovaSurfaceLight,
    onSurface = NovaTextPrimaryLight,
    surfaceVariant = NovaSurfaceVariantLight,
    onSurfaceVariant = NovaTextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FBFD),
    surfaceContainer = Color(0xFFF1F5FA),
    surfaceContainerHigh = Color(0xFFE9EFF6),
    surfaceContainerHighest = Color(0xFFDFE7F1),
    outline = NovaOutlineLight,
    outlineVariant = NovaOutlineVariantLight,
    error = NovaDanger,
    onError = Color.White,
    errorContainer = NovaDangerContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

val NovaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NovaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NovaDarkColorScheme else NovaLightColorScheme
    val semanticColors = if (darkTheme) DarkNovaSemanticColors else LightNovaSemanticColors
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

    CompositionLocalProvider(LocalNovaSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = NovaShapes,
            content = content
        )
    }
}
