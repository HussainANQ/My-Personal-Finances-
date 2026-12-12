package com.example.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Bundled font definition: a single merged TTF (Lexend Light for Latin/numerals, Noto Naskh
 * Arabic Regular for Arabic script, plus the custom rial sign U+FDFC).
 *
 * 1. Input Data: `R.font.lexend_light_naskh` bundled inside `app/src/main/res/font/`.
 * 2. Processing & Transformation: wraps the one file in a Compose [FontFamily]. No runtime
 *    fallback chain is needed because the file already contains Latin and Arabic glyphs.
 * 3. Output & Flow Destination: Produces a Material 3 [Typography] hierarchy consumed by
 *    [ShounyFinanceTheme] across all screens.
 * 4. End-to-End Data Flow: Bundled TTF -> rememberFinanceFontFamily() -> buildFinanceTypography()
 *    -> MaterialTheme.typography -> Compose Text & Inset Inputs.
 */
val LexendLightNaskhFontFamily = FontFamily(
    Font(R.font.lexend_light_naskh, FontWeight.Normal)
)

@Composable
fun rememberFinanceFontFamily(): FontFamily = LexendLightNaskhFontFamily

fun buildFinanceTypography(fontFamily: FontFamily): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)
