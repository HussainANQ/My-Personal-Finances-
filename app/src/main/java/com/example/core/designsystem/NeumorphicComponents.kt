package com.example.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.hypot

/**
 * Clears input focus and hides the soft keyboard whenever the user taps outside active inputs.
 *
 * 1. Input Data: Unconsumed pointer tap events bubbling up to a parent container or modal sheet.
 * 2. Processing & Transformation: Invokes `focusManager.clearFocus()` and `keyboardController?.hide()`.
 *    Because Compose children (text fields, buttons) consume their own taps, tapping another field
 *    or button behaves normally while tapping neutral background/cards clears focus cleanly.
 * 3. Output & Flow Destination: Mutates window focus state & hides soft keyboard.
 * 4. End-to-End Data Flow: Background Tap -> detectTapGestures -> FocusManager.clearFocus() -> UI.
 */
fun Modifier.clearFocusOnTapOutside(): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    this.pointerInput(focusManager, keyboardController) {
        detectTapGestures(
            onTap = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
            }
        )
    }
}

/**
 * Observes pointer taps in [PointerEventPass.Initial] without consuming events so that tapping
 * anywhere outside [anchorBoundsInWindow]—including cards, filter pills, or scrollable lists—
 * immediately clears focus from an active search bar and hides the keyboard.
 */
fun Modifier.clearFocusWhenTappedOutsideBounds(
    isFocused: Boolean,
    anchorBoundsInWindow: Rect?
): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    this
        .onGloballyPositioned { containerCoords = it }
        .pointerInput(isFocused, anchorBoundsInWindow, focusManager, keyboardController) {
            if (!isFocused || anchorBoundsInWindow == null) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val downPos = down.position
                var upPos = downPos
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    upPos = change.position
                    if (!change.pressed) {
                        val dist = hypot(
                            (upPos.x - downPos.x).toDouble(),
                            (upPos.y - downPos.y).toDouble()
                        )
                        val windowPos = containerCoords?.takeIf { it.isAttached }?.localToWindow(upPos)
                        if (dist <= viewConfiguration.touchSlop &&
                            (windowPos == null || !anchorBoundsInWindow.contains(windowPos))
                        ) {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        }
                        break
                    }
                }
            }
        }
}

