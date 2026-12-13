package com.example.feature.debts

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Contacts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.entity.AppLanguage
import com.example.core.data.local.entity.DebtType
import com.example.core.designsystem.AdaptiveFormBody
import com.example.core.designsystem.CompactSegmentedBar
import com.example.core.designsystem.DateSelectorRow
import com.example.core.designsystem.FormScreenTopAppBar
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicAmountWithCurrencyRow
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicCategoryPill
import com.example.core.designsystem.NeumorphicInsetTextField
import com.example.core.designsystem.RequiredFieldsLegend
import com.example.core.designsystem.SegmentedOption
import com.example.core.designsystem.SheetActionFooter
import com.example.core.designsystem.SymbolAwareText
import com.example.core.designsystem.adaptiveFormMaxWidth
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.designsystem.resolveContactDisplayName
import com.example.core.designsystem.softDropShadow
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter

private const val DAY_IN_MILLIS_FORM = 86_400_000L

/**
 * Full-screen adaptive Add/Edit Debt or Loan destination featuring a system Contacts picker (zero
 * manifest permissions via [ActivityResultContracts.PickContact]), quick recent counterparty pills,
 * configured currency selector, interactive Date & Time picker, Notes directly below Counterparty,
 * and responsive two-pane tablet layout.
 */
