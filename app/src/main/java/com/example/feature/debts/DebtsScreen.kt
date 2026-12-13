package com.example.feature.debts

import com.example.core.money.Money
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.entity.DebtEntity
import com.example.core.data.local.entity.DebtType
import com.example.core.data.local.entity.DebtWithInstallments
import com.example.core.data.preferences.UserPreferences
import com.example.core.designsystem.CompactSegmentedBar
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicAmountTextField
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicCategoryPill
import com.example.core.designsystem.NeumorphicEmptyState
import com.example.core.designsystem.NeumorphicIconButton
import com.example.core.designsystem.NeumorphicInsetTextField
import com.example.core.designsystem.NeumorphicOverflowMenuButton
import com.example.core.designsystem.NeumorphicProgressBar
import com.example.core.designsystem.NeumorphicReliefButton
import com.example.core.designsystem.OverflowMenuAction
import com.example.core.designsystem.RequiredFieldsLegend
import com.example.core.designsystem.SegmentedOption
import com.example.core.designsystem.SheetActionFooter
import com.example.core.designsystem.SheetHeaderRow
import com.example.core.designsystem.SymbolAwareText
import com.example.core.designsystem.WindowWidthBucket
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.designsystem.clearFocusWhenTappedOutsideBounds
import com.example.core.designsystem.softDropShadow
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter

/**
 * Adaptive Neumorphic Debts & Loans Ledger screen featuring a pinned search-capable app bar,
 * multi-currency debt/loan summaries, status & currency filtering, contact-picker counterparty
 * entry, due date calendar picker, edit support, and transactional installment logs.
 */
