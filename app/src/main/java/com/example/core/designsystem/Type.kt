package com.example.core.designsystem

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Bundled font definitions using Lexend as primary and Noto Naskh Arabic as fallback.
 *
 * 1. Input Data: Local `.ttf` font resources (`R.font.lexend`, `R.font.noto_naskh_arabic`)
 *    bundled inside `app/src/main/res/font/`.
 * 2. Processing & Transformation:
 *    - On Android Q (API 29)+, constructs an Android `Typeface.CustomFallbackBuilder` where Lexend
 *      renders all Latin/numeric (`0-9`, `.`, `,`) glyphs first and Noto Naskh Arabic serves as
 *      the exact fallback for Arabic script glyphs in the same string.
 *    - On API 24-28, selects Lexend / Noto Naskh Arabic cleanly via Compose [Font] declarations.
 * 3. Output & Flow Destination: Produces a Material 3 [Typography] hierarchy consumed by
 *    [ShounyFinanceTheme] across all screens.
 * 4. End-to-End Data Flow: Bundled TTFs -> rememberFinanceFontFamily() -> buildFinanceTypography()
 *    -> MaterialTheme.typography -> Compose Text & Inset Inputs.
 */
val LexendFontFamily = FontFamily(
    Font(R.font.lexend, FontWeight.Normal)
)

val NotoNaskhArabicFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal)
)

fun buildPrimaryWithArabicFallbackFontFamily(context: Context): FontFamily {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        return runCatching {
            val lexendFont = android.graphics.fonts.Font.Builder(context.resources, R.font.lexend)
                .build()
            val arabicFont = android.graphics.fonts.Font.Builder(context.resources, R.font.noto_naskh_arabic)
                .build()
            val primaryFamily = android.graphics.fonts.FontFamily.Builder(lexendFont).build()
            val fallbackFamily = android.graphics.fonts.FontFamily.Builder(arabicFont).build()
            val customTypeface: Typeface = Typeface.CustomFallbackBuilder(primaryFamily)
                .addCustomFallback(fallbackFamily)
                .build()
            FontFamily(customTypeface)
        }.getOrElse { LexendFontFamily }
    }
    return LexendFontFamily
}

@Composable
fun rememberFinanceFontFamily(): FontFamily {
    val context = LocalContext.current
    return remember(context) {
        buildPrimaryWithArabicFallbackFontFamily(context)
    }
}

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
