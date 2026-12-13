package com.example.feature.wallets

import com.example.core.money.Money
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.entity.WalletMovementType
import com.example.core.data.local.entity.WalletType
import com.example.core.designsystem.AdaptiveFormBody
import com.example.core.designsystem.AmountVisualTransformation
import com.example.core.designsystem.CompactSegmentedBar
import com.example.core.designsystem.DateSelectorRow
import com.example.core.designsystem.FormScreenTopAppBar
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicAmountTextField
import com.example.core.designsystem.NeumorphicAmountWithCurrencyRow
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicCategoryPill
import com.example.core.designsystem.NeumorphicCurrencyDropdownPill
import com.example.core.designsystem.NeumorphicIconButton
import com.example.core.designsystem.NeumorphicInsetTextField
import com.example.core.designsystem.RequiredFieldsLegend
import com.example.core.designsystem.RequiredSectionLabel
import com.example.core.designsystem.SegmentedOption
import com.example.core.designsystem.SheetActionFooter
import com.example.core.designsystem.SymbolAwareText
import com.example.core.designsystem.WalletAvatarBadge
import com.example.core.designsystem.WindowWidthBucket
import com.example.core.designsystem.adaptiveFormMaxWidth
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.designsystem.resolveContactDisplayName
import com.example.core.designsystem.softDropShadow
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter

private val ExchangeAccentBlue = Color(0xFF0EA5E9)

/**
 * Full-screen adaptive form for logging wallet Receive (+), Send (-), Wallet-to-Wallet Transfer,
 * and offline Currency Exchange movements across any currencies with optional Bank/Digital
 * reference IDs and large-screen two-pane layout.
 */