@Composable
fun DebtsScreen(
    snackbarHostState: SnackbarHostState,
    onEditDebt: (DebtEntity) -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DebtsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current
    val prefs = uiState.preferences

    var activeInstallmentDebt by remember { mutableStateOf<DebtWithInstallments?>(null) }
    var selectedDebtId by remember { mutableStateOf<Long?>(null) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var searchFieldBounds by remember { mutableStateOf<Rect?>(null) }

    val inspectedDebt = remember(uiState.items, selectedDebtId) {
        uiState.items.firstOrNull { it.debt.id == selectedDebtId }
            ?: uiState.items.firstOrNull()
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.effects.collect { effect ->
            when (effect) {
                DebtsUiEffect.DebtSaved -> {
                    snackbarHostState.showSnackbar(strings.debtSavedMessage)
                }
                DebtsUiEffect.InstallmentRecorded -> {
                    activeInstallmentDebt = null
                    snackbarHostState.showSnackbar(strings.installmentRecordedMessage)
                }
                DebtsUiEffect.ValidationRequired -> {
                    snackbarHostState.showSnackbar(strings.validationRequiredError)
                }
                DebtsUiEffect.ValidationPositiveAmount -> {
                    snackbarHostState.showSnackbar(strings.validationPositiveAmountError)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(neuColors.background)
            .clearFocusWhenTappedOutsideBounds(
                isFocused = isSearchFocused,
                anchorBoundsInWindow = searchFieldBounds
            )
            .clearFocusOnTapOutside()
    ) {
        DebtsTopAppBar(
            searchQuery = uiState.searchQuery,
            onSearchChange = { viewModel.onEvent(DebtsUiEvent.SearchQueryChanged(it)) },
            onSearchFocusChanged = { isSearchFocused = it },
            onSearchFieldBoundsChanged = { searchFieldBounds = it },
            onOpenSettings = onOpenSettings
        )

        if (widthBucket == WindowWidthBucket.EXPANDED) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "debts_summary_left") {
                        DebtsSummaryRow(
                            uiState = uiState,
                            onSelectCurrency = { viewModel.onEvent(DebtsUiEvent.SelectCurrency(it)) }
                        )
                    }
                    item(key = "debts_tabs_left") {
                        DebtsSegmentedTabs(
                            selectedTab = uiState.selectedTab,
                            onSelectTab = { viewModel.onEvent(DebtsUiEvent.SelectTab(it)) }
                        )
                    }
                    item(key = "debts_filters_left") {
                        DebtsFiltersBar(
                            uiState = uiState,
                            onSelectStatus = { viewModel.onEvent(DebtsUiEvent.SelectStatusFilter(it)) },
                            onSelectCurrency = { viewModel.onEvent(DebtsUiEvent.SelectCurrency(it)) }
                        )
                    }
                    if (uiState.items.isEmpty()) {
                        item(key = "debts_empty_left") {
                            NeumorphicEmptyState(
                                title = strings.noDebtsYetTitle,
                                subtitle = strings.noDebtsYetSubtitle
                            )
                        }
                    } else {
                        items(uiState.items, key = { it.debt.id }) { item ->
                            DebtLedgerCard(
                                item = item,
                                preferences = prefs,
                                isSelected = inspectedDebt?.debt?.id == item.debt.id,
                                onSelect = { selectedDebtId = item.debt.id },
                                onRecordInstallment = { activeInstallmentDebt = item },
                                onEdit = { onEditDebt(item.debt) },
                                onDelete = { viewModel.onEvent(DebtsUiEvent.DeleteDebt(item.debt.id)) }
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(88.dp)) }
                }

                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (inspectedDebt != null) {
                        DebtDetailPane(
                            item = inspectedDebt,
                            preferences = prefs,
                            onRecordInstallment = { activeInstallmentDebt = inspectedDebt },
                            onEdit = { onEditDebt(inspectedDebt.debt) },
                            onDelete = {
                                viewModel.onEvent(DebtsUiEvent.DeleteDebt(inspectedDebt.debt.id))
                            }
                        )
                    } else {
                        NeumorphicEmptyState(
                            title = strings.navDebts,
                            subtitle = strings.selectItemToInspect
                        )
                    }
                    Spacer(modifier = Modifier.height(88.dp))
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = if (widthBucket == WindowWidthBucket.MEDIUM) 740.dp else 600.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "debts_summary") {
                        DebtsSummaryRow(
                            uiState = uiState,
                            onSelectCurrency = { viewModel.onEvent(DebtsUiEvent.SelectCurrency(it)) }
                        )
                    }
                    item(key = "debts_tabs") {
                        DebtsSegmentedTabs(
                            selectedTab = uiState.selectedTab,
                            onSelectTab = { viewModel.onEvent(DebtsUiEvent.SelectTab(it)) }
                        )
                    }
                    item(key = "debts_filters") {
                        DebtsFiltersBar(
                            uiState = uiState,
                            onSelectStatus = { viewModel.onEvent(DebtsUiEvent.SelectStatusFilter(it)) },
                            onSelectCurrency = { viewModel.onEvent(DebtsUiEvent.SelectCurrency(it)) }
                        )
                    }
                    if (uiState.items.isEmpty()) {
                        item(key = "debts_empty") {
                            NeumorphicEmptyState(
                                title = strings.noDebtsYetTitle,
                                subtitle = strings.noDebtsYetSubtitle
                            )
                        }
                    } else {
                        items(uiState.items, key = { it.debt.id }) { item ->
                            DebtLedgerCard(
                                item = item,
                                preferences = prefs,
                                isSelected = false,
                                onSelect = null,
                                onRecordInstallment = { activeInstallmentDebt = item },
                                onEdit = { onEditDebt(item.debt) },
                                onDelete = { viewModel.onEvent(DebtsUiEvent.DeleteDebt(item.debt.id)) }
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(88.dp)) }
                }
            }
        }
    }

    activeInstallmentDebt?.let { target ->
        RecordInstallmentSheet(
            debtWithInstallments = target,
            preferences = prefs,
            onDismiss = { activeInstallmentDebt = null },
            onSubmit = { amountE4, note ->
                viewModel.onEvent(
                    DebtsUiEvent.RecordInstallment(
                        debtId = target.debt.id,
                        paymentAmountE4 = amountE4,
                        note = note
                    )
                )
            }
        )
    }
}