@Composable
fun AddEditDebtScreen(
    debtId: Long?,
    initialType: DebtType,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DebtsViewModel = hiltViewModel()
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = uiState.preferences

    val existingDebt = debtId?.let { uiState.debtsById[it]?.debt }
    var initialized by remember(debtId) { mutableStateOf(debtId == null) }

    val nowMillis = remember { System.currentTimeMillis() }
    var counterparty by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(initialType) }
    var principalText by remember { mutableStateOf("") }
    var currencyIso by remember { mutableStateOf(prefs.primaryCurrencyIso) }
    var dueDateMillis by remember { mutableLongStateOf(nowMillis + 30L * DAY_IN_MILLIS_FORM) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existingDebt) {
        if (!initialized && existingDebt != null) {
            counterparty = existingDebt.counterpartyName
            type = existingDebt.type
            principalText = LocaleNumberFormatter.formatRawEditableAmount(
                existingDebt.principalAmountE4,
                prefs.decimalPlaces
            )
            currencyIso = existingDebt.currencyIso
            dueDateMillis = existingDebt.dueDateEpochMillis
            notes = existingDebt.notes
            initialized = true
        }
    }

    LaunchedEffect(prefs.primaryCurrencyIso) {
        if (debtId == null && currencyIso.isBlank() && prefs.primaryCurrencyIso.isNotBlank()) {
            currencyIso = prefs.primaryCurrencyIso
        }
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.effects.collect { effect ->
            when (effect) {
                DebtsUiEffect.DebtSaved -> onNavigateBack()
                DebtsUiEffect.ValidationRequired -> {
                    validationError = strings.validationRequiredError
                }
                DebtsUiEffect.ValidationPositiveAmount -> {
                    validationError = strings.validationPositiveAmountError
                }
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
                counterparty = resolvedName.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                validationError = null
            } else {
                validationError = strings.contactPickUnavailable
            }
        }
    }

    val screenAccent = if (type == DebtType.DEBT_OWED) neuColors.coral else neuColors.emerald
    val duePresets = remember(nowMillis, prefs.language, prefs.digitStyle) {
        listOf(7, 30, 90, 180).map { days ->
            val localizedDays = LocaleNumberFormatter.applyDigitStyle(
                days.toString(),
                prefs.language,
                prefs.digitStyle
            )
            val label = if (prefs.language == AppLanguage.ARABIC) {
                "+$localizedDays يوم"
            } else {
                "+${localizedDays}d"
            }
            label to (nowMillis + days * DAY_IN_MILLIS_FORM)
        }
    }
    val effectiveCurrency = currencyIso.ifBlank { prefs.primaryCurrencyIso }
    val parsedPrincipalE4 = Money.parseOrZero(principalText)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(neuColors.background)
            .clearFocusOnTapOutside()
    ) {
        FormScreenTopAppBar(
            title = if (debtId == null) strings.addDebtOrLoan else strings.editDebtOrLoan,
            icon = Icons.Rounded.AccountBalanceWallet,
            accentColor = screenAccent,
            onBack = onNavigateBack,
            backTestTag = "debt_back_button"
        )

        AdaptiveFormBody(
            widthBucket = widthBucket,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            topHeader = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RequiredFieldsLegend()
                    CompactSegmentedBar(
                        options = listOf(
                            SegmentedOption(DebtType.DEBT_OWED, strings.debtsOwedTab, neuColors.coral),
                            SegmentedOption(DebtType.LOAN_RECEIVABLE, strings.loansReceivableTab, neuColors.emerald)
                        ),
                        selected = type,
                        onSelect = { type = it }
                    )
                }
            },
            leftPane = {
                NeumorphicAmountWithCurrencyRow(
                    amountText = principalText,
                    onAmountChange = {
                        principalText = it
                        validationError = null
                    },
                    amountLabel = strings.principalLabel,
                    required = true,
                    currencyIso = effectiveCurrency,
                    onCurrencySelected = { currencyIso = it },
                    preferences = prefs,
                    accentColor = screenAccent,
                    amountTestTag = "debt_principal_input",
                    currencyTestTag = "debt_currency_selector"
                )

                NeumorphicInsetTextField(
                    value = counterparty,
                    onValueChange = {
                        counterparty = it
                        validationError = null
                    },
                    label = strings.counterpartyLabel,
                    required = true,
                    maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                    placeholder = strings.counterpartyLabel,
                    trailingContent = {
                        IconButton(
                            onClick = { contactPickerLauncher.launch(null) },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("pick_contact_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contacts,
                                contentDescription = strings.pickFromContacts,
                                tint = screenAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    imeAction = ImeAction.Next,
                    testTag = "debt_counterparty_input"
                )

                if (uiState.recentCounterparties.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.recentCounterparties.forEach { person ->
                            NeumorphicCategoryPill(
                                label = person,
                                selected = counterparty.trim().equals(person, ignoreCase = true),
                                selectedColor = screenAccent,
                                onClick = {
                                    counterparty = person
                                    validationError = null
                                }
                            )
                        }
                    }
                }

                NeumorphicInsetTextField(
                    value = notes,
                    onValueChange = { notes = it.take(InputLimits.MAX_NOTES_LENGTH) },
                    label = strings.notesLabel,
                    maxLength = InputLimits.MAX_NOTES_LENGTH,
                    placeholder = strings.notesLabel,
                    singleLine = false,
                    imeAction = ImeAction.Done,
                    testTag = "debt_notes_input"
                )
            },
            rightPane = {
                DateSelectorRow(
                    label = strings.dueDatePickerLabel,
                    dateEpochMillis = dueDateMillis,
                    preferences = prefs,
                    accentColor = screenAccent,
                    onDateSelected = { dueDateMillis = it },
                    quickPresets = duePresets
                )

                NeumorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    surfaceColor = neuColors.surfaceElevated,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (type == DebtType.DEBT_OWED) {
                                strings.debtsOwedTab
                            } else {
                                strings.loansReceivableTab
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = screenAccent
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = counterparty.trim().ifBlank { strings.counterpartyLabel },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = neuColors.textPrimary
                            )
                            SymbolAwareText(
                                text = LocaleNumberFormatter.formatCurrency(
                                    amountE4 = parsedPrincipalE4,
                                    currencyIso = effectiveCurrency,
                                    preferences = prefs
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = screenAccent
                            )
                        }
                        Text(
                            text = "${strings.dueDateLabel}: ${
                                LocaleNumberFormatter.formatDateTime(
                                    dueDateMillis,
                                    prefs.language,
                                    prefs.digitStyle
                                )
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = neuColors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        )

        Surface(
            color = neuColors.background,
            modifier = Modifier
                .fillMaxWidth()
                .softDropShadow(cornerRadius = 0.dp, offset = (-3).dp, blurRadius = 8.dp, surfaceColor = neuColors.background)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                SheetActionFooter(
                    errorMessage = validationError,
                    accentColor = screenAccent,
                    onCancel = onNavigateBack,
                    saveTestTag = "save_debt_button",
                    modifier = Modifier.widthIn(max = adaptiveFormMaxWidth(widthBucket)),
                    onSave = {
                        val principalE4 = Money.parseOrZero(principalText)
                        val targetCurrency = currencyIso.ifBlank { prefs.primaryCurrencyIso }
                        when {
                            counterparty.isBlank() -> validationError = strings.validationRequiredError
                            principalE4 <= 0L -> validationError = strings.validationPositiveAmountError
                            else -> {
                                viewModel.onEvent(
                                    DebtsUiEvent.SaveDebt(
                                        id = debtId ?: 0L,
                                        counterpartyName = counterparty,
                                        type = type,
                                        principalAmountE4 = principalE4,
                                        currencyIso = targetCurrency,
                                        dueDateEpochMillis = dueDateMillis,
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