@Composable
fun NeumorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    offset: Dp = 6.dp,
    blurRadius: Dp = 14.dp,
    surfaceColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .softDropShadow(
                cornerRadius = cornerRadius,
                offset = offset,
                blurRadius = blurRadius,
                surfaceColor = surfaceColor
            )
            .clip(RoundedCornerShape(cornerRadius))
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun NeumorphicReliefButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color? = null,
    contentColor: Color? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val neuColors = LocalNeumorphicColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val resolvedAccent = accentColor ?: if (isHovered) neuColors.surfaceElevated else neuColors.surface
    val resolvedContent = contentColor ?: neuColors.textPrimary

    val depthModifier = if (isPressed) {
        Modifier.softInnerShadow(
            cornerRadius = 16.dp,
            offset = 3.dp,
            blurRadius = 6.dp,
            backgroundColor = resolvedAccent
        )
    } else {
        Modifier.softDropShadow(
            cornerRadius = 16.dp,
            offset = if (isHovered) 6.dp else 5.dp,
            blurRadius = if (isHovered) 12.dp else 10.dp,
            surfaceColor = resolvedAccent
        )
    }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 600f),
        label = "relief_button_scale"
    )

    Row(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 48.dp)
            .hoverable(interactionSource = interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .then(depthModifier)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) resolvedContent else neuColors.textMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        SymbolAwareText(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) resolvedContent else neuColors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NeumorphicIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    size: Dp = 48.dp,
    testTag: String? = null
) {
    val neuColors = LocalNeumorphicColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val depthModifier = if (isPressed) {
        Modifier.softInnerShadow(
            cornerRadius = 14.dp,
            offset = 3.dp,
            blurRadius = 6.dp
        )
    } else {
        Modifier.softDropShadow(
            cornerRadius = 14.dp,
            offset = if (isHovered) 5.dp else 4.dp,
            blurRadius = 9.dp
        )
    }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 650f),
        label = "icon_button_scale"
    )

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .size(size)
            .minimumInteractiveComponentSize()
            .hoverable(interactionSource = interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .then(depthModifier)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: neuColors.textPrimary,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Tactile inset Neumorphic text field supporting IME Next/Done focus traversal and hardware Tab key navigation.
 */
@Composable
fun NeumorphicInsetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    required: Boolean = false,
    maxLength: Int? = null,
    showCounter: Boolean = maxLength != null,
    enabled: Boolean = true,
    helperText: String? = null,
    leadingIcon: ImageVector? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    textDirection: TextDirection? = null,
    fieldModifier: Modifier = Modifier,
    testTag: String? = null
) {
    val neuColors = LocalNeumorphicColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val effectiveKeyboardOptions = remember(keyboardOptions, imeAction) {
        keyboardOptions.copy(imeAction = imeAction)
    }

    val effectiveKeyboardActions = remember(imeAction, onImeAction, focusManager, keyboardController) {
        KeyboardActions(
            onNext = {
                onImeAction?.invoke() ?: focusManager.moveFocus(FocusDirection.Next)
            },
            onDone = {
                onImeAction?.invoke() ?: run {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            },
            onSearch = {
                onImeAction?.invoke() ?: run {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            }
        )
    }

    Column(modifier = modifier.alpha(if (enabled) 1f else 0.65f)) {
        if (!label.isNullOrBlank() || (maxLength != null && showCounter)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!label.isNullOrBlank()) {
                    val annotatedLabel = buildAnnotatedString {
                        append(label)
                        if (required) {
                            withStyle(SpanStyle(color = neuColors.coral, fontWeight = FontWeight.Bold)) {
                                append(" *")
                            }
                        }
                    }
                    Text(
                        text = annotatedLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = neuColors.textSecondary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                if (maxLength != null && showCounter) {
                    val atLimit = value.length >= maxLength
                    Text(
                        text = "${value.length}/$maxLength",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (atLimit) neuColors.coral else neuColors.textMuted
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .softInnerShadow(
                    cornerRadius = 16.dp,
                    offset = 4.dp,
                    blurRadius = 8.dp
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = neuColors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            textDirection = textDirection ?: TextDirection.Unspecified
                        ),
                        color = neuColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = { raw ->
                        val capped = if (maxLength != null) raw.take(maxLength) else raw
                        onValueChange(capped)
                    },
                    enabled = enabled,
                    singleLine = singleLine,
                    visualTransformation = visualTransformation,
                    keyboardOptions = effectiveKeyboardOptions,
                    keyboardActions = effectiveKeyboardActions,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = neuColors.textPrimary,
                        textDirection = textDirection ?: TextDirection.Unspecified
                    ),
                    cursorBrush = SolidColor(neuColors.emerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyDown &&
                                keyEvent.key == Key.Tab &&
                                !keyEvent.isCtrlPressed
                            ) {
                                focusManager.moveFocus(
                                    if (keyEvent.isShiftPressed) FocusDirection.Previous else FocusDirection.Next
                                )
                                true
                            } else {
                                false
                            }
                        }
                        .then(fieldModifier)
                        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                )
            }
            if (trailingContent != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingContent()
            }
        }
        if (!helperText.isNullOrBlank()) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.labelSmall,
                color = neuColors.textMuted,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}

@Composable
fun NeumorphicCategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selectedColor: Color? = null,
    testTag: String? = null,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val neuColors = LocalNeumorphicColors.current
    val activeColor = selectedColor ?: neuColors.emerald
    val interactionSource = remember { MutableInteractionSource() }

    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 620f),
        label = "pill_scale"
    )

    val surfaceMod = if (selected) {
        Modifier.softInnerShadow(
            cornerRadius = 50.dp,
            offset = 3.dp,
            blurRadius = 6.dp,
            backgroundColor = activeColor.copy(alpha = 0.16f)
        )
    } else {
        Modifier.softDropShadow(
            cornerRadius = 50.dp,
            offset = 3.dp,
            blurRadius = 7.dp
        )
    }

    Row(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .defaultMinSize(minHeight = 40.dp)
            .hoverable(interactionSource = interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .then(surfaceMod)
            .clip(RoundedCornerShape(50.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingContent != null) {
            leadingContent()
            Spacer(modifier = Modifier.width(6.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) activeColor else neuColors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        SymbolAwareText(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) activeColor else neuColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NeumorphicProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color? = null,
    height: Dp = 12.dp
) {
    val neuColors = LocalNeumorphicColors.current
    val resolvedFill = fillColor ?: neuColors.emerald
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "neumorphic_progress"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .softInnerShadow(
                cornerRadius = 50.dp,
                offset = 2.dp,
                blurRadius = 4.dp
            )
            .clip(RoundedCornerShape(50.dp))
            .padding(2.dp)
    ) {
        if (animatedProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .softDropShadow(
                        cornerRadius = 50.dp,
                        offset = 1.dp,
                        blurRadius = 3.dp,
                        surfaceColor = resolvedFill
                    )
                    .clip(RoundedCornerShape(50.dp))
            )
        }
    }
}

@Composable
fun NeumorphicEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val neuColors = LocalNeumorphicColors.current
    NeumorphicCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_ledger_1796749811179),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(140.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = neuColors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = neuColors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
