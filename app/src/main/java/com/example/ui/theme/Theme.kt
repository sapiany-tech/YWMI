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
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = GoldBright,
    onPrimary = EmeraldDeepest,
    primaryContainer = GoldSoftTint,
    onPrimaryContainer = GoldBright,
    secondary = EmeraldSoft,
    onSecondary = IvoryLight,
    secondaryContainer = DarkSurfaceHighest,
    onSecondaryContainer = InkLight,
    tertiary = GoldAntique,
    onTertiary = EmeraldDeepest,
    tertiaryContainer = DarkSurfaceElevated,
    onTertiaryContainer = GoldBright,
    background = EmeraldDark,
    onBackground = InkLight,
    surface = DarkSurface,
    onSurface = InkLight,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = InkLightMuted,
    surfaceContainerLowest = EmeraldDeepest,
    surfaceContainerLow = EmeraldDark,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceElevated,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkBorder,
    outlineVariant = DarkBorder.copy(alpha = 0.6f),
    error = Color(0xFFEF7A7A),
    onError = Color(0xFF2E0707),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFDADA)
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = IvoryLight,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = EmeraldDeepest,
    secondary = GoldDark,
    onSecondary = IvoryLight,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = InkDark,
    tertiary = GoldAntique,
    onTertiary = EmeraldDeepest,
    tertiaryContainer = GoldContainerLight,
    onTertiaryContainer = GoldDark,
    background = IvoryLight,
    onBackground = InkDark,
    surface = IvorySurface,
    onSurface = InkDark,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = InkDarkMuted,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = IvoryLight,
    surfaceContainer = IvorySurface,
    surfaceContainerHigh = IvorySurfaceVariant,
    surfaceContainerHighest = Color(0xFFE0D5C1),
    outline = IvoryBorder,
    outlineVariant = IvoryBorder.copy(alpha = 0.6f),
    error = ErrorSoft,
    onError = Color.White,
    errorContainer = Color(0xFFFDE7E7),
    onErrorContainer = Color(0xFF541010)
)

val YwmiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun YwmiTheme(
    darkThemeMode: String = "dark",
    fontScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val useDark = when (darkThemeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildYwmiTypography(fontScale.coerceIn(0.85f, 1.35f)),
            shapes = YwmiShapes,
            content = content
        )
    }
}