/**
 * Pinned Top App Bar for the Debts & Loans Ledger with collapsible Search action.
 * New debts/loans are added via the floating action button.
 */
@Composable
private fun DebtsTopAppBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSearchFocusChanged: (Boolean) -> Unit,
    onSearchFieldBoundsChanged: (Rect?) -> Unit,
    onOpenSettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    var isSearchExpanded by rememberSaveable { mutableStateOf(searchQuery.isNotEmpty()) }
    var shouldRequestFocus by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    DisposableEffect(Unit) {
        onDispose {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            onSearchFocusChanged(false)
        }
    }

    LaunchedEffect(Unit) {
        if (searchQuery.isEmpty()) {
            isSearchExpanded = false
            onSearchFocusChanged(false)
            onSearchFieldBoundsChanged(null)
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotEmpty()) {
            isSearchExpanded = true
        }
    }

    LaunchedEffect(isSearchExpanded, shouldRequestFocus) {
        if (isSearchExpanded && shouldRequestFocus) {
            searchFocusRequester.requestFocus()
            shouldRequestFocus = false
        } else if (!isSearchExpanded) {
            onSearchFocusChanged(false)
            onSearchFieldBoundsChanged(null)
        }
    }

    BackHandler(enabled = isSearchExpanded) {
        onSearchChange("")
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onSearchFocusChanged(false)
        isSearchExpanded = false
    }

    Surface(
        color = neuColors.background,
        modifier = Modifier
            .fillMaxWidth()
            .softDropShadow(
                cornerRadius = 0.dp,
                offset = 3.dp,
                blurRadius = 8.dp,
                surfaceColor = neuColors.background
            )
    ) {
        AnimatedContent(
            targetState = isSearchExpanded,
            label = "debts_app_bar_search"
        ) { expanded ->
            if (expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeumorphicIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.close,
                        size = 44.dp,
                        onClick = {
                            onSearchChange("")
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onSearchFocusChanged(false)
                            isSearchExpanded = false
                        },
                        testTag = "debts_search_close"
                    )
                    NeumorphicInsetTextField(
                        value = searchQuery,
                        onValueChange = { onSearchChange(it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)) },
                        placeholder = strings.searchDebtsPlaceholder,
                        leadingIcon = Icons.Rounded.Search,
                        maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                        showCounter = false,
                        trailingContent = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.clearSearch,
                                        tint = neuColors.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        imeAction = ImeAction.Search,
                        fieldModifier = Modifier
                            .focusRequester(searchFocusRequester)
                            .onFocusChanged { onSearchFocusChanged(it.isFocused) },
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { onSearchFieldBoundsChanged(it.boundsInWindow()) },
                        testTag = "debts_search_input"
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.navDebts,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeumorphicIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = strings.searchDebtsPlaceholder,
                            size = 40.dp,
                            onClick = {
                                shouldRequestFocus = true
                                isSearchExpanded = true
                            },
                            testTag = "debts_search_toggle"
                        )
                        NeumorphicIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = strings.navSettings,
                            size = 40.dp,
                            onClick = onOpenSettings,
                            testTag = "debts_settings_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DebtsSummaryRow(
    uiState: DebtsUiState,
    onSelectCurrency: (String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences
    val summaryIso = uiState.activeSummaryCurrencyIso.ifBlank { prefs.primaryCurrencyIso }
    val summaryInfo = CurrencyCatalog.findByIso(summaryIso)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeumorphicCard(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${strings.debtsOwedShort} (${summaryInfo.flag} ${summaryInfo.iso})",
                        style = MaterialTheme.typography.labelMedium,
                        color = neuColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = uiState.totalDebtsRemainingSummaryE4,
                            currencyIso = summaryIso,
                            preferences = prefs
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.coral,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            NeumorphicCard(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${strings.loansReceivableShort} (${summaryInfo.flag} ${summaryInfo.iso})",
                        style = MaterialTheme.typography.labelMedium,
                        color = neuColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = uiState.totalLoansRemainingSummaryE4,
                            currencyIso = summaryIso,
                            preferences = prefs
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.emerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val otherTotals = if (uiState.selectedTab == DebtType.DEBT_OWED) {
            uiState.otherDebtsTotalsE4ByCurrency
        } else {
            uiState.otherLoansTotalsE4ByCurrency
        }
        val pillAccent = if (uiState.selectedTab == DebtType.DEBT_OWED) neuColors.coral else neuColors.emerald

        if (otherTotals.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                otherTotals.forEach { (iso, amountE4) ->
                    val info = CurrencyCatalog.findByIso(iso)
                    val formatted = LocaleNumberFormatter.formatCurrency(
                        amountE4 = amountE4,
                        currencyIso = iso,
                        preferences = prefs
                    )
                    NeumorphicCategoryPill(
                        label = "${info.flag} $formatted",
                        selected = true,
                        selectedColor = pillAccent,
                        onClick = { onSelectCurrency(iso) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DebtsSegmentedTabs(
    selectedTab: DebtType,
    onSelectTab: (DebtType) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    CompactSegmentedBar(
        options = listOf(
            SegmentedOption(DebtType.DEBT_OWED, strings.debtsOwedTab, neuColors.coral, "tab_debts_owed"),
            SegmentedOption(DebtType.LOAN_RECEIVABLE, strings.loansReceivableTab, neuColors.emerald, "tab_loans_receivable")
        ),
        selected = selectedTab,
        onSelect = onSelectTab
    )
}

@Composable
private fun DebtsFiltersBar(
    uiState: DebtsUiState,
    onSelectStatus: (DebtStatusFilter) -> Unit,
    onSelectCurrency: (String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences
    var currencyMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompactSegmentedBar(
            options = listOf(
                SegmentedOption(DebtStatusFilter.ALL, strings.allStatusesFilter, neuColors.slateAccent, "debt_status_all"),
                SegmentedOption(DebtStatusFilter.ACTIVE, strings.activeOnlyFilter, neuColors.coral, "debt_status_active"),
                SegmentedOption(DebtStatusFilter.SETTLED, strings.settledOnlyFilter, neuColors.emerald, "debt_status_settled")
            ),
            selected = uiState.statusFilter,
            onSelect = onSelectStatus,
            modifier = Modifier.weight(1f)
        )

        if (uiState.availableCurrencyIsos.size > 1) {
            val activeCurrencyInfo = uiState.selectedCurrencyIso?.let { CurrencyCatalog.findByIso(it) }
            Box {
                NeumorphicCategoryPill(
                    label = activeCurrencyInfo?.let { "${it.flag} ${it.iso}" } ?: strings.allCurrencies,
                    icon = if (activeCurrencyInfo == null) Icons.Rounded.CurrencyExchange else null,
                    selected = uiState.selectedCurrencyIso != null,
                    selectedColor = neuColors.slateAccent,
                    onClick = { currencyMenuExpanded = true },
                    testTag = "debts_currency_filter"
                )
                DropdownMenu(
                    expanded = currencyMenuExpanded,
                    onDismissRequest = { currencyMenuExpanded = false },
                    containerColor = neuColors.surfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.allCurrencies, color = neuColors.textPrimary) },
                        onClick = {
                            currencyMenuExpanded = false
                            onSelectCurrency(null)
                        }
                    )
                    uiState.availableCurrencyIsos.forEach { iso ->
                        val info = CurrencyCatalog.findByIso(iso)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${info.flag} ${info.iso} (${info.localizedName(prefs.language)})",
                                    color = neuColors.textPrimary
                                )
                            },
                            onClick = {
                                currencyMenuExpanded = false
                                onSelectCurrency(iso)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DebtLedgerCard(
    item: DebtWithInstallments,
    preferences: UserPreferences,
    isSelected: Boolean,
    onSelect: (() -> Unit)?,
    onRecordInstallment: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val debt = item.debt
    var showHistory by remember { mutableStateOf(false) }

    val paidAmountE4 = (debt.principalAmountE4 - debt.remainingAmountE4).coerceAtLeast(0L)
    val payoffFraction = if (debt.principalAmountE4 > 0L) {
        (paidAmountE4.toDouble() / debt.principalAmountE4.toDouble()).toFloat().coerceIn(0f, 1f)
    } else {
        1f
    }
    val accent = if (debt.type == DebtType.DEBT_OWED) neuColors.coral else neuColors.emerald
    val currencyInfo = CurrencyCatalog.findByIso(debt.currencyIso)

    val selectionMod = if (isSelected) {
        Modifier.border(
            width = 1.5.dp,
            color = accent.copy(alpha = 0.6f),
            shape = RoundedCornerShape(22.dp)
        )
    } else {
        Modifier
    }

    NeumorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(selectionMod)
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (onSelect != null) {
                    Modifier
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onSelect)
                } else {
                    Modifier
                }
            )
            .testTag("debt_item_${debt.id}"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = debt.counterpartyName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${
                            LocaleNumberFormatter.formatDateTime(
                                epochMillis = debt.dueDateEpochMillis,
                                language = preferences.language,
                                digitStyle = preferences.digitStyle
                            )
                        } • ${currencyInfo.flag} ${currencyInfo.iso}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neuColors.textSecondary
                    )
                }
                if (debt.isSettled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = strings.settledBadge,
                            tint = neuColors.emerald
                        )
                        Text(
                            text = strings.settledBadge,
                            style = MaterialTheme.typography.labelLarge,
                            color = neuColors.emerald
                        )
                    }
                } else {
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = debt.remainingAmountE4,
                            currencyIso = debt.currencyIso,
                            preferences = preferences
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }
            }

            NeumorphicProgressBar(
                progress = payoffFraction,
                fillColor = accent
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SymbolAwareText(
                    text = "${strings.paidProgressLabel}: ${
                        LocaleNumberFormatter.formatCurrency(
                            amountE4 = paidAmountE4,
                            currencyIso = debt.currencyIso,
                            preferences = preferences
                        )
                    }",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neuColors.textSecondary
                )
                SymbolAwareText(
                    text = "${strings.principalLabel}: ${
                        LocaleNumberFormatter.formatCurrency(
                            amountE4 = debt.principalAmountE4,
                            currencyIso = debt.currencyIso,
                            preferences = preferences
                        )
                    }",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neuColors.textSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!debt.isSettled) {
                    NeumorphicReliefButton(
                        text = strings.recordInstallment,
                        icon = Icons.Rounded.Payments,
                        accentColor = accent,
                        contentColor = neuColors.surfaceElevated,
                        onClick = onRecordInstallment,
                        modifier = Modifier.weight(1f),
                        testTag = "record_installment_${debt.id}"
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                if (item.installments.isNotEmpty() && onSelect == null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { showHistory = !showHistory }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = strings.installmentsHistory,
                            tint = neuColors.textSecondary
                        )
                        Text(
                            text = "${strings.installmentsHistory} (${item.installments.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = neuColors.textSecondary
                        )
                    }
                }
                val menuActions = buildList {
                    add(
                        OverflowMenuAction(
                            label = strings.edit,
                            icon = Icons.Rounded.Edit,
                            testTag = "edit_debt_${debt.id}",
                            onClick = onEdit
                        )
                    )
                    if (!debt.isSettled) {
                        add(
                            OverflowMenuAction(
                                label = strings.recordInstallment,
                                icon = Icons.Rounded.Payments,
                                onClick = onRecordInstallment
                            )
                        )
                    }
                    add(
                        OverflowMenuAction(
                            label = strings.delete,
                            icon = Icons.Rounded.DeleteOutline,
                            isDestructive = true,
                            testTag = "delete_debt_${debt.id}",
                            onClick = onDelete
                        )
                    )
                }
                NeumorphicOverflowMenuButton(
                    contentDescription = strings.moreActionsDesc,
                    useNeumorphicSurface = true,
                    testTag = "debt_menu_${debt.id}",
                    actions = menuActions
                )
            }

            AnimatedVisibility(visible = showHistory && item.installments.isNotEmpty()) {
                InstallmentsHistoryList(
                    item = item,
                    preferences = preferences,
                    accent = accent
                )
            }
        }
    }
}

