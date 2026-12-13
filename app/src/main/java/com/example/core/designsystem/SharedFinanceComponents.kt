package com.example.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.data.local.entity.AppLanguage
import com.example.core.data.local.entity.DigitStyle
import com.example.core.data.local.entity.TimePeriodFilter
import com.example.core.data.local.entity.WalletEntity
import com.example.core.data.local.entity.WalletType
import com.example.core.data.preferences.UserPreferences
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.CurrencyInfo
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter
import java.util.Calendar

@Composable
fun WalletAvatarBadge(
    wallet: WalletEntity,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val accent = Color(wallet.colorHex)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        if (wallet.iconUri.isNotBlank()) {
            AsyncImage(
                model = wallet.iconUri,
                contentDescription = wallet.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
            )
        } else {
            val fallbackIcon = when (wallet.walletType) {
                WalletType.CASH -> Icons.Rounded.AccountBalanceWallet
                WalletType.BANK_ACCOUNT -> Icons.Rounded.AccountBalance
                WalletType.DIGITAL_WALLET -> Icons.Rounded.Smartphone
            }
            Icon(
                imageVector = fallbackIcon,
                contentDescription = wallet.name,
                tint = accent,
                modifier = Modifier.size(size * 0.5f)
            )
        }
    }
}

data class OverflowMenuAction(
    val label: String,
    val icon: ImageVector,
    val isDestructive: Boolean = false,
    val enabled: Boolean = true,
    val testTag: String? = null,
    val onClick: () -> Unit
)

/**
 * Shared overflow dropdown menu (`MoreVert` + `DropdownMenu`) that automatically groups
 * standard actions above a [HorizontalDivider] and destructive Delete actions below in Coral.
 */
@Composable
fun NeumorphicOverflowMenuButton(
    actions: List<OverflowMenuAction>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 40.dp,
    useNeumorphicSurface: Boolean = false,
    testTag: String? = null
) {
    val neuColors = LocalNeumorphicColors.current
    var expanded by remember { mutableStateOf(false) }

    val primaryActions = actions.filter { !it.isDestructive }
    val destructiveActions = actions.filter { it.isDestructive }

    Box(modifier = modifier) {
        if (useNeumorphicSurface) {
            NeumorphicIconButton(
                icon = Icons.Rounded.MoreVert,
                contentDescription = contentDescription,
                tint = neuColors.textSecondary,
                size = buttonSize,
                onClick = { expanded = true },
                testTag = testTag
            )
        } else {
            IconButton(
                onClick = { expanded = true },
                modifier = Modifier
                    .size(buttonSize)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = contentDescription,
                    tint = neuColors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = neuColors.surfaceElevated
        ) {
            primaryActions.forEach { action ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = action.label,
                            color = if (action.enabled) neuColors.textPrimary else neuColors.textMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = if (action.enabled) neuColors.slateAccent else neuColors.textMuted
                        )
                    },
                    enabled = action.enabled,
                    onClick = {
                        expanded = false
                        action.onClick()
                    },
                    modifier = if (action.testTag != null) Modifier.testTag(action.testTag) else Modifier
                )
            }
            if (primaryActions.isNotEmpty() && destructiveActions.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = neuColors.darkShadow.copy(alpha = 0.25f)
                )
            }
            destructiveActions.forEach { action ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = action.label,
                            color = if (action.enabled) neuColors.coral else neuColors.textMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = if (action.enabled) neuColors.coral else neuColors.textMuted
                        )
                    },
                    enabled = action.enabled,
                    onClick = {
                        expanded = false
                        action.onClick()
                    },
                    modifier = if (action.testTag != null) Modifier.testTag(action.testTag) else Modifier
                )
            }
        }
    }
}

/**
 * Shared selectable row displaying a currency's Flag, ISO 4217 code, symbol, and localized name.
 */
