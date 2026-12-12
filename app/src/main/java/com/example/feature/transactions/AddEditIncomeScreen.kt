package com.example.feature.transactions

import com.example.core.money.Money
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.entity.IncomeFrequency
import com.example.core.data.local.entity.WalletType
import com.example.core.designsystem.AdaptiveFormBody
import com.example.core.designsystem.CategoryIconRegistry
import com.example.core.designsystem.CompactSegmentedBar
import com.example.core.designsystem.DateSelectorRow
import com.example.core.designsystem.FormScreenTopAppBar
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicAmountWithCurrencyRow
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicCategoryPill
import com.example.core.designsystem.NeumorphicInsetTextField
import com.example.core.designsystem.NeumorphicReliefButton
import com.example.core.designsystem.NeumorphicTitleWithWalletRow
import com.example.core.designsystem.RequiredFieldsLegend
import com.example.core.designsystem.SegmentedOption
import com.example.core.designsystem.SheetActionFooter
import com.example.core.designsystem.adaptiveFormMaxWidth
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.designsystem.softDropShadow
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter

/**
 * Full-screen adaptive destination for adding or editing an Income transaction.
 * Places the compact Wallet selector beside the Title field, Notes directly below Title + Wallet,
 * and adapts into a spacious two-pane layout on wide/tablet screens.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditIncomeScreen(
    incomeId: Long?,
    onNavigateBack: () -> Unit,
    onCreateWallet: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TransactionsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current
    val prefs = uiState.preferences
    val nowMillis = remember { System.currentTimeMillis() }

    val existingIncome = incomeId?.let { uiState.incomesById[it] }
    var initialized by remember(incomeId) { mutableStateOf(incomeId == null) }

    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var currencyIso by remember { mutableStateOf(prefs.primaryCurrencyIso) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedSubcategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedWalletId by remember { mutableStateOf<Long?>(null) }
    var sourceName by remember { mutableStateOf("") }
    var transactionReferenceId by remember { mutableStateOf("") }
    var isRecurring by remember { mutableStateOf(false) }
    var frequency by remember { mutableStateOf(IncomeFrequency.MONTHLY) }
    var dateEpochMillis by remember { mutableLongStateOf(nowMillis) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existingIncome) {
        if (!initialized && existingIncome != null) {
            title = existingIncome.title
            amountText = LocaleNumberFormatter.formatRawEditableAmount(
                existingIncome.amountE4,
                prefs.decimalPlaces
            )
            currencyIso = existingIncome.currencyIso
            selectedCategoryId = existingIncome.categoryId
            selectedSubcategoryId = existingIncome.subcategoryId
            selectedWalletId = existingIncome.walletId
            sourceName = existingIncome.sourceName
            transactionReferenceId = existingIncome.transactionReferenceId
            isRecurring = existingIncome.isRecurring
            frequency = existingIncome.frequency.takeIf { it != IncomeFrequency.ONE_TIME }
                ?: IncomeFrequency.MONTHLY
            dateEpochMillis = existingIncome.dateEpochMillis
            notes = existingIncome.notes
            initialized = true
        }
    }

    LaunchedEffect(prefs.primaryCurrencyIso) {
        if (incomeId == null && currencyIso.isBlank() && prefs.primaryCurrencyIso.isNotBlank()) {
            currencyIso = prefs.primaryCurrencyIso
        }
    }

    LaunchedEffect(uiState.incomeCategories) {
        if (incomeId == null && selectedCategoryId == null && uiState.incomeCategories.isNotEmpty()) {
            selectedCategoryId = uiState.incomeCategories.first().id
        }
    }

    LaunchedEffect(uiState.walletsWithBalances) {
        if (uiState.walletsWithBalances.isNotEmpty() &&
            (selectedWalletId == null || uiState.walletsWithBalances.none { it.wallet.id == selectedWalletId })
        ) {
            selectedWalletId = uiState.walletsWithBalances.first().wallet.id
        } else if (uiState.walletsWithBalances.isEmpty()) {
            selectedWalletId = null
        }
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TransactionsUiEffect.IncomeSaved -> onNavigateBack()
                TransactionsUiEffect.ValidationRequired -> {
                    validationError = strings.validationRequiredError
                }
                TransactionsUiEffect.ValidationPositiveAmount -> {
                    validationError = strings.validationPositiveAmountError
                }
                else -> Unit
            }
        }
    }

    BackHandler(onBack = onNavigateBack)

    val effectiveIncomeCurrency = currencyIso.ifBlank { prefs.primaryCurrencyIso }.trim().uppercase()
    val allIncomeWallets = uiState.walletsWithBalances
    val selectedIncomeWallet = selectedWalletId?.let { id ->
        allIncomeWallets.firstOrNull { it.wallet.id == id }
    }
    val availableSubcategories = remember(selectedCategoryId, uiState.subcategoriesByCategoryId) {
        selectedCategoryId?.let { uiState.subcategoriesByCategoryId[it] }.orEmpty()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(neuColors.background)
            .clearFocusOnTapOutside()
    ) {
        FormScreenTopAppBar(
            title = if (incomeId != null) strings.editIncome else strings.addIncome,
            icon = Icons.Rounded.ArrowDownward,
            accentColor = neuColors.emerald,
            onBack = onNavigateBack,
            backTestTag = "income_back_button"
        )

        AdaptiveFormBody(
            widthBucket = widthBucket,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            topHeader = { RequiredFieldsLegend() },
            leftPane = {
                NeumorphicAmountWithCurrencyRow(
                    amountText = amountText,
                    onAmountChange = {
                        amountText = it
                        validationError = null
                    },
                    amountLabel = strings.amountLabel,
                    currencyIso = effectiveIncomeCurrency,
                    onCurrencySelected = { currencyIso = it },
                    preferences = prefs,
                    required = true,
                    accentColor = neuColors.emerald,
                    amountTestTag = "income_amount_input",
                    currencyTestTag = "income_currency_selector"
                )

                NeumorphicTitleWithWalletRow(
                    title = title,
                    onTitleChange = {
                        title = it
                        validationError = null
                    },
                    wallets = allIncomeWallets,
                    selectedWalletId = selectedWalletId,
                    onWalletSelected = {
                        selectedWalletId = it
                        validationError = null
                    },
                    onCreateWallet = onCreateWallet,
                    currencyIso = effectiveIncomeCurrency,
                    preferences = prefs,
                    accentColor = neuColors.emerald,
                    titleTestTag = "income_title_input",
                    walletTestTag = "income_wallet_selector",
                    createWalletTestTag = "income_create_wallet_button"
                )

                if (allIncomeWallets.isEmpty()) {
                    NeumorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        surfaceColor = neuColors.coralContainer.copy(alpha = 0.45f),
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.createWalletFirstHint,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = neuColors.coral
                            )
                            NeumorphicReliefButton(
                                text = strings.addWallet,
                                icon = Icons.Rounded.Add,
                                accentColor = neuColors.slateAccentContainer,
                                contentColor = neuColors.slateAccent,
                                onClick = onCreateWallet,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "income_create_wallet_banner_button"
                            )
                        }
                    }
                }

                NeumorphicInsetTextField(
                    value = notes,
                    onValueChange = { notes = it.take(InputLimits.MAX_NOTES_LENGTH) },
                    label = strings.notesLabel,
                    placeholder = strings.notesLabel,
                    maxLength = InputLimits.MAX_NOTES_LENGTH,
                    imeAction = ImeAction.Next,
                    singleLine = false,
                    testTag = "income_notes_input"
                )

                DateSelectorRow(
                    label = strings.dateLabel,
                    dateEpochMillis = dateEpochMillis,
                    preferences = prefs,
                    accentColor = neuColors.emerald,
                    onDateSelected = { dateEpochMillis = it },
                    quickPresets = listOf(
                        strings.todayLabel to nowMillis,
                        strings.yesterdayLabel to (nowMillis - 86_400_000L)
                    )
                )
            },
            rightPane = {
                if (uiState.incomeCategories.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.categoryLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = neuColors.textSecondary
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.incomeCategories.forEach { category ->
                                val catColor = Color(category.colorHex)
                                val isSelected = selectedCategoryId == category.id
                                NeumorphicCategoryPill(
                                    label = category.localizedName(prefs.language),
                                    icon = CategoryIconRegistry.resolveIcon(category.iconKey),
                                    selected = isSelected,
                                    selectedColor = catColor,
                                    onClick = {
                                        if (selectedCategoryId != category.id) {
                                            selectedCategoryId = category.id
                                            selectedSubcategoryId = null
                                        }
                                    },
                                    testTag = "income_category_pill_${category.id}"
                                )
                            }
                        }
                    }
                }

                if (availableSubcategories.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.optionalSubcategoryLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = neuColors.textSecondary
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableSubcategories.forEach { sub ->
                                val isSelected = selectedSubcategoryId == sub.id
                                NeumorphicCategoryPill(
                                    label = sub.localizedName(prefs.language),
                                    selected = isSelected,
                                    selectedColor = neuColors.emerald,
                                    onClick = {
                                        selectedSubcategoryId = if (isSelected) null else sub.id
                                    },
                                    testTag = "income_subcategory_pill_${sub.id}"
                                )
                            }
                        }
                    }
                }

                NeumorphicInsetTextField(
                    value = sourceName,
                    onValueChange = {
                        sourceName = it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                        validationError = null
                    },
                    label = strings.sourceLabel,
                    placeholder = strings.sourceLabel,
                    maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                    imeAction = ImeAction.Next,
                    testTag = "income_source_input"
                )

                if (uiState.customSources.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.customSources.forEach { src ->
                            NeumorphicCategoryPill(
                                label = src,
                                selected = sourceName == src,
                                selectedColor = neuColors.emerald,
                                onClick = {
                                    sourceName = src
                                    validationError = null
                                }
                            )
                        }
                    }
                }

                if (selectedIncomeWallet != null && selectedIncomeWallet.wallet.walletType != WalletType.CASH) {
                    NeumorphicInsetTextField(
                        value = transactionReferenceId,
                        onValueChange = {
                            transactionReferenceId = it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                        },
                        label = strings.transactionIdLabel,
                        placeholder = strings.transactionIdLabel,
                        maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                        imeAction = ImeAction.Done,
                        testTag = "income_transaction_id_input"
                    )
                }

                NeumorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    surfaceColor = neuColors.surfaceRecessed,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EventRepeat,
                                    contentDescription = null,
                                    tint = if (isRecurring) neuColors.emerald else neuColors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.recurringToggleLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = neuColors.textPrimary
                                )
                            }
                            Switch(
                                checked = isRecurring,
                                onCheckedChange = { isRecurring = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = neuColors.emerald),
                                modifier = Modifier.testTag("income_recurring_switch")
                            )
                        }

                        AnimatedVisibility(visible = isRecurring) {
                            CompactSegmentedBar(
                                options = listOf(
                                    IncomeFrequency.WEEKLY,
                                    IncomeFrequency.MONTHLY,
                                    IncomeFrequency.YEARLY
                                ).map { freq ->
                                    SegmentedOption(
                                        value = freq,
                                        label = strings.frequencyLabel(freq, prefs.language),
                                        activeColor = neuColors.emerald
                                    )
                                },
                                selected = frequency,
                                onSelect = { frequency = it }
                            )
                        }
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
                    accentColor = neuColors.emerald,
                    onCancel = onNavigateBack,
                    saveTestTag = "save_income_button",
                    modifier = Modifier.widthIn(max = adaptiveFormMaxWidth(widthBucket)),
                    onSave = {
                        val amountE4 = Money.parseOrZero(amountText)
                        val targetCurrency = currencyIso.ifBlank { prefs.primaryCurrencyIso }
                        when {
                            allIncomeWallets.isEmpty() -> {
                                validationError = strings.createWalletFirstHint
                            }
                            selectedWalletId == null -> {
                                validationError = strings.validationRequiredError
                            }
                            title.isBlank() -> {
                                validationError = strings.validationRequiredError
                            }
                            amountE4 <= 0L -> {
                                validationError = strings.validationPositiveAmountError
                            }
                            else -> {
                                viewModel.onEvent(
                                    TransactionsUiEvent.SaveIncome(
                                        id = incomeId ?: 0L,
                                        title = title,
                                        amountE4 = amountE4,
                                        currencyIso = targetCurrency,
                                        categoryId = selectedCategoryId,
                                        subcategoryId = selectedSubcategoryId,
                                        walletId = selectedWalletId,
                                        sourceName = sourceName,
                                        transactionReferenceId = transactionReferenceId,
                                        isRecurring = isRecurring,
                                        frequency = frequency,
                                        dateEpochMillis = dateEpochMillis,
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
