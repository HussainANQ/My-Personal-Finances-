package com.example.core.designsystem

import android.app.Activity
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.core.data.local.entity.ThemePreference

/**
 * Root Neumorphic Material 3 theme wrapper for شؤوني المالية / My Personal Finances.
 */
@Composable
fun ShounyFinanceTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(isDark, view) {
            val activity = view.context as? ComponentActivity
            if (activity != null) {
                activity.enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                WindowCompat.getInsetsController(activity.window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            } else {
                (view.context as? Activity)?.window?.let { window ->
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !isDark
                        isAppearanceLightNavigationBars = !isDark
                    }
                }
            }
            onDispose {}
        }
    }

    val targetColors = if (isDark) DarkNeumorphicColors else LightNeumorphicColors
    val neuColors = rememberAnimatedNeumorphicColors(targetColors = targetColors, isDark = isDark)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = neuColors.emerald,
            onPrimary = neuColors.background,
            primaryContainer = neuColors.emeraldContainer,
            secondary = neuColors.slateAccent,
            secondaryContainer = neuColors.slateAccentContainer,
            error = neuColors.coral,
            errorContainer = neuColors.coralContainer,
            background = neuColors.background,
            onBackground = neuColors.textPrimary,
            surface = neuColors.surface,
            onSurface = neuColors.textPrimary,
            surfaceVariant = neuColors.surfaceElevated,
            onSurfaceVariant = neuColors.textSecondary,
            outline = neuColors.divider
        )
    } else {
        lightColorScheme(
            primary = neuColors.emerald,
            onPrimary = neuColors.surfaceElevated,
            primaryContainer = neuColors.emeraldContainer,
            secondary = neuColors.slateAccent,
            secondaryContainer = neuColors.slateAccentContainer,
            error = neuColors.coral,
            errorContainer = neuColors.coralContainer,
            background = neuColors.background,
            onBackground = neuColors.textPrimary,
            surface = neuColors.surface,
            onSurface = neuColors.textPrimary,
            surfaceVariant = neuColors.surfaceElevated,
            onSurfaceVariant = neuColors.textSecondary,
            outline = neuColors.divider
        )
    }

    val fontFamily = rememberFinanceFontFamily()
    val typography = buildFinanceTypography(fontFamily)

    CompositionLocalProvider(LocalNeumorphicColors provides neuColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}

@Composable
private fun rememberAnimatedNeumorphicColors(
    targetColors: NeumorphicColors,
    isDark: Boolean
): NeumorphicColors {
    val background by animatedThemeColor(targetColors.background, "bg")
    val surface by animatedThemeColor(targetColors.surface, "surface")
    val surfaceElevated by animatedThemeColor(targetColors.surfaceElevated, "surface_elevated")
    val surfaceRecessed by animatedThemeColor(targetColors.surfaceRecessed, "surface_recessed")
    val lightShadow by animatedThemeColor(targetColors.lightShadow, "light_shadow")
    val darkShadow by animatedThemeColor(targetColors.darkShadow, "dark_shadow")
    val textPrimary by animatedThemeColor(targetColors.textPrimary, "text_primary")
    val textSecondary by animatedThemeColor(targetColors.textSecondary, "text_secondary")
    val textMuted by animatedThemeColor(targetColors.textMuted, "text_muted")
    val emerald by animatedThemeColor(targetColors.emerald, "emerald")
    val emeraldContainer by animatedThemeColor(targetColors.emeraldContainer, "emerald_container")
    val coral by animatedThemeColor(targetColors.coral, "coral")
    val coralContainer by animatedThemeColor(targetColors.coralContainer, "coral_container")
    val slateAccent by animatedThemeColor(targetColors.slateAccent, "slate_accent")
    val slateAccentContainer by animatedThemeColor(targetColors.slateAccentContainer, "slate_accent_container")
    val divider by animatedThemeColor(targetColors.divider, "divider")

    return NeumorphicColors(
        background = background,
        surface = surface,
        surfaceElevated = surfaceElevated,
        surfaceRecessed = surfaceRecessed,
        lightShadow = lightShadow,
        darkShadow = darkShadow,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        emerald = emerald,
        emeraldContainer = emeraldContainer,
        coral = coral,
        coralContainer = coralContainer,
        slateAccent = slateAccent,
        slateAccentContainer = slateAccentContainer,
        divider = divider,
        isDark = isDark
    )
}

@Composable
private fun animatedThemeColor(target: ComposeColor, label: String) = animateColorAsState(
    targetValue = target,
    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
    label = "theme_color_$label"
)