@Composable
fun CurrencyDirectoryRow(
    currency: CurrencyInfo,
    language: AppLanguage,
    selected: Boolean,
    isPrimaryLocked: Boolean,
    primaryBadgeText: String,
    testTagPrefix: String,
    onClick: () -> Unit
) {
    val neuColors = LocalNeumorphicColors.current
    NeumorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = !isPrimaryLocked, onClick = onClick)
            .testTag("${testTagPrefix}_${currency.iso}"),
        cornerRadius = 18.dp,
        surfaceColor = if (selected) neuColors.emeraldContainer.copy(alpha = 0.45f) else neuColors.surface,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = currency.flag,
                style = MaterialTheme.typography.headlineMedium
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = currency.iso,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.textPrimary
                    )
                    SymbolAwareText(
                        text = "• ${currency.symbol}",
                        style = MaterialTheme.typography.labelLarge,
                        color = neuColors.emerald
                    )
                }
                Text(
                    text = if (isPrimaryLocked) {
                        "${currency.localizedName(language)} ($primaryBadgeText)"
                    } else {
                        currency.localizedName(language)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = neuColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (selected || isPrimaryLocked) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = currency.iso,
                tint = when {
                    selected -> neuColors.emerald
                    isPrimaryLocked -> neuColors.slateAccent
                    else -> neuColors.textMuted
                }
            )
        }
    }
}

/**
 * Live VisualTransformation that renders thousands grouping commas (`,`) and localized digits
 * (`0-9` or `٠-٩`) inside numeric amount inputs while keeping raw ASCII state canonical.
 */
class AmountVisualTransformation(
    private val digitStyle: DigitStyle,
    private val groupingEnabled: Boolean
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val dotIndex = raw.indexOf('.')
        val intPartLength = if (dotIndex >= 0) dotIndex else raw.length
        val out = StringBuilder(raw.length + intPartLength / 3)
        val origToTrans = IntArray(raw.length + 1)
        val transToOrig = ArrayList<Int>(raw.length + intPartLength / 3 + 1)

        for (i in 0 until intPartLength) {
            origToTrans[i] = out.length
            val localizedChar = LocaleNumberFormatter.applyDigitStyle(raw[i].toString(), digitStyle)
            out.append(localizedChar)
            transToOrig.add(i)

            val remaining = intPartLength - 1 - i
            if (groupingEnabled && remaining > 0 && remaining % 3 == 0) {
                out.append(',')
                transToOrig.add(i + 1)
            }
        }

        for (i in intPartLength until raw.length) {
            origToTrans[i] = out.length
            val ch = raw[i]
            if (ch == '.') {
                out.append('.')
            } else {
                out.append(LocaleNumberFormatter.applyDigitStyle(ch.toString(), digitStyle))
            }
            transToOrig.add(i)
        }

        origToTrans[raw.length] = out.length
        transToOrig.add(raw.length)

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, raw.length)
                return origToTrans[clamped]
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, out.length)
                return transToOrig[clamped]
            }
        }
        return TransformedText(AnnotatedString(out.toString()), mapping)
    }
}

/**
 * Subtle legend indicating that `*` marks required form inputs.
 */
