package com.example.core.designsystem

import android.graphics.BlurMaskFilter
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import androidx.core.graphics.withClip
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Draws an extruded Neumorphic outer soft drop shadow using dual opposing light and dark layers.
 *
 * 1. Input Data:
 *    - [cornerRadius]: Corner rounding of the sculpted card/button surface.
 *    - [offset]: Directional displacement separating the top-left highlight and bottom-right shadow.
 *    - [blurRadius]: Gaussian blur spread applied via Android native `BlurMaskFilter`.
 *    - [surfaceColor], [lightShadowColor], [darkShadowColor]: Cool Slate palette tokens.
 *    - [mirrorInRtl]: Mirrors horizontal light-source direction automatically in `LayoutDirection.Rtl`.
 * 2. Processing & Transformation:
 *    Inside Compose `drawBehind`, allocates native Android Paint instances with `BlurMaskFilter`
 *    and draws two offset rounded rectangles (highlight first, dark cast shadow second) before
 *    painting the solid [surfaceColor] body cleanly over the center so shadows frame the perimeter.
 * 3. Output & Flow Destination:
 *    Renders directly onto the Compose `Canvas` layer underneath the modifier's child content.
 * 4. End-to-End Data Flow:
 *    NeumorphicColors (Theme) -> softDropShadow(Modifier) -> DrawScope Native Canvas -> Screen UI.
 */
fun Modifier.softDropShadow(
    cornerRadius: Dp = 20.dp,
    offset: Dp = 6.dp,
    blurRadius: Dp = 12.dp,
    surfaceColor: Color? = null,
    lightShadowColor: Color? = null,
    darkShadowColor: Color? = null,
    mirrorInRtl: Boolean = true
): Modifier = composed {
    val neuColors = LocalNeumorphicColors.current
    val layoutDirection = LocalLayoutDirection.current
    val resolvedSurface = surfaceColor ?: neuColors.surface
    val resolvedLight = lightShadowColor ?: neuColors.lightShadow
    val resolvedDark = darkShadowColor ?: neuColors.darkShadow
    val horizontalSign = if (mirrorInRtl && layoutDirection == LayoutDirection.Rtl) -1f else 1f

    this.drawBehind {
        val cornerPx = cornerRadius.toPx()
        val offsetPx = offset.toPx()
        val blurPx = blurRadius.toPx().coerceAtLeast(0.5f)
        val dx = offsetPx * horizontalSign
        val dy = offsetPx

        drawIntoCanvas { canvas ->
            val nativeCanvas = canvas.nativeCanvas

            // 1. Light highlight shadow (upper-left in LTR, mirrored in RTL)
            val lightPaint = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                color = resolvedLight.toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            nativeCanvas.drawRoundRect(
                -dx,
                -dy,
                size.width - dx,
                size.height - dy,
                cornerPx,
                cornerPx,
                lightPaint
            )

            // 2. Dark cast shadow (lower-right in LTR, mirrored in RTL)
            val darkPaint = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                color = resolvedDark.toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            nativeCanvas.drawRoundRect(
                dx,
                dy,
                size.width + dx,
                size.height + dy,
                cornerPx,
                cornerPx,
                darkPaint
            )

            // 3. Solid surface plate covering internal shadow overlap
            val surfacePaint = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                color = resolvedSurface.toArgb()
            }
            nativeCanvas.drawRoundRect(
                0f,
                0f,
                size.width,
                size.height,
                cornerPx,
                cornerPx,
                surfacePaint
            )
        }
    }
}

