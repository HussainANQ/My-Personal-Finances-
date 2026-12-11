package com.example.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Cool Slate Neumorphic color tokens paired with Emerald (positive) and Coral (negative) accents.
 *
 * 1. Input Data: Active Light vs. Dark theme mode resolved in [ShounyFinanceTheme].
 * 2. Processing & Transformation: Supplies matched background, surface, upper-left highlight,
 *    lower-right cast shadow, and semantic accent colors so Neumorphic depth stays subtle yet crisp.
 * 3. Output & Flow Destination: Exposed via [LocalNeumorphicColors] CompositionLocal and mapped to
 *    Material 3 `ColorScheme` tokens for seamless interoperability with M3 components.
 * 4. End-to-End Data Flow: UserPreferences (ThemePreference) -> ShounyFinanceTheme ->
 *    LocalNeumorphicColors + MaterialTheme.colorScheme -> NeumorphicModifiers & Compose Screens.
 */
@Immutable
data class NeumorphicColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceRecessed: Color,
    val lightShadow: Color,
    val darkShadow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val coral: Color,
    val coralContainer: Color,
    val slateAccent: Color,
    val slateAccentContainer: Color,
    val divider: Color,
    val isDark: Boolean
)

val LightNeumorphicColors = NeumorphicColors(
    background = Color(0xFFE6ECF2),
    surface = Color(0xFFEBF0F5),
    surfaceElevated = Color(0xFFF0F4F8),
    surfaceRecessed = Color(0xFFDDE5EE),
    lightShadow = Color(0xD9FFFFFF),
    darkShadow = Color(0xFFC2CCD7),
    textPrimary = Color(0xFF1A2433),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    emerald = Color(0xFF10B981),
    emeraldContainer = Color(0xFFD1FAE5),
    coral = Color(0xFFF43F5E),
    coralContainer = Color(0xFFFFE4E6),
    slateAccent = Color(0xFF3B82F6),
    slateAccentContainer = Color(0xFFDBEAFE),
    divider = Color(0xFFD3DCE6),
    isDark = false
)

val DarkNeumorphicColors = NeumorphicColors(
    background = Color(0xFF1E242D),
    surface = Color(0xFF232A34),
    surfaceElevated = Color(0xFF28303C),
    surfaceRecessed = Color(0xFF191F27),
    lightShadow = Color(0xFF2E3846),
    darkShadow = Color(0xFF11151B),
    textPrimary = Color(0xFFEDF2F7),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF94A3B8),
    emerald = Color(0xFF34D399),
    emeraldContainer = Color(0xFF064E3B),
    coral = Color(0xFFFB7185),
    coralContainer = Color(0xFF881337),
    slateAccent = Color(0xFF60A5FA),
    slateAccentContainer = Color(0xFF1E3A8A),
    divider = Color(0xFF2F3947),
    isDark = true
)

val LocalNeumorphicColors = staticCompositionLocalOf { LightNeumorphicColors }