@Composable
fun RequiredFieldsLegend(modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val annotated = buildAnnotatedString {
        val text = strings.requiredFieldHint
        val starIdx = text.indexOf('*')
        if (starIdx >= 0) {
            append(text.substring(0, starIdx))
            withStyle(SpanStyle(color = neuColors.coral, fontWeight = FontWeight.Bold)) {
                append("*")
            }
            append(text.substring(starIdx + 1))
        } else {
            append(text)
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.labelSmall,
        color = neuColors.textMuted,
        modifier = modifier
    )
}

/**
 * Form field label displaying a Coral `*` marker when [required] is true.
 */
@Composable
fun RequiredSectionLabel(
    label: String,
    required: Boolean,
    modifier: Modifier = Modifier
) {
    val neuColors = LocalNeumorphicColors.current
    val annotated = buildAnnotatedString {
        append(label)
        if (required) {
            withStyle(SpanStyle(color = neuColors.coral, fontWeight = FontWeight.Bold)) {
                append(" *")
            }
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.labelMedium,
        color = neuColors.textSecondary,
        modifier = modifier
    )
}

/**
 * Formatted Neumorphic amount text field that reflects [UserPreferences.digitStyle],
 * [UserPreferences.decimalPlaces], live comma thousands grouping separators (`,`),
 * required markers, and optional balance clamping ([maxAmountE4]).
 */
@Composable
fun NeumorphicAmountTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    preferences: UserPreferences,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    maxAmountE4: Long? = null,
    enabled: Boolean = true,
    helperText: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    testTag: String? = null
) {
    val placeholder = remember(preferences.digitStyle, preferences.decimalPlaces, preferences.groupingEnabled) {
        LocaleNumberFormatter.formatMoneyDecimal(
            amountE4 = 0L,
            digitStyle = preferences.digitStyle,
            decimalPlaces = preferences.decimalPlaces,
            groupingEnabled = preferences.groupingEnabled
        )
    }
    val visualTransformation = remember(preferences.digitStyle, preferences.groupingEnabled) {
        AmountVisualTransformation(
            digitStyle = preferences.digitStyle,
            groupingEnabled = preferences.groupingEnabled
        )
    }
    val keyboardOptions = remember(preferences.decimalPlaces) {
        KeyboardOptions(
            keyboardType = if (preferences.decimalPlaces == 0) {
                KeyboardType.Number
            } else {
                KeyboardType.Decimal
            }
        )
    }

    NeumorphicInsetTextField(
        value = value,
        onValueChange = { raw ->
            onValueChange(
                InputLimits.sanitizeClampedAmountInput(
                    rawInput = raw,
                    decimalPlaces = preferences.decimalPlaces,
                    maxAmountE4 = maxAmountE4
                )
            )
        },
        label = label,
        required = required,
        showCounter = false,
        enabled = enabled,
        helperText = helperText,
        placeholder = placeholder,
        keyboardOptions = keyboardOptions,
        imeAction = imeAction,
        onImeAction = onImeAction,
        visualTransformation = visualTransformation,
        textDirection = TextDirection.Ltr,
        modifier = modifier,
        testTag = testTag
    )
}

/**
 * Top-of-form Amount input row placing the live-formatted amount field side-by-side with a
 * compact dropdown currency selector displaying only the user's configured currencies.
 */
@Composable
fun NeumorphicAmountWithCurrencyRow(
    amountText: String,
    onAmountChange: (String) -> Unit,
    amountLabel: String,
    currencyIso: String,
    onCurrencySelected: (String) -> Unit,
    preferences: UserPreferences,
    accentColor: Color,
    amountTestTag: String,
    currencyTestTag: String,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    maxAmountE4: Long? = null,
    amountEnabled: Boolean = true,
    amountHelperText: String? = null
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    var dropdownExpanded by remember { mutableStateOf(false) }

    val selectedInfo = remember(currencyIso) { CurrencyCatalog.findByIso(currencyIso) }
    val quickCurrencies = remember(preferences.activeCurrencyIsos, currencyIso) {
        (preferences.activeCurrencyIsos + currencyIso)
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        NeumorphicAmountTextField(
            value = amountText,
            onValueChange = onAmountChange,
            label = amountLabel,
            required = required,
            maxAmountE4 = maxAmountE4,
            enabled = amountEnabled,
            helperText = amountHelperText,
            preferences = preferences,
            imeAction = ImeAction.Next,
            modifier = Modifier.weight(1f),
            testTag = amountTestTag
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = strings.currencyLabel,
                style = MaterialTheme.typography.labelMedium,
                color = neuColors.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Box {
                val hasMultipleCurrencies = quickCurrencies.size > 1
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .softDropShadow(
                            cornerRadius = 16.dp,
                            offset = 3.dp,
                            blurRadius = 7.dp,
                            surfaceColor = neuColors.surfaceElevated
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (hasMultipleCurrencies) {
                                Modifier
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable(onClick = { dropdownExpanded = true })
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .testTag(currencyTestTag),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = selectedInfo.flag,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = selectedInfo.iso,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                    if (hasMultipleCurrencies) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = strings.chooseCurrency,
                            tint = neuColors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (hasMultipleCurrencies) {
                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        containerColor = neuColors.surfaceElevated
                    ) {
                        quickCurrencies.forEach { iso ->
                            val info = CurrencyCatalog.findByIso(iso)
                            val isSelected = iso.equals(currencyIso, ignoreCase = true)
                            DropdownMenuItem(
                                text = {
                                    SymbolAwareText(
                                        text = "${info.flag} ${info.iso} (${info.symbol})",
                                        color = if (isSelected) accentColor else neuColors.textPrimary
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    dropdownExpanded = false
                                    onCurrencySelected(iso)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen pinned Top App Bar for Add/Edit destinations featuring a back button,
 * semantic tinted icon badge, and bold screen title.
 */
@Composable
fun FormScreenTopAppBar(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backTestTag: String = "form_back_button"
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current

    Surface(
        color = neuColors.background,
        modifier = modifier
            .fillMaxWidth()
            .softDropShadow(
                cornerRadius = 0.dp,
                offset = 3.dp,
                blurRadius = 8.dp,
                surfaceColor = neuColors.background
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeumorphicIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = strings.backDesc,
                size = 44.dp,
                onClick = onBack,
                testTag = backTestTag
            )
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = neuColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Consistent sheet header with semantic tinted icon badge, bold title, and accessible Close button.
 */
@Composable
fun SheetHeaderRow(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = neuColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = strings.close,
                tint = neuColors.textSecondary
            )
        }
    }
}

/**
 * Interactive Material 3 DatePicker & TimePicker selector row preserving the user's chosen date and
 * time-of-day, with optional quick date presets (e.g., Today, Yesterday, or +7/+30/+90/+180 days).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateSelectorRow(
    label: String,
    dateEpochMillis: Long,
    preferences: UserPreferences,
    accentColor: Color,
    onDateSelected: (Long) -> Unit,
    quickPresets: List<Pair<String, Long>> = emptyList(),
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = neuColors.textSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1.35f)
                    .defaultMinSize(minHeight = 48.dp)
                    .softInnerShadow(cornerRadius = 14.dp, offset = 3.dp, blurRadius = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(onClick = { showDatePicker = true })
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("sheet_date_picker_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = LocaleNumberFormatter.formatDate(
                        epochMillis = dateEpochMillis,
                        language = preferences.language,
                        digitStyle = preferences.digitStyle
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = neuColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .softInnerShadow(cornerRadius = 14.dp, offset = 3.dp, blurRadius = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(onClick = { showTimePicker = true })
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("sheet_time_picker_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = strings.timeLabel,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = LocaleNumberFormatter.formatTime(
                        epochMillis = dateEpochMillis,
                        language = preferences.language,
                        digitStyle = preferences.digitStyle
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = neuColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (quickPresets.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPresets.forEach { (presetLabel, presetMillis) ->
                    val isSameDay = LocaleNumberFormatter.startOfDayMillis(dateEpochMillis) ==
                        LocaleNumberFormatter.startOfDayMillis(presetMillis)
                    NeumorphicCategoryPill(
                        label = presetLabel,
                        selected = isSameDay,
                        selectedColor = accentColor,
                        onClick = { onDateSelected(presetMillis) }
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dateEpochMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedUtcMillis ->
                            onDateSelected(
                                LocaleNumberFormatter.mergeDateWithExistingTime(
                                    existingEpochMillis = dateEpochMillis,
                                    pickedUtcMidnightMillis = pickedUtcMillis
                                )
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.save, color = accentColor)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel, color = neuColors.textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val initialCal = remember(dateEpochMillis) {
            Calendar.getInstance().apply { timeInMillis = dateEpochMillis }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = initialCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = initialCal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = neuColors.surfaceElevated,
            title = {
                Text(
                    text = strings.pickTimeTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = neuColors.textPrimary
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDateSelected(
                            LocaleNumberFormatter.updateTimeKeepingDate(
                                existingEpochMillis = dateEpochMillis,
                                hourOfDay = timePickerState.hour,
                                minute = timePickerState.minute
                            )
                        )
                        showTimePicker = false
                    }
                ) {
                    Text(strings.save, color = accentColor)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(strings.cancel, color = neuColors.textSecondary)
                }
            }
        )
    }
}

/**
 * Shared modal bottom-sheet footer displaying inline validation feedback (visible above the scrim)
 * alongside balanced Cancel & Save relief buttons.
 */
@Composable
fun SheetActionFooter(
    errorMessage: String?,
    accentColor: Color,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    saveTestTag: String,
    modifier: Modifier = Modifier,
    applyWindowInsets: Boolean = false
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val insetsMod = if (applyWindowInsets) {
        Modifier
            .navigationBarsPadding()
            .imePadding()
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(insetsMod),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!errorMessage.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(neuColors.coralContainer.copy(alpha = 0.7f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = neuColors.coral,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = neuColors.coral
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeumorphicReliefButton(
                text = strings.cancel,
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            )
            NeumorphicReliefButton(
                text = strings.save,
                accentColor = accentColor,
                contentColor = neuColors.surfaceElevated,
                onClick = onSave,
                modifier = Modifier.weight(1f),
                testTag = saveTestTag
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

data class SegmentedOption<T>(
    val value: T,
    val label: String,
    val activeColor: Color? = null,
    val testTag: String? = null
)

/**
 * Compact, single-row segmented control housed in a recessed Neumorphic track to minimize vertical height.
 */
@Composable
fun <T> CompactSegmentedBar(
    options: List<SegmentedOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val neuColors = LocalNeumorphicColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .softInnerShadow(
                cornerRadius = 14.dp,
                offset = 2.dp,
                blurRadius = 5.dp
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { option ->
            val isSelected = option.value == selected
            val accent = option.activeColor ?: neuColors.emerald
            val itemModifier = if (isSelected) {
                Modifier.softDropShadow(
                    cornerRadius = 11.dp,
                    offset = 2.dp,
                    blurRadius = 5.dp,
                    surfaceColor = neuColors.surfaceElevated
                )
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(if (option.testTag != null) Modifier.testTag(option.testTag) else Modifier)
                    .defaultMinSize(minHeight = 36.dp)
                    .then(itemModifier)
                    .clip(RoundedCornerShape(11.dp))
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(
                        interactionSource = null,
                        indication = ripple(),
                        onClick = { onSelect(option.value) }
                    )
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isSelected) accent else neuColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Compact period navigator displaying Weekly / Monthly / Yearly label and `<` `>` stepping controls.
 */
@Composable
fun PeriodNavigatorRow(
    period: TimePeriodFilter,
    offset: Int,
    preferences: UserPreferences,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    if (period == TimePeriodFilter.ALL_TIME) return

    val label = LocaleNumberFormatter.formatPeriodRangeLabel(
        period = period,
        offset = offset,
        firstDayOfWeek = preferences.firstDayOfWeek,
        language = preferences.language,
        digitStyle = preferences.digitStyle,
        allTimeLabel = strings.allTimeFilter
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPrevious,
            modifier = Modifier
                .size(36.dp)
                .testTag("period_prev_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = strings.previousPeriodDesc,
                tint = neuColors.textSecondary
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = neuColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        IconButton(
            onClick = onNext,
            enabled = offset < 0,
            modifier = Modifier
                .size(36.dp)
                .testTag("period_next_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = strings.nextPeriodDesc,
                tint = if (offset < 0) neuColors.textSecondary else neuColors.textMuted.copy(alpha = 0.4f)
            )
        }
    }
}