@Composable
private fun DebtDetailPane(
    item: DebtWithInstallments,
    preferences: UserPreferences,
    onRecordInstallment: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val debt = item.debt
    val accent = if (debt.type == DebtType.DEBT_OWED) neuColors.coral else neuColors.emerald
    val paidAmountE4 = (debt.principalAmountE4 - debt.remainingAmountE4).coerceAtLeast(0L)
    val payoffFraction = if (debt.principalAmountE4 > 0L) {
        (paidAmountE4.toDouble() / debt.principalAmountE4.toDouble()).toFloat().coerceIn(0f, 1f)
    } else {
        1f
    }
    val currencyInfo = CurrencyCatalog.findByIso(debt.currencyIso)

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = debt.counterpartyName,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.textPrimary
                    )
                    SymbolAwareText(
                        text = "${strings.debtTypeLabel(debt.type, preferences.language)} • ${currencyInfo.flag} ${currencyInfo.iso} (${currencyInfo.symbol})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neuColors.textSecondary
                    )
                }
                SymbolAwareText(
                    text = LocaleNumberFormatter.formatCurrency(
                        amountE4 = debt.remainingAmountE4,
                        currencyIso = debt.currencyIso,
                        preferences = preferences
                    ),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }

            Text(
                text = "${strings.dueDateLabel}: ${
                    LocaleNumberFormatter.formatDateTime(
                        epochMillis = debt.dueDateEpochMillis,
                        language = preferences.language,
                        digitStyle = preferences.digitStyle
                    )
                }",
                style = MaterialTheme.typography.bodyMedium,
                color = neuColors.textSecondary
            )

            NeumorphicProgressBar(
                progress = payoffFraction,
                fillColor = accent,
                height = 14.dp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SymbolAwareText(
                    text = "${strings.paidProgressLabel}: ${
                        LocaleNumberFormatter.formatCurrency(
                            amountE4 = paidAmountE4,
                            currencyIso = debt.currencyIso,
                            preferences = preferences
                        )
                    }",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neuColors.textSecondary
                )
                SymbolAwareText(
                    text = "${strings.principalLabel}: ${
                        LocaleNumberFormatter.formatCurrency(
                            amountE4 = debt.principalAmountE4,
                            currencyIso = debt.currencyIso,
                            preferences = preferences
                        )
                    }",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neuColors.textSecondary
                )
            }

            if (debt.notes.isNotBlank()) {
                NeumorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    surfaceColor = neuColors.surfaceRecessed
                ) {
                    Text(
                        text = debt.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neuColors.textPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!debt.isSettled) {
                    NeumorphicReliefButton(
                        text = strings.recordInstallment,
                        icon = Icons.Rounded.Payments,
                        accentColor = accent,
                        contentColor = neuColors.surfaceElevated,
                        onClick = onRecordInstallment,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                NeumorphicOverflowMenuButton(
                    contentDescription = strings.moreActionsDesc,
                    useNeumorphicSurface = true,
                    buttonSize = 48.dp,
                    actions = listOf(
                        OverflowMenuAction(
                            label = strings.edit,
                            icon = Icons.Rounded.Edit,
                            onClick = onEdit
                        ),
                        OverflowMenuAction(
                            label = strings.delete,
                            icon = Icons.Rounded.DeleteOutline,
                            isDestructive = true,
                            onClick = onDelete
                        )
                    )
                )
            }

            Text(
                text = "${strings.installmentsHistory} (${item.installments.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = neuColors.textPrimary
            )

            if (item.installments.isEmpty()) {
                Text(
                    text = "—",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neuColors.textMuted
                )
            } else {
                InstallmentsHistoryList(
                    item = item,
                    preferences = preferences,
                    accent = accent
                )
            }
        }
    }
}

