package com.example.core.designsystem

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp
import com.example.R

const val SAUDI_RIYAL_UNICODE = "\u20C1"
private const val INLINE_SAR_ID = "sar_symbol"

/**
 * Text composable that automatically renders any occurrence of the official Saudi Riyal Unicode
 * sign ([SAUDI_RIYAL_UNICODE] / U+20C1) using the crisp SAMA vector drawable ([R.drawable.ic_saudi_riyal])
 * matched to the active text color and font size.
 *
 * 1. Input Data: Any localized display string (formatted amount, currency label, or button text).
 * 2. Processing & Transformation: Scans for U+20C1 and replaces it with Compose [InlineTextContent]
 *    so devices and bundled fonts without Unicode 17.0 glyphs render the exact official SAMA mark.
 * 3. Output & Flow Destination: Renders a single seamlessly aligned [Text] composable.
 * 4. End-to-End Data Flow: LocaleNumberFormatter / CurrencyCatalog -> SymbolAwareText -> Canvas.
 */
@Composable
fun SymbolAwareText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    testTag: String? = null
) {
    val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier
    if (!text.contains(SAUDI_RIYAL_UNICODE)) {
        Text(
            text = text,
            modifier = taggedModifier,
            color = color,
            style = style,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = overflow
        )
        return
    }

    val resolvedColor = if (color != Color.Unspecified) {
        color
    } else if (style.color != Color.Unspecified) {
        style.color
    } else {
        LocalContentColor.current
    }
    val glyphSize: TextUnit = if (style.fontSize.isUnspecified) 16.sp else style.fontSize * 1.05f

    val annotated = remember(text) {
        buildAnnotatedString {
            val parts = text.split(SAUDI_RIYAL_UNICODE)
            parts.forEachIndexed { index, part ->
                append(part)
                if (index < parts.lastIndex) {
                    appendInlineContent(INLINE_SAR_ID, SAUDI_RIYAL_UNICODE)
                }
            }
        }
    }

    val inlineContent = remember(glyphSize, resolvedColor) {
        mapOf(
            INLINE_SAR_ID to InlineTextContent(
                Placeholder(
                    width = glyphSize,
                    height = glyphSize,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                )
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_saudi_riyal),
                    contentDescription = "SAR",
                    tint = resolvedColor,
                    modifier = Modifier.fillMaxSize()
                )
            }
        )
    }

    Text(
        text = annotated,
        inlineContent = inlineContent,
        modifier = taggedModifier,
        color = color,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow
    )
}