/**
 * Draws a recessed Neumorphic inner inset shadow creating a tactile pressed or sunken cavity.
 *
 * 1. Input Data:
 *    - [cornerRadius]: Corner rounding matching the inset container (text field, track, pressed button).
 *    - [offset]: Depth offset controlling how far the inner rim shadow penetrates inward.
 *    - [blurRadius]: Softness of the inner shadow falloff.
 *    - [backgroundColor], [lightShadowColor], [darkShadowColor]: Palette tokens for the cavity floor and rims.
 *    - [mirrorInRtl]: Adjusts light-angle X vector for RTL layouts.
 * 2. Processing & Transformation:
 *    Uses Compose `drawWithContent`:
 *    - Paints the recessed floor ([backgroundColor]) first, then renders child content (`drawContent()`).
 *    - Clips to the rounded rectangle bounds and uses an `EVEN_ODD` inverted cutout Android `Path`
 *      (an expanded outer frame minus a shifted inner rounded hole) drawn with `BlurMaskFilter`.
 *      Because the interior is hollow and clipped to component bounds, the blur radiates strictly
 *      inward along the top-left dark edge and bottom-right light rim.
 * 3. Output & Flow Destination:
 *    Composites smooth inner depth directly on the Canvas over the recessed background and under/around
 *    text fields, progress tracks, and pressed pills.
 * 4. End-to-End Data Flow:
 *    NeumorphicColors -> softInnerShadow(Modifier) -> Clipped Native Canvas EVEN_ODD Blur -> Compose UI.
 */
fun Modifier.softInnerShadow(
    cornerRadius: Dp = 16.dp,
    offset: Dp = 4.dp,
    blurRadius: Dp = 8.dp,
    backgroundColor: Color? = null,
    lightShadowColor: Color? = null,
    darkShadowColor: Color? = null,
    mirrorInRtl: Boolean = true
): Modifier = composed {
    val neuColors = LocalNeumorphicColors.current
    val layoutDirection = LocalLayoutDirection.current
    val resolvedBg = backgroundColor ?: neuColors.surfaceRecessed
    val resolvedLight = lightShadowColor ?: neuColors.lightShadow
    val resolvedDark = darkShadowColor ?: neuColors.darkShadow
    val horizontalSign = if (mirrorInRtl && layoutDirection == LayoutDirection.Rtl) -1f else 1f

    this.drawWithContent {
        val cornerPx = cornerRadius.toPx()
        val offsetPx = offset.toPx()
        val blurPx = blurRadius.toPx().coerceAtLeast(0.5f)
        val dx = offsetPx * horizontalSign
        val dy = offsetPx

        // Paint recessed floor first
        drawIntoCanvas { canvas ->
            val bgPaint = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                color = resolvedBg.toArgb()
            }
            canvas.nativeCanvas.drawRoundRect(
                0f,
                0f,
                size.width,
                size.height,
                cornerPx,
                cornerPx,
                bgPaint
            )
        }

        // Draw child text / icons inside the cavity
        drawContent()

        // Overlay clipped inner shadows along rim
        drawIntoCanvas { canvas ->
            val nativeCanvas = canvas.nativeCanvas
            val clipPath = AndroidPath().apply {
                addRoundRect(
                    RectF(0f, 0f, size.width, size.height),
                    cornerPx,
                    cornerPx,
                    AndroidPath.Direction.CW
                )
            }
            val spread = blurPx * 2.5f + offsetPx * 2f

            nativeCanvas.withClip(clipPath) {
                // Dark top-left inner shadow via EVEN_ODD inverse cutout shifted (+dx, +dy)
                val darkCutoutPath = AndroidPath().apply {
                    fillType = AndroidPath.FillType.EVEN_ODD
                    addRect(
                        -spread,
                        -spread,
                        size.width + spread,
                        size.height + spread,
                        AndroidPath.Direction.CW
                    )
                    addRoundRect(
                        RectF(dx, dy, size.width + dx, size.height + dy),
                        cornerPx,
                        cornerPx,
                        AndroidPath.Direction.CW
                    )
                }
                val darkInnerPaint = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = resolvedDark.toArgb()
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
                nativeCanvas.drawPath(darkCutoutPath, darkInnerPaint)

                // Light bottom-right inner rim highlight via EVEN_ODD cutout shifted (-dx, -dy)
                val lightCutoutPath = AndroidPath().apply {
                    fillType = AndroidPath.FillType.EVEN_ODD
                    addRect(
                        -spread,
                        -spread,
                        size.width + spread,
                        size.height + spread,
                        AndroidPath.Direction.CW
                    )
                    addRoundRect(
                        RectF(-dx, -dy, size.width - dx, size.height - dy),
                        cornerPx,
                        cornerPx,
                        AndroidPath.Direction.CW
                    )
                }
                val lightInnerPaint = Paint().asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = resolvedLight.toArgb()
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
                nativeCanvas.drawPath(lightCutoutPath, lightInnerPaint)
            }
        }
    }
}