@Composable
private fun InstallmentsHistoryList(
    item: DebtWithInstallments,
    preferences: UserPreferences,
    accent: Color
) {
    val neuColors = LocalNeumorphicColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item.installments.sortedByDescending { it.paidAtEpochMillis }.forEach { inst ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = LocaleNumberFormatter.formatDateTime(
                            epochMillis = inst.paidAtEpochMillis,
                            language = preferences.language,
                            digitStyle = preferences.digitStyle
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = neuColors.textMuted
                    )
                    if (inst.note.isNotBlank()) {
                        Text(
                            text = inst.note,
                            style = MaterialTheme.typography.labelSmall,
                            color = neuColors.textSecondary
                        )
                    }
                }
                SymbolAwareText(
                    text = LocaleNumberFormatter.formatCurrency(
                        amountE4 = inst.paymentAmountE4,
                        currencyIso = item.debt.currencyIso,
                        preferences = preferences
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordInstallmentSheet(
    debtWithInstallments: DebtWithInstallments,
    preferences: UserPreferences,
    onDismiss: () -> Unit,
    onSubmit: (amountE4: Long, note: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val debt = debtWithInstallments.debt
    val accent = if (debt.type == DebtType.DEBT_OWED) neuColors.coral else neuColors.emerald

    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = neuColors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .clearFocusOnTapOutside()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeaderRow(
                title = "${strings.recordInstallment} — ${debt.counterpartyName}",
                icon = Icons.Rounded.Payments,
                accentColor = accent,
                onDismiss = onDismiss
            )

            RequiredFieldsLegend()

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
                        text = strings.remainingLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = neuColors.textSecondary
                    )
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = debt.remainingAmountE4,
                            currencyIso = debt.currencyIso,
                            preferences = preferences
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }
            }

            NeumorphicAmountTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    validationError = null
                },
                label = "${strings.installmentAmountLabel} (${debt.currencyIso})",
                preferences = preferences,
                required = true,
                maxAmountE4 = debt.remainingAmountE4,
                helperText = "${strings.maxAllowedLabel}: ${
                    LocaleNumberFormatter.formatCurrency(
                        amountE4 = debt.remainingAmountE4,
                        currencyIso = debt.currencyIso,
                        preferences = preferences
                    )
                }",
                imeAction = ImeAction.Next,
                testTag = "installment_amount_input"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0.25 to "25%",
                    0.5 to "50%",
                    1.0 to strings.payFullAmount
                ).forEach { (fraction, label) ->
                    val presetValueE4 = Money.convert(debt.remainingAmountE4, fraction) ?: debt.remainingAmountE4
                    NeumorphicCategoryPill(
                        label = label,
                        selected = false,
                        selectedColor = accent,
                        onClick = {
                            amountText = LocaleNumberFormatter.formatRawEditableAmount(
                                amountE4 = presetValueE4,
                                decimalPlaces = preferences.decimalPlaces
                            )
                            validationError = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            NeumorphicInsetTextField(
                value = note,
                onValueChange = { note = it.take(InputLimits.MAX_NOTES_LENGTH) },
                label = strings.notesLabel,
                placeholder = strings.notesLabel,
                maxLength = InputLimits.MAX_NOTES_LENGTH,
                singleLine = false,
                imeAction = ImeAction.Done
            )

            SheetActionFooter(
                errorMessage = validationError,
                accentColor = neuColors.emerald,
                onCancel = onDismiss,
                onSave = {
                    val amountE4 = Money.parseOrZero(amountText)
                    if (amountE4 <= 0L) {
                        validationError = strings.validationPositiveAmountError
                    } else {
                        onSubmit(amountE4.coerceAtMost(debt.remainingAmountE4), note.take(InputLimits.MAX_NOTES_LENGTH))
                    }
                },
                saveTestTag = "save_installment_button",
                applyWindowInsets = true
            )
        }
    }
}