@Composable
fun WalletTransferScreen(
    initialWalletId: Long?,
    initialMovementType: WalletMovementType,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WalletsViewModel = hiltViewModel()
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = uiState.preferences

    var movementType by remember { mutableStateOf(initialMovementType) }
    var selectedWalletId by remember { mutableStateOf(initialWalletId) }
    var destinationWalletId by remember { mutableStateOf<Long?>(null) }
    var selectedCurrencyIso by remember { mutableStateOf(prefs.primaryCurrencyIso) }
    var targetCurrencyIso by remember {
        val defaultSecondary = prefs.secondaryCurrencyIsos
            .firstOrNull { !it.equals(prefs.primaryCurrencyIso, ignoreCase = true) }
            ?: CurrencyCatalog.allCurrencies.firstOrNull {
                !it.iso.equals(prefs.primaryCurrencyIso, ignoreCase = true)
            }?.iso
            ?: "USD"
        mutableStateOf(defaultSecondary)
    }
    var amountText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("") }
    var targetAmountText by remember { mutableStateOf("") }
    var platformName by remember { mutableStateOf("") }
    var counterpartyName by remember { mutableStateOf("") }
    var transactionReferenceId by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(prefs.primaryCurrencyIso) {
        if (selectedCurrencyIso.isBlank() && prefs.primaryCurrencyIso.isNotBlank()) {
            selectedCurrencyIso = prefs.primaryCurrencyIso
        }
        if (targetCurrencyIso.isBlank() || targetCurrencyIso.equals(selectedCurrencyIso, ignoreCase = true)) {
            targetCurrencyIso = prefs.secondaryCurrencyIsos
                .firstOrNull { !it.equals(selectedCurrencyIso, ignoreCase = true) }
                ?: CurrencyCatalog.allCurrencies.firstOrNull {
                    !it.iso.equals(selectedCurrencyIso, ignoreCase = true)
                }?.iso
                ?: "EUR"
        }
    }

    LaunchedEffect(uiState.wallets) {
        if (selectedWalletId == null && uiState.wallets.isNotEmpty()) {
            val first = uiState.wallets.first()
            selectedWalletId = first.wallet.id
            if (platformName.isBlank()) {
                platformName = first.wallet.platformName
            }
        } else if (selectedWalletId != null && platformName.isBlank()) {
            uiState.walletsById[selectedWalletId]?.wallet?.platformName?.takeIf { it.isNotBlank() }?.let {
                platformName = it
            }
        }
    }

    val effectiveCurrency = selectedCurrencyIso.trim().uppercase()
        .ifBlank { prefs.primaryCurrencyIso.trim().uppercase() }
    val effectiveTargetCurrency = targetCurrencyIso.trim().uppercase()
        .ifBlank { if (effectiveCurrency == "USD") "EUR" else "USD" }

    val sourceWalletWithBalance = selectedWalletId?.let { uiState.walletsById[it] }
        ?: uiState.wallets.firstOrNull()
    val sourceWallet = sourceWalletWithBalance?.wallet
    val sourceRawBalance = sourceWalletWithBalance?.balanceE4For(effectiveCurrency) ?: 0L
    val sourceBalance = sourceRawBalance.coerceAtLeast(0L)

    val destinationCandidates = remember(uiState.wallets, sourceWallet) {
        if (sourceWallet == null) {
            emptyList()
        } else {
            uiState.wallets.filter { it.wallet.id != sourceWallet.id }
        }
    }
    val destWallet = destinationWalletId?.let { uiState.walletsById[it]?.wallet }

    LaunchedEffect(movementType, destinationCandidates) {
        when (movementType) {
            WalletMovementType.TRANSFER -> {
                if (destinationWalletId == null ||
                    destinationCandidates.none { it.wallet.id == destinationWalletId }
                ) {
                    destinationWalletId = destinationCandidates.firstOrNull()?.wallet?.id
                }
            }
            WalletMovementType.EXCHANGE -> {
                if (destinationWalletId != null &&
                    destinationCandidates.none { it.wallet.id == destinationWalletId }
                ) {
                    destinationWalletId = null
                }
            }
            else -> Unit
        }
    }

    LaunchedEffect(movementType) {
        // The converted amount only belongs to the exchange mode; never carry it into other modes.
        if (movementType != WalletMovementType.EXCHANGE) targetAmountText = ""
    }

    LaunchedEffect(movementType, sourceBalance, effectiveCurrency, prefs.decimalPlaces) {
        if (movementType != WalletMovementType.RECEIVE && amountText.isNotBlank()) {
            val currentVal = Money.parseOrZero(amountText)
            if (currentVal > sourceBalance) {
                val clamped = InputLimits.sanitizeClampedAmountInput(
                    rawInput = amountText,
                    decimalPlaces = prefs.decimalPlaces,
                    maxAmountE4 = sourceBalance
                )
                amountText = clamped
                val clampedNum = Money.parseOrZero(clamped)
                val rateNum = rateText.replace(",", "").toDoubleOrNull() ?: 0.0
                if (movementType == WalletMovementType.EXCHANGE) {
                    targetAmountText = if (clampedNum > 0L && rateNum > 0.0) {
                        LocaleNumberFormatter.formatRawEditableAmount(
                            Money.convert(clampedNum, rateNum) ?: 0L,
                            prefs.decimalPlaces
                        )
                    } else {
                        ""
                    }
                }
            }
        }
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WalletsUiEffect.TransferSaved -> onNavigateBack()
                WalletsUiEffect.ValidationRequired -> validationError = strings.validationRequiredError
                WalletsUiEffect.ValidationPositiveAmount -> validationError = strings.validationPositiveAmountError
                WalletsUiEffect.ValidationDifferentWallet -> validationError = strings.transferDifferentWalletError
                WalletsUiEffect.ValidationInsufficientBalance -> validationError = strings.insufficientWalletBalanceError
                WalletsUiEffect.ValidationSameCurrency -> validationError = strings.exchange.differentCurrenciesError
                WalletsUiEffect.ValidationPositiveExchangeRate -> validationError = strings.exchange.positiveExchangeRateError
                else -> Unit
            }
        }
    }

    BackHandler(onBack = onNavigateBack)

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            val resolvedName = resolveContactDisplayName(context, uri)
            if (!resolvedName.isNullOrBlank()) {
                counterpartyName = resolvedName.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                validationError = null
            } else {
                validationError = strings.contactPickUnavailable
            }
        }
    }

    val accentColor = when (movementType) {
        WalletMovementType.RECEIVE -> neuColors.emerald
        WalletMovementType.SEND -> neuColors.coral
        WalletMovementType.TRANSFER -> neuColors.slateAccent
        WalletMovementType.EXCHANGE -> ExchangeAccentBlue
    }
    val screenTitle = when (movementType) {
        WalletMovementType.RECEIVE -> strings.receiveMoney
        WalletMovementType.SEND -> strings.sendMoney
        WalletMovementType.TRANSFER -> strings.transferMoney
        WalletMovementType.EXCHANGE -> strings.exchange.exchangeCurrencyTitle
    }
    val movementIcon = when (movementType) {
        WalletMovementType.RECEIVE -> Icons.Rounded.ArrowDownward
        WalletMovementType.SEND -> Icons.Rounded.ArrowUpward
        WalletMovementType.TRANSFER -> Icons.Rounded.SwapHoriz
        WalletMovementType.EXCHANGE -> Icons.Rounded.CurrencyExchange
    }
    val isOutgoing = movementType != WalletMovementType.RECEIVE
    val isOutgoingBlocked = isOutgoing && sourceBalance <= 0L
    val showTransactionId = (sourceWallet != null && sourceWallet.walletType != WalletType.CASH) ||
        ((movementType == WalletMovementType.TRANSFER || movementType == WalletMovementType.EXCHANGE) &&
            destWallet != null &&
            destWallet.walletType != WalletType.CASH)

    val parsedAmountE4 = Money.parseOrZero(amountText)
    val parsedRate = rateText.replace(",", "").toDoubleOrNull() ?: 0.0
    val parsedTargetAmountE4 = Money.parseOrZero(targetAmountText)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(neuColors.background)
            .clearFocusOnTapOutside()
    ) {
        FormScreenTopAppBar(
            title = screenTitle,
            icon = movementIcon,
            accentColor = accentColor,
            onBack = onNavigateBack
        )

        AdaptiveFormBody(
            widthBucket = widthBucket,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            topHeader = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RequiredFieldsLegend()
                    val modeOptions = listOf(
                        SegmentedOption(WalletMovementType.RECEIVE, strings.receiveMoney, neuColors.emerald, "transfer_mode_receive"),
                        SegmentedOption(WalletMovementType.SEND, strings.sendMoney, neuColors.coral, "transfer_mode_send"),
                        SegmentedOption(WalletMovementType.TRANSFER, strings.transferMoney, neuColors.slateAccent, "transfer_mode_transfer"),
                        SegmentedOption(WalletMovementType.EXCHANGE, strings.exchange.exchangeMoney, ExchangeAccentBlue, "transfer_mode_exchange")
                    )
                    if (widthBucket == WindowWidthBucket.COMPACT) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CompactSegmentedBar(
                                options = modeOptions.take(2),
                                selected = movementType,
                                onSelect = {
                                    movementType = it
                                    validationError = null
                                }
                            )
                            CompactSegmentedBar(
                                options = modeOptions.drop(2),
                                selected = movementType,
                                onSelect = {
                                    movementType = it
                                    validationError = null
                                }
                            )
                        }
                    } else {
                        CompactSegmentedBar(
                            options = modeOptions,
                            selected = movementType,
                            onSelect = {
                                movementType = it
                                validationError = null
                            }
                        )
                    }
                }
            },
            leftPane = {
                if (sourceWallet != null) {
                    NeumorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        surfaceColor = neuColors.surfaceRecessed,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.currentBalanceLabel} (${sourceWallet.name})",
                                style = MaterialTheme.typography.labelLarge,
                                color = neuColors.textSecondary
                            )
                            SymbolAwareText(
                                text = LocaleNumberFormatter.formatCurrency(
                                    amountE4 = sourceRawBalance,
                                    currencyIso = effectiveCurrency,
                                    preferences = prefs
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isOutgoingBlocked) neuColors.coral else accentColor
                            )
                        }
                    }
                }

                NeumorphicAmountWithCurrencyRow(
                    amountText = amountText,
                    onAmountChange = { updated ->
                        amountText = updated
                        val newAmt = Money.parseOrZero(updated)
                        val currentRate = rateText.replace(",", "").toDoubleOrNull() ?: 0.0
                        if (movementType == WalletMovementType.EXCHANGE && currentRate > 0.0) {
                            targetAmountText = if (newAmt > 0L) {
                                LocaleNumberFormatter.formatRawEditableAmount(
                                    Money.convert(newAmt, currentRate) ?: 0L,
                                    prefs.decimalPlaces
                                )
                            } else {
                                ""
                            }
                        }
                        validationError = null
                    },
                    amountLabel = if (movementType == WalletMovementType.EXCHANGE) {
                        strings.exchange.fromAmountLabel
                    } else {
                        strings.amountLabel
                    },
                    currencyIso = effectiveCurrency,
                    onCurrencySelected = { iso ->
                        selectedCurrencyIso = iso
                        validationError = null
                    },
                    preferences = prefs,
                    accentColor = accentColor,
                    required = true,
                    maxAmountE4 = if (isOutgoing) sourceBalance else null,
                    amountEnabled = !isOutgoingBlocked && sourceWallet != null,
                    amountHelperText = if (isOutgoing) {
                        "${strings.maxAllowedLabel}: ${
                            LocaleNumberFormatter.formatCurrency(
                                amountE4 = sourceBalance,
                                currencyIso = effectiveCurrency,
                                preferences = prefs
                            )
                        }"
                    } else {
                        null
                    },
                    amountTestTag = "transfer_amount_input",
                    currencyTestTag = "transfer_currency_dropdown"
                )

                if (movementType == WalletMovementType.EXCHANGE) {
                    NeumorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        surfaceColor = neuColors.surfaceRecessed,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeumorphicIconButton(
                                icon = Icons.Rounded.SwapVert,
                                contentDescription = strings.exchange.swapCurrenciesDesc,
                                tint = accentColor,
                                size = 48.dp,
                                onClick = {
                                    val prevFrom = selectedCurrencyIso
                                    val prevTo = targetCurrencyIso
                                    selectedCurrencyIso = prevTo
                                    targetCurrencyIso = prevFrom
                                    val currentRate = rateText.replace(",", "").toDoubleOrNull() ?: 0.0
                                    if (currentRate > 0.0) {
                                        val invertedRate = 1.0 / currentRate
                                        rateText = LocaleNumberFormatter.formatExchangeRateEditable(invertedRate)
                                        val curAmt = Money.parseOrZero(amountText)
                                        if (curAmt > 0L) {
                                            targetAmountText = LocaleNumberFormatter.formatRawEditableAmount(
                                                Money.convert(curAmt, invertedRate) ?: 0L,
                                                prefs.decimalPlaces
                                            )
                                        }
                                    }
                                    validationError = null
                                },
                                testTag = "exchange_swap_currencies_button"
                            )

                            val rateVisual = remember(prefs.digitStyle) {
                                AmountVisualTransformation(
                                    digitStyle = prefs.digitStyle,
                                    groupingEnabled = false
                                )
                            }
                            val rateKeyboard = remember {
                                KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            }
                            val ratePlaceholder = remember(prefs.digitStyle) {
                                LocaleNumberFormatter.applyDigitStyle("1.00", prefs.digitStyle)
                            }
                            NeumorphicInsetTextField(
                                value = rateText,
                                onValueChange = { raw ->
                                    val sanitizedRate = LocaleNumberFormatter.sanitizeExchangeRateInput(raw)
                                    rateText = sanitizedRate
                                    val newRate = sanitizedRate.toDoubleOrNull() ?: 0.0
                                    val curAmt = Money.parseOrZero(amountText)
                                    if (curAmt > 0L && newRate > 0.0) {
                                        targetAmountText = LocaleNumberFormatter.formatRawEditableAmount(
                                            Money.convert(curAmt, newRate) ?: 0L,
                                            prefs.decimalPlaces
                                        )
                                    }
                                    validationError = null
                                },
                                label = strings.exchange.exchangeRateLabel,
                                required = true,
                                showCounter = false,
                                placeholder = ratePlaceholder,
                                helperText = "${LocaleNumberFormatter.applyDigitStyle("1", prefs.digitStyle)} $effectiveCurrency = " +
                                    "${LocaleNumberFormatter.applyDigitStyle(rateText.ifBlank { "?" }, prefs.digitStyle)} " +
                                    effectiveTargetCurrency,
                                keyboardOptions = rateKeyboard,
                                imeAction = ImeAction.Next,
                                visualTransformation = rateVisual,
                                textDirection = TextDirection.Ltr,
                                modifier = Modifier.weight(1f),
                                testTag = "exchange_rate_input"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        NeumorphicAmountTextField(
                            value = targetAmountText,
                            onValueChange = { updatedTarget ->
                                targetAmountText = updatedTarget
                                val newTarget = Money.parseOrZero(updatedTarget)
                                val curAmt = Money.parseOrZero(amountText)
                                if (curAmt > 0L && newTarget > 0L) {
                                    rateText = LocaleNumberFormatter.formatExchangeRateEditable(
                                        Money.ratio(newTarget, curAmt)
                                    )
                                }
                                validationError = null
                            },
                            label = strings.exchange.toAmountLabel,
                            preferences = prefs,
                            required = true,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.weight(1f),
                            testTag = "exchange_target_amount_input"
                        )

                        NeumorphicCurrencyDropdownPill(
                            label = strings.exchange.toCurrencyLabel,
                            selectedCurrencyIso = effectiveTargetCurrency,
                            onCurrencySelected = { iso ->
                                targetCurrencyIso = iso
                                validationError = null
                            },
                            preferences = prefs,
                            accentColor = accentColor,
                            allowAllWorldCurrencies = true,
                            modifier = Modifier.widthIn(min = 136.dp, max = 186.dp),
                            testTag = "exchange_target_currency_dropdown"
                        )
                    }
                }

                if (isOutgoingBlocked && sourceWallet != null) {
                    Text(
                        text = strings.insufficientWalletBalanceError,
                        style = MaterialTheme.typography.bodySmall,
                        color = neuColors.coral
                    )
                }

                RequiredSectionLabel(
                    label = if (movementType == WalletMovementType.TRANSFER || movementType == WalletMovementType.EXCHANGE) {
                        strings.fromWalletLabel
                    } else {
                        strings.selectWalletLabel
                    },
                    required = true
                )

                if (uiState.wallets.isEmpty()) {
                    Text(
                        text = strings.noWalletsYetTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neuColors.coral
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.wallets.forEach { wb ->
                            val selected = sourceWallet?.id == wb.wallet.id
                            val formattedBal = LocaleNumberFormatter.formatCurrency(
                                amountE4 = wb.balanceE4For(effectiveCurrency),
                                currencyIso = effectiveCurrency,
                                preferences = prefs
                            )
                            NeumorphicCategoryPill(
                                label = "${wb.wallet.name} ($formattedBal)",
                                leadingContent = { WalletAvatarBadge(wb.wallet, size = 20.dp) },
                                selected = selected,
                                selectedColor = Color(wb.wallet.colorHex),
                                onClick = {
                                    selectedWalletId = wb.wallet.id
                                    if (wb.wallet.platformName.isNotBlank()) {
                                        platformName = wb.wallet.platformName
                                    }
                                    validationError = null
                                },
                                testTag = "transfer_source_wallet_${wb.wallet.id}"
                            )
                        }
                    }
                }

                if (movementType == WalletMovementType.TRANSFER) {
                    RequiredSectionLabel(label = strings.toWalletLabel, required = true)
                    if (destinationCandidates.isEmpty()) {
                        Text(
                            text = strings.needTwoWalletsSameCurrencyError,
                            style = MaterialTheme.typography.bodySmall,
                            color = neuColors.coral
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            destinationCandidates.forEach { wb ->
                                val selected = destinationWalletId == wb.wallet.id
                                val formattedDestBal = LocaleNumberFormatter.formatCurrency(
                                    amountE4 = wb.balanceE4For(effectiveCurrency),
                                    currencyIso = effectiveCurrency,
                                    preferences = prefs
                                )
                                NeumorphicCategoryPill(
                                    label = "${wb.wallet.name} ($formattedDestBal)",
                                    leadingContent = { WalletAvatarBadge(wb.wallet, size = 20.dp) },
                                    selected = selected,
                                    selectedColor = Color(wb.wallet.colorHex),
                                    onClick = {
                                        destinationWalletId = wb.wallet.id
                                        validationError = null
                                    },
                                    testTag = "transfer_dest_wallet_${wb.wallet.id}"
                                )
                            }
                        }
                    }
                }
            },
            rightPane = {
                if (movementType == WalletMovementType.EXCHANGE) {
                    NeumorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        surfaceColor = neuColors.surfaceElevated,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.exchange.exchangeSummaryLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accentColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SymbolAwareText(
                                    text = LocaleNumberFormatter.formatCurrency(
                                        amountE4 = -parsedAmountE4,
                                        currencyIso = effectiveCurrency,
                                        preferences = prefs,
                                        showSign = parsedAmountE4 > 0L
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = neuColors.coral
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                SymbolAwareText(
                                    text = LocaleNumberFormatter.formatCurrency(
                                        amountE4 = parsedTargetAmountE4,
                                        currencyIso = effectiveTargetCurrency,
                                        preferences = prefs,
                                        showSign = parsedTargetAmountE4 > 0L
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = neuColors.emerald
                                )
                            }
                            if (parsedRate > 0.0) {
                                SymbolAwareText(
                                    text = "${LocaleNumberFormatter.applyDigitStyle("1", prefs.digitStyle)} $effectiveCurrency = " +
                                        "${LocaleNumberFormatter.applyDigitStyle(LocaleNumberFormatter.formatExchangeRateEditable(parsedRate), prefs.digitStyle)} " +
                                        effectiveTargetCurrency,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neuColors.textSecondary
                                )
                            }
                        }
                    }

                    if (destinationCandidates.isNotEmpty() && sourceWallet != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            RequiredSectionLabel(
                                label = strings.exchange.destinationWalletOptionalLabel,
                                required = false
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NeumorphicCategoryPill(
                                    label = "${strings.exchange.sameWalletLabel} (${sourceWallet.name})",
                                    leadingContent = { WalletAvatarBadge(sourceWallet, size = 20.dp) },
                                    selected = destinationWalletId == null || destinationWalletId == sourceWallet.id,
                                    selectedColor = accentColor,
                                    onClick = {
                                        destinationWalletId = null
                                        validationError = null
                                    },
                                    testTag = "exchange_dest_same_wallet"
                                )
                                destinationCandidates.forEach { wb ->
                                    val selected = destinationWalletId == wb.wallet.id
                                    val formattedDestBal = LocaleNumberFormatter.formatCurrency(
                                        amountE4 = wb.balanceE4For(effectiveTargetCurrency),
                                        currencyIso = effectiveTargetCurrency,
                                        preferences = prefs
                                    )
                                    NeumorphicCategoryPill(
                                        label = "${wb.wallet.name} ($formattedDestBal)",
                                        leadingContent = { WalletAvatarBadge(wb.wallet, size = 20.dp) },
                                        selected = selected,
                                        selectedColor = Color(wb.wallet.colorHex),
                                        onClick = {
                                            destinationWalletId = wb.wallet.id
                                            validationError = null
                                        },
                                        testTag = "exchange_dest_wallet_${wb.wallet.id}"
                                    )
                                }
                            }
                        }
                    }
                }

                if (movementType != WalletMovementType.TRANSFER && movementType != WalletMovementType.EXCHANGE) {
                    val counterpartyLabel = if (movementType == WalletMovementType.RECEIVE) {
                        strings.senderLabel
                    } else {
                        strings.recipientLabel
                    }
                    NeumorphicInsetTextField(
                        value = counterpartyName,
                        onValueChange = {
                            counterpartyName = it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                            validationError = null
                        },
                        label = counterpartyLabel,
                        placeholder = counterpartyLabel,
                        maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                        trailingContent = {
                            IconButton(
                                onClick = { contactPickerLauncher.launch(null) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("transfer_pick_contact_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Contacts,
                                    contentDescription = strings.pickFromContacts,
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        imeAction = ImeAction.Next,
                        testTag = "transfer_counterparty_input"
                    )
                }

                NeumorphicInsetTextField(
                    value = platformName,
                    onValueChange = {
                        platformName = it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                        validationError = null
                    },
                    label = strings.platformOrChannelLabel,
                    placeholder = if (movementType == WalletMovementType.EXCHANGE) {
                        strings.exchange.exchangePlatformHint
                    } else {
                        strings.walletPlatformHint
                    },
                    maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                    imeAction = ImeAction.Next,
                    testTag = "transfer_platform_input"
                )

                NeumorphicInsetTextField(
                    value = notes,
                    onValueChange = { notes = it.take(InputLimits.MAX_NOTES_LENGTH) },
                    label = strings.notesLabel,
                    placeholder = strings.notesLabel,
                    maxLength = InputLimits.MAX_NOTES_LENGTH,
                    singleLine = false,
                    imeAction = ImeAction.Next,
                    testTag = "transfer_notes_input"
                )

                if (uiState.userPlatformSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.userPlatformSuggestions.forEach { userPlatform ->
                            NeumorphicCategoryPill(
                                label = userPlatform,
                                selected = platformName.equals(userPlatform, ignoreCase = true),
                                selectedColor = accentColor,
                                onClick = {
                                    platformName = userPlatform
                                    validationError = null
                                }
                            )
                        }
                    }
                }

                if (showTransactionId) {
                    NeumorphicInsetTextField(
                        value = transactionReferenceId,
                        onValueChange = {
                            transactionReferenceId = it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                        },
                        label = strings.transactionIdLabel,
                        placeholder = strings.transactionIdLabel,
                        maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                        imeAction = ImeAction.Done,
                        testTag = "transfer_transaction_id_input"
                    )
                }

                DateSelectorRow(
                    label = strings.dateLabel,
                    dateEpochMillis = dateMillis,
                    preferences = prefs,
                    accentColor = accentColor,
                    onDateSelected = { dateMillis = it }
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        )

        Surface(
            color = neuColors.background,
            modifier = Modifier
                .fillMaxWidth()
                .softDropShadow(
                    cornerRadius = 0.dp,
                    offset = 4.dp,
                    blurRadius = 10.dp,
                    surfaceColor = neuColors.background
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                SheetActionFooter(
                    errorMessage = validationError,
                    accentColor = accentColor,
                    onCancel = onNavigateBack,
                    saveTestTag = "save_transfer_button",
                    modifier = Modifier.widthIn(max = adaptiveFormMaxWidth(widthBucket)),
                    onSave = {
                        val amountE4 = Money.parseOrZero(amountText)
                        val rate = rateText.replace(",", "").toDoubleOrNull() ?: 0.0
                        val targetAmountE4 = Money.parseOrZero(targetAmountText)
                        val targetWallet = sourceWallet
                        when {
                            targetWallet == null -> validationError = strings.validationRequiredError
                            amountE4 <= 0L -> validationError = strings.validationPositiveAmountError
                            movementType == WalletMovementType.TRANSFER &&
                                (destinationWalletId == null || destinationWalletId == targetWallet.id) -> {
                                validationError = strings.transferDifferentWalletError
                            }
                            movementType == WalletMovementType.EXCHANGE &&
                                effectiveCurrency.equals(effectiveTargetCurrency, ignoreCase = true) -> {
                                validationError = strings.exchange.differentCurrenciesError
                            }
                            movementType == WalletMovementType.EXCHANGE &&
                                (rate <= 0.0 || targetAmountE4 <= 0L) -> {
                                validationError = strings.exchange.positiveExchangeRateError
                            }
                            movementType != WalletMovementType.RECEIVE && amountE4 > sourceBalance -> {
                                validationError = strings.insufficientWalletBalanceError
                            }
                            movementType == WalletMovementType.SEND &&
                                platformName.isBlank() &&
                                counterpartyName.isBlank() -> {
                                validationError = strings.validationRequiredError
                            }
                            else -> {
                                viewModel.onEvent(
                                    WalletsUiEvent.SaveTransfer(
                                        walletId = targetWallet.id,
                                        destinationWalletId = when (movementType) {
                                            WalletMovementType.TRANSFER -> destinationWalletId
                                            WalletMovementType.EXCHANGE -> destinationWalletId?.takeIf {
                                                it != targetWallet.id
                                            }
                                            else -> null
                                        },
                                        movementType = movementType,
                                        amountE4 = amountE4,
                                        currencyIso = effectiveCurrency,
                                        targetCurrencyIso = if (movementType == WalletMovementType.EXCHANGE) {
                                            effectiveTargetCurrency
                                        } else {
                                            ""
                                        },
                                        targetAmountE4 = if (movementType == WalletMovementType.EXCHANGE) {
                                            targetAmountE4
                                        } else {
                                            0L
                                        },
                                        exchangeRate = if (movementType == WalletMovementType.EXCHANGE) {
                                            rate
                                        } else {
                                            0.0
                                        },
                                        platformName = platformName,
                                        counterpartyName = if (movementType == WalletMovementType.EXCHANGE) {
                                            ""
                                        } else {
                                            counterpartyName
                                        },
                                        transactionReferenceId = if (showTransactionId) transactionReferenceId else "",
                                        dateEpochMillis = dateMillis,
                                        notes = notes
                                    )
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}
