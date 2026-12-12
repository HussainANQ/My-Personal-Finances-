package com.example.feature.transactions

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.data.local.entity.CategoryEntity
import com.example.core.data.local.entity.CategoryType
import com.example.core.data.local.entity.ExpenseEntity
import com.example.core.data.local.entity.IncomeEntity
import com.example.core.data.local.entity.SubcategoryEntity
import com.example.core.data.local.entity.TimePeriodFilter
import com.example.core.data.preferences.UserPreferences
import com.example.core.data.repository.WalletWithBalance
import com.example.core.designsystem.CategoryIconRegistry
import com.example.core.designsystem.CompactSegmentedBar
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicCategoryPill
import com.example.core.designsystem.NeumorphicEmptyState
import com.example.core.designsystem.NeumorphicIconButton
import com.example.core.designsystem.NeumorphicInsetTextField
import com.example.core.designsystem.NeumorphicOverflowMenuButton
import com.example.core.designsystem.NeumorphicReliefButton
import com.example.core.designsystem.OverflowMenuAction
import com.example.core.designsystem.PeriodNavigatorRow
import com.example.core.designsystem.SegmentedOption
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
 * Combined Income & Expenses Cash Flow Ledger screen.
 *
 * Features a pinned Top App Bar with integrated search icon, compact Type / Period / Category
 * & Currency filters, same-day grouped Neumorphic Cards combining income & expenses on the same
 * calendar day, long-press context menus (Edit + Divider + Delete) replacing row overflow buttons,
 * and adaptive two-pane List-Detail layout on foldables, tablets, and laptops.
 */
@Composable
fun TransactionsScreen(
    snackbarHostState: SnackbarHostState,
    onEditIncome: (Long) -> Unit,
    onEditExpense: (Long) -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TransactionsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current
    val prefs = uiState.preferences

    var selectedItemKey by remember { mutableStateOf<String?>(null) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var searchFieldBounds by remember { mutableStateOf<Rect?>(null) }

    val inspectedItem = remember(uiState.items, selectedItemKey) {
        uiState.items.firstOrNull { it.stableKey == selectedItemKey }
            ?: uiState.items.firstOrNull()
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TransactionsUiEffect.IncomeSaved -> {
                    snackbarHostState.showSnackbar(strings.incomeSavedMessage)
                }
                TransactionsUiEffect.ExpenseSaved -> {
                    snackbarHostState.showSnackbar(strings.expenseSavedMessage)
                }
                is TransactionsUiEffect.MovedToTrash -> {
                    val result = snackbarHostState.showSnackbar(
                        message = strings.expenseMovedToTrash,
                        actionLabel = strings.undo,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.onEvent(TransactionsUiEvent.RestoreExpense(effect.expenseId))
                    }
                }
                TransactionsUiEffect.ValidationRequired -> {
                    snackbarHostState.showSnackbar(strings.validationRequiredError)
                }
                TransactionsUiEffect.ValidationPositiveAmount -> {
                    snackbarHostState.showSnackbar(strings.validationPositiveAmountError)
                }
                TransactionsUiEffect.ValidationZeroBalance -> {
                    snackbarHostState.showSnackbar(strings.zeroBalanceExpenseError)
                }
                TransactionsUiEffect.ValidationExceedsBalance -> {
                    snackbarHostState.showSnackbar(strings.exceedsBalanceError)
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
        TransactionsTopAppBar(
            searchQuery = uiState.searchQuery,
            onSearchChange = { viewModel.onEvent(TransactionsUiEvent.SearchQueryChanged(it)) },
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
                    item(key = "tx_summary_left") {
                        TransactionsSummaryCard(
                            uiState = uiState,
                            onSelectCurrency = {
                                viewModel.onEvent(TransactionsUiEvent.SelectCurrency(it))
                            }
                        )
                    }
                    item(key = "tx_filters_left") {
                        CompactTransactionsFiltersBar(
                            uiState = uiState,
                            onEvent = viewModel::onEvent
                        )
                    }
                    if (uiState.dailyGroups.isEmpty()) {
                        item(key = "tx_empty_left") {
                            NeumorphicEmptyState(
                                title = strings.noTransactionsYetTitle,
                                subtitle = strings.noTransactionsYetSubtitle
                            )
                        }
                    } else {
                        items(uiState.dailyGroups, key = { it.dayStartMillis }) { group ->
                            DailyTransactionsCard(
                                group = group,
                                categoriesById = uiState.categoriesById,
                                subcategoriesById = uiState.subcategoriesById,
                                walletsById = uiState.walletsById,
                                preferences = prefs,
                                selectedKey = inspectedItem?.stableKey,
                                onSelectItem = { selectedItemKey = it.stableKey },
                                onEditIncome = { onEditIncome(it.id) },
                                onDeleteIncome = { viewModel.onEvent(TransactionsUiEvent.DeleteIncome(it)) },
                                onEditExpense = { onEditExpense(it.id) },
                                onSoftDeleteExpense = { viewModel.onEvent(TransactionsUiEvent.SoftDeleteExpense(it)) }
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
                    if (inspectedItem != null) {
                        TransactionDetailPane(
                            item = inspectedItem,
                            categoriesById = uiState.categoriesById,
                            subcategoriesById = uiState.subcategoriesById,
                            walletsById = uiState.walletsById,
                            preferences = prefs,
                            onEditIncome = { onEditIncome(it.id) },
                            onDeleteIncome = { viewModel.onEvent(TransactionsUiEvent.DeleteIncome(it)) },
                            onEditExpense = { onEditExpense(it.id) },
                            onSoftDeleteExpense = { viewModel.onEvent(TransactionsUiEvent.SoftDeleteExpense(it)) }
                        )
                    } else {
                        NeumorphicEmptyState(
                            title = strings.transactionsTitle,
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
                    item(key = "tx_summary") {
                        TransactionsSummaryCard(
                            uiState = uiState,
                            onSelectCurrency = {
                                viewModel.onEvent(TransactionsUiEvent.SelectCurrency(it))
                            }
                        )
                    }
                    item(key = "tx_filters") {
                        CompactTransactionsFiltersBar(
                            uiState = uiState,
                            onEvent = viewModel::onEvent
                        )
                    }
                    if (uiState.dailyGroups.isEmpty()) {
                        item(key = "tx_empty") {
                            NeumorphicEmptyState(
                                title = strings.noTransactionsYetTitle,
                                subtitle = strings.noTransactionsYetSubtitle
                            )
                        }
                    } else {
                        items(uiState.dailyGroups, key = { it.dayStartMillis }) { group ->
                            DailyTransactionsCard(
                                group = group,
                                categoriesById = uiState.categoriesById,
                                subcategoriesById = uiState.subcategoriesById,
                                walletsById = uiState.walletsById,
                                preferences = prefs,
                                selectedKey = null,
                                onSelectItem = null,
                                onEditIncome = { onEditIncome(it.id) },
                                onDeleteIncome = { viewModel.onEvent(TransactionsUiEvent.DeleteIncome(it)) },
                                onEditExpense = { onEditExpense(it.id) },
                                onSoftDeleteExpense = { viewModel.onEvent(TransactionsUiEvent.SoftDeleteExpense(it)) }
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(88.dp)) }
                }
            }
        }
    }
}

/**
 * Pinned Top App Bar containing the Ledger title and a collapsible Search icon.
 * New Income/Expense records are created via the floating speed-dial action button.
 */
@Composable
private fun TransactionsTopAppBar(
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
            .softDropShadow(cornerRadius = 0.dp, offset = 3.dp, blurRadius = 8.dp, surfaceColor = neuColors.background)
    ) {
        AnimatedContent(
            targetState = isSearchExpanded,
            label = "transactions_app_bar_search"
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
                        testTag = "transactions_search_close"
                    )
                    NeumorphicInsetTextField(
                        value = searchQuery,
                        onValueChange = { onSearchChange(it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)) },
                        placeholder = strings.searchTransactionsPlaceholder,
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
                        testTag = "transactions_search_input"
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
                        text = strings.transactionsTitle,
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
                            contentDescription = strings.searchTransactionsPlaceholder,
                            size = 40.dp,
                            onClick = {
                                shouldRequestFocus = true
                                isSearchExpanded = true
                            },
                            testTag = "transactions_search_toggle"
                        )
                        NeumorphicIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = strings.navSettings,
                            size = 40.dp,
                            onClick = onOpenSettings,
                            testTag = "transactions_settings_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionsSummaryCard(
    uiState: TransactionsUiState,
    onSelectCurrency: (String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences
    val summaryIso = uiState.summaryCurrencyIso.ifBlank { prefs.primaryCurrencyIso }
    val summaryInfo = CurrencyCatalog.findByIso(summaryIso)

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (uiState.availableCurrencyIsos.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${summaryInfo.flag} ${summaryInfo.iso}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.slateAccent
                    )
                    if (uiState.selectedCurrencyIso != null) {
                        Text(
                            text = strings.allCurrencies,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = neuColors.emerald,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectCurrency(null) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.monthlyIncome,
                        style = MaterialTheme.typography.labelSmall,
                        color = neuColors.textSecondary
                    )
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = uiState.filteredPrimaryIncomeE4,
                            currencyIso = summaryIso,
                            preferences = prefs,
                            showSign = true
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.emerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.monthlyExpenses,
                        style = MaterialTheme.typography.labelSmall,
                        color = neuColors.textSecondary
                    )
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = -uiState.filteredPrimaryExpensesE4,
                            currencyIso = summaryIso,
                            preferences = prefs
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.coral,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = strings.netCashFlowLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = neuColors.textSecondary
                    )
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = uiState.filteredPrimaryNetE4,
                            currencyIso = summaryIso,
                            preferences = prefs,
                            showSign = true
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (uiState.filteredPrimaryNetE4 >= 0L) neuColors.emerald else neuColors.coral,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (uiState.otherCurrencyNetSummariesE4.isNotEmpty()) {
                HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.12f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.otherCurrencyNetSummariesE4.forEach { (iso, net) ->
                        val info = CurrencyCatalog.findByIso(iso)
                        val formatted = LocaleNumberFormatter.formatCurrency(
                            amountE4 = net,
                            currencyIso = iso,
                            preferences = prefs,
                            showSign = true
                        )
                        NeumorphicCategoryPill(
                            label = "${info.flag} $formatted",
                            selected = true,
                            selectedColor = if (net >= 0) neuColors.emerald else neuColors.coral,
                            onClick = { onSelectCurrency(iso) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact filter strip keeping Type, Period (Weekly / Monthly / Yearly / All Time), Period navigator,
 * Income Recurrence when Income is focused, and side-by-side Category & Currency dropdown pills.
 */
@Composable
private fun CompactTransactionsFiltersBar(
    uiState: TransactionsUiState,
    onEvent: (TransactionsUiEvent) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences

    var categoryFilterExpanded by remember { mutableStateOf(false) }
    var currencyFilterExpanded by remember { mutableStateOf(false) }

    val availableFilterCategories = when (uiState.typeFilter) {
        TransactionTypeFilter.INCOME -> uiState.incomeCategories
        TransactionTypeFilter.EXPENSE -> uiState.expenseCategories
        TransactionTypeFilter.ALL -> uiState.categories
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CompactSegmentedBar(
            options = listOf(
                SegmentedOption(TransactionTypeFilter.ALL, strings.allTransactionsFilter, neuColors.slateAccent, "tx_filter_all"),
                SegmentedOption(TransactionTypeFilter.INCOME, strings.incomeOnlyFilter, neuColors.emerald, "tx_filter_income"),
                SegmentedOption(TransactionTypeFilter.EXPENSE, strings.expensesOnlyFilter, neuColors.coral, "tx_filter_expenses")
            ),
            selected = uiState.typeFilter,
            onSelect = { onEvent(TransactionsUiEvent.SelectTypeFilter(it)) }
        )

        if (uiState.typeFilter == TransactionTypeFilter.INCOME) {
            CompactSegmentedBar(
                options = listOf(
                    SegmentedOption(IncomeFilterType.ALL, strings.allIncome, neuColors.emerald, "tx_income_all"),
                    SegmentedOption(IncomeFilterType.RECURRING, strings.recurringOnly, neuColors.emerald, "tx_income_recurring"),
                    SegmentedOption(IncomeFilterType.ONE_TIME, strings.oneTimeOnly, neuColors.slateAccent, "tx_income_onetime")
                ),
                selected = uiState.incomeFilter,
                onSelect = { onEvent(TransactionsUiEvent.SelectIncomeFilter(it)) }
            )
        }

        CompactSegmentedBar(
            options = listOf(
                SegmentedOption(TimePeriodFilter.WEEKLY, strings.weeklyFilter, neuColors.slateAccent, "tx_period_weekly"),
                SegmentedOption(TimePeriodFilter.MONTHLY, strings.monthlyFilter, neuColors.emerald, "tx_period_monthly"),
                SegmentedOption(TimePeriodFilter.YEARLY, strings.yearlyFilter, neuColors.slateAccent, "tx_period_yearly"),
                SegmentedOption(TimePeriodFilter.ALL_TIME, strings.allTimeFilter, neuColors.textPrimary, "tx_period_all")
            ),
            selected = uiState.periodFilter,
            onSelect = { onEvent(TransactionsUiEvent.SelectPeriodFilter(it)) }
        )

        if (uiState.periodFilter != TimePeriodFilter.ALL_TIME) {
            PeriodNavigatorRow(
                period = uiState.periodFilter,
                offset = uiState.periodOffset,
                preferences = prefs,
                onPrevious = { onEvent(TransactionsUiEvent.ShiftPeriod(-1)) },
                onNext = { onEvent(TransactionsUiEvent.ShiftPeriod(+1)) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                val activeLabel = uiState.selectedCategoryId?.let { id ->
                    uiState.categoriesById[id]?.localizedName(prefs.language)
                } ?: strings.allCategories
                val isFiltered = uiState.selectedCategoryId != null
                val categoryPillColor = uiState.selectedCategoryId?.let { id ->
                    uiState.categoriesById[id]?.let { Color(it.colorHex) }
                } ?: if (uiState.typeFilter == TransactionTypeFilter.INCOME) neuColors.emerald else neuColors.coral

                NeumorphicCategoryPill(
                    label = activeLabel,
                    icon = Icons.Rounded.FilterList,
                    selected = isFiltered,
                    selectedColor = categoryPillColor,
                    onClick = { categoryFilterExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "tx_subfilter_dropdown"
                )

                DropdownMenu(
                    expanded = categoryFilterExpanded,
                    onDismissRequest = { categoryFilterExpanded = false },
                    containerColor = neuColors.surfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.allCategories, color = neuColors.textPrimary) },
                        onClick = {
                            categoryFilterExpanded = false
                            onEvent(TransactionsUiEvent.SelectCategory(null))
                        }
                    )
                    if (availableFilterCategories.isNotEmpty()) {
                        HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.2f))
                    }
                    availableFilterCategories.forEach { category ->
                        val catColor = Color(category.colorHex)
                        val kindHint = if (uiState.typeFilter == TransactionTypeFilter.ALL) {
                            val tag = if (category.type == CategoryType.INCOME) {
                                strings.incomeOnlyFilter
                            } else {
                                strings.expensesOnlyFilter
                            }
                            " ($tag)"
                        } else {
                            ""
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${category.localizedName(prefs.language)}$kindHint",
                                    color = neuColors.textPrimary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryIconRegistry.resolveIcon(category.iconKey),
                                    contentDescription = null,
                                    tint = catColor
                                )
                            },
                            onClick = {
                                categoryFilterExpanded = false
                                onEvent(TransactionsUiEvent.SelectCategory(category.id))
                            }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                val selectedIso = uiState.selectedCurrencyIso
                val currencyLabel = if (selectedIso != null) {
                    val info = CurrencyCatalog.findByIso(selectedIso)
                    "${info.flag} ${info.iso}"
                } else {
                    strings.allCurrencies
                }

                NeumorphicCategoryPill(
                    label = currencyLabel,
                    icon = Icons.Rounded.CurrencyExchange,
                    selected = selectedIso != null,
                    selectedColor = neuColors.slateAccent,
                    onClick = { currencyFilterExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "tx_currency_filter_dropdown"
                )

                DropdownMenu(
                    expanded = currencyFilterExpanded,
                    onDismissRequest = { currencyFilterExpanded = false },
                    containerColor = neuColors.surfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.allCurrencies, color = neuColors.textPrimary) },
                        onClick = {
                            currencyFilterExpanded = false
                            onEvent(TransactionsUiEvent.SelectCurrency(null))
                        }
                    )
                    if (uiState.availableCurrencyIsos.isNotEmpty()) {
                        HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.2f))
                    }
                    uiState.availableCurrencyIsos.forEach { iso ->
                        val info = CurrencyCatalog.findByIso(iso)
                        DropdownMenuItem(
                            text = {
                                SymbolAwareText(
                                    text = "${info.flag} ${info.iso} (${info.symbol})",
                                    color = if (selectedIso.equals(iso, ignoreCase = true)) {
                                        neuColors.emerald
                                    } else {
                                        neuColors.textPrimary
                                    }
                                )
                            },
                            onClick = {
                                currencyFilterExpanded = false
                                onEvent(TransactionsUiEvent.SelectCurrency(iso))
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single Neumorphic card grouping all Income and Expense entries that occurred on the same calendar day.
 */
@Composable
private fun DailyTransactionsCard(
    group: DailyTransactionGroup,
    categoriesById: Map<Long, CategoryEntity>,
    subcategoriesById: Map<Long, SubcategoryEntity>,
    walletsById: Map<Long, WalletWithBalance>,
    preferences: UserPreferences,
    selectedKey: String?,
    onSelectItem: ((TransactionLedgerItem) -> Unit)?,
    onEditIncome: (IncomeEntity) -> Unit,
    onDeleteIncome: (Long) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onSoftDeleteExpense: (Long) -> Unit
) {
    val neuColors = LocalNeumorphicColors.current

    NeumorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_group_${group.dayStartMillis}"),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = LocaleNumberFormatter.formatDate(
                        epochMillis = group.dayStartMillis,
                        language = preferences.language,
                        digitStyle = preferences.digitStyle
                    ),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = neuColors.textSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    group.netE4ByCurrency.forEach { (iso, dayNet) ->
                        SymbolAwareText(
                            text = LocaleNumberFormatter.formatCurrency(
                                amountE4 = dayNet,
                                currencyIso = iso,
                                preferences = preferences,
                                showSign = true
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (dayNet >= 0) neuColors.emerald else neuColors.coral
                        )
                    }
                }
            }

            HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

            group.items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(
                        color = neuColors.darkShadow.copy(alpha = 0.08f),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                DailyEntryRow(
                    item = item,
                    categoriesById = categoriesById,
                    subcategoriesById = subcategoriesById,
                    walletsById = walletsById,
                    preferences = preferences,
                    isSelected = selectedKey == item.stableKey,
                    onClick = {
                        if (onSelectItem != null) {
                            onSelectItem(item)
                        } else {
                            when (item) {
                                is TransactionLedgerItem.IncomeItem -> onEditIncome(item.income)
                                is TransactionLedgerItem.ExpenseItem -> onEditExpense(item.expense)
                            }
                        }
                    },
                    onEditIncome = onEditIncome,
                    onDeleteIncome = onDeleteIncome,
                    onEditExpense = onEditExpense,
                    onSoftDeleteExpense = onSoftDeleteExpense
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DailyEntryRow(
    item: TransactionLedgerItem,
    categoriesById: Map<Long, CategoryEntity>,
    subcategoriesById: Map<Long, SubcategoryEntity>,
    walletsById: Map<Long, WalletWithBalance>,
    preferences: UserPreferences,
    isSelected: Boolean,
    onClick: () -> Unit,
    onEditIncome: (IncomeEntity) -> Unit,
    onDeleteIncome: (Long) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onSoftDeleteExpense: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    when (item) {
        is TransactionLedgerItem.IncomeItem -> {
            val income = item.income
            val category = income.categoryId?.let { categoriesById[it] }
            val subcategory = income.subcategoryId?.let { subcategoriesById[it] }
            val walletName = income.walletId?.let { walletsById[it]?.wallet?.name }
            val iconColor = category?.let { Color(it.colorHex) } ?: neuColors.emerald
            val iconVector = category?.let { CategoryIconRegistry.resolveIcon(it.iconKey) }
                ?: Icons.Rounded.ArrowDownward
            val currencyInfo = CurrencyCatalog.findByIso(income.currencyIso)
            val catSummary = buildString {
                category?.let { append(it.localizedName(preferences.language)) }
                if (subcategory != null) {
                    if (isNotEmpty()) append(" › ")
                    append(subcategory.localizedName(preferences.language))
                }
                if (income.sourceName.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(income.sourceName)
                }
                if (walletName != null) {
                    if (isNotEmpty()) append(" • ")
                    append(walletName)
                }
                if (income.transactionReferenceId.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append("${strings.transactionIdShort}: ${income.transactionReferenceId}")
                }
                if (isEmpty()) {
                    append(strings.frequencyLabel(income.frequency, preferences.language))
                }
            }
            val borderMod = if (isSelected) {
                Modifier.border(1.2.dp, neuColors.emerald.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            } else {
                Modifier
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(borderMod)
                        .clip(RoundedCornerShape(14.dp))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .combinedClickable(
                            onClick = onClick,
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuExpanded = true
                            }
                        )
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                        .testTag("income_item_${income.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(iconColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = income.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = neuColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$catSummary • ${
                                LocaleNumberFormatter.formatTime(
                                    income.dateEpochMillis,
                                    preferences.language,
                                    preferences.digitStyle
                                )
                            } • ${currencyInfo.flag} ${currencyInfo.iso}",
                            style = MaterialTheme.typography.bodySmall,
                            color = neuColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = income.amountE4,
                            currencyIso = income.currencyIso,
                            preferences = preferences,
                            showSign = true
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.emerald
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = neuColors.surfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.edit, color = neuColors.textPrimary) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = neuColors.slateAccent
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditIncome(income)
                        },
                        modifier = Modifier.testTag("edit_income_${income.id}")
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = neuColors.darkShadow.copy(alpha = 0.25f)
                    )
                    DropdownMenuItem(
                        text = { Text(strings.delete, color = neuColors.coral) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = neuColors.coral
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteIncome(income.id)
                        },
                        modifier = Modifier.testTag("delete_income_${income.id}")
                    )
                }
            }
        }

        is TransactionLedgerItem.ExpenseItem -> {
            val expense = item.expense
            val category = categoriesById[expense.categoryId]
            val subcategory = expense.subcategoryId?.let { subcategoriesById[it] }
            val walletName = expense.walletId?.let { walletsById[it]?.wallet?.name }
            val catColor = category?.let { Color(it.colorHex) } ?: neuColors.coral
            val categoryLabel = buildString {
                append(category?.localizedName(preferences.language) ?: strings.categoryLabel)
                if (subcategory != null) {
                    append(" › ")
                    append(subcategory.localizedName(preferences.language))
                }
                if (walletName != null) {
                    append(" • ")
                    append(walletName)
                }
                if (expense.transactionReferenceId.isNotBlank()) {
                    append(" • ")
                    append("${strings.transactionIdShort}: ${expense.transactionReferenceId}")
                }
            }
            val currencyInfo = CurrencyCatalog.findByIso(expense.currencyIso)
            val borderMod = if (isSelected) {
                Modifier.border(1.2.dp, neuColors.coral.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            } else {
                Modifier
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(borderMod)
                        .clip(RoundedCornerShape(14.dp))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .combinedClickable(
                            onClick = onClick,
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuExpanded = true
                            }
                        )
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                        .testTag("expense_item_${expense.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!expense.receiptUri.isNullOrBlank()) {
                        AsyncImage(
                            model = expense.receiptUri.toUri(),
                            contentDescription = strings.receiptAttached,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(catColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIconRegistry.resolveIcon(category?.iconKey ?: "category"),
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = expense.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = neuColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$categoryLabel • ${
                                    LocaleNumberFormatter.formatTime(
                                        expense.dateEpochMillis,
                                        preferences.language,
                                        preferences.digitStyle
                                    )
                                } • ${currencyInfo.flag} ${currencyInfo.iso}",
                                style = MaterialTheme.typography.bodySmall,
                                color = neuColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (!expense.receiptUri.isNullOrBlank()) {
                                Icon(
                                    imageVector = Icons.Rounded.AttachFile,
                                    contentDescription = strings.receiptAttached,
                                    tint = neuColors.slateAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = -expense.amountE4,
                            currencyIso = expense.currencyIso,
                            preferences = preferences
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.coral
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = neuColors.surfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.edit, color = neuColors.textPrimary) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = neuColors.slateAccent
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditExpense(expense)
                        },
                        modifier = Modifier.testTag("edit_expense_${expense.id}")
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = neuColors.darkShadow.copy(alpha = 0.25f)
                    )
                    DropdownMenuItem(
                        text = { Text(strings.softDelete, color = neuColors.coral) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = neuColors.coral
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onSoftDeleteExpense(expense.id)
                        },
                        modifier = Modifier.testTag("soft_delete_expense_${expense.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionDetailPane(
    item: TransactionLedgerItem,
    categoriesById: Map<Long, CategoryEntity>,
    subcategoriesById: Map<Long, SubcategoryEntity>,
    walletsById: Map<Long, WalletWithBalance>,
    preferences: UserPreferences,
    onEditIncome: (IncomeEntity) -> Unit,
    onDeleteIncome: (Long) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onSoftDeleteExpense: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current

    when (item) {
        is TransactionLedgerItem.IncomeItem -> {
            val income = item.income
            val category = income.categoryId?.let { categoriesById[it] }
            val subcategory = income.subcategoryId?.let { subcategoriesById[it] }
            val walletName = income.walletId?.let { walletsById[it]?.wallet?.name }
            val currencyInfo = CurrencyCatalog.findByIso(income.currencyIso)
            val subtitleText = buildString {
                category?.let { append(it.localizedName(preferences.language)) }
                if (subcategory != null) {
                    if (isNotEmpty()) append(" › ")
                    append(subcategory.localizedName(preferences.language))
                }
                if (income.sourceName.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(income.sourceName)
                }
                if (walletName != null) {
                    if (isNotEmpty()) append(" • ")
                    append(walletName)
                }
                if (income.transactionReferenceId.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append("${strings.transactionIdShort}: ${income.transactionReferenceId}")
                }
                if (isNotEmpty()) append(" • ")
                append(strings.frequencyLabel(income.frequency, preferences.language))
            }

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
                                text = income.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = neuColors.textPrimary
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = neuColors.emerald
                            )
                        }
                        SymbolAwareText(
                            text = LocaleNumberFormatter.formatCurrency(
                                amountE4 = income.amountE4,
                                currencyIso = income.currencyIso,
                                preferences = preferences,
                                showSign = true
                            ),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = neuColors.emerald
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = LocaleNumberFormatter.formatDateTime(
                                income.dateEpochMillis,
                                preferences.language,
                                preferences.digitStyle
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = neuColors.textSecondary
                        )
                        SymbolAwareText(
                            text = "${currencyInfo.flag} ${currencyInfo.iso} (${currencyInfo.symbol})",
                            style = MaterialTheme.typography.labelLarge,
                            color = neuColors.textSecondary
                        )
                    }

                    if (income.notes.isNotBlank()) {
                        NeumorphicCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(14.dp),
                            surfaceColor = neuColors.surfaceRecessed
                        ) {
                            Text(
                                text = income.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = neuColors.textPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeumorphicReliefButton(
                            text = strings.edit,
                            icon = Icons.Rounded.Edit,
                            onClick = { onEditIncome(income) },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        NeumorphicOverflowMenuButton(
                            contentDescription = strings.moreActionsDesc,
                            useNeumorphicSurface = true,
                            buttonSize = 48.dp,
                            actions = listOf(
                                OverflowMenuAction(
                                    label = strings.delete,
                                    icon = Icons.Rounded.DeleteOutline,
                                    isDestructive = true,
                                    onClick = { onDeleteIncome(income.id) }
                                )
                            )
                        )
                    }
                }
            }
        }

        is TransactionLedgerItem.ExpenseItem -> {
            val expense = item.expense
            val category = categoriesById[expense.categoryId]
            val subcategory = expense.subcategoryId?.let { subcategoriesById[it] }
            val walletName = expense.walletId?.let { walletsById[it]?.wallet?.name }
            val catColor = category?.let { Color(it.colorHex) } ?: neuColors.coral
            val currencyInfo = CurrencyCatalog.findByIso(expense.currencyIso)
            val catSubText = buildString {
                append(category?.localizedName(preferences.language) ?: strings.categoryLabel)
                if (subcategory != null) {
                    append(" › ")
                    append(subcategory.localizedName(preferences.language))
                }
                if (walletName != null) {
                    append(" • ")
                    append(walletName)
                }
                if (expense.transactionReferenceId.isNotBlank()) {
                    append(" • ")
                    append("${strings.transactionIdShort}: ${expense.transactionReferenceId}")
                }
            }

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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(catColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CategoryIconRegistry.resolveIcon(category?.iconKey ?: "category"),
                                    contentDescription = null,
                                    tint = catColor
                                )
                            }
                            Column {
                                Text(
                                    text = expense.title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = neuColors.textPrimary
                                )
                                Text(
                                    text = catSubText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = catColor
                                )
                            }
                        }
                        SymbolAwareText(
                            text = LocaleNumberFormatter.formatCurrency(
                                amountE4 = -expense.amountE4,
                                currencyIso = expense.currencyIso,
                                preferences = preferences
                            ),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = neuColors.coral
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = LocaleNumberFormatter.formatDateTime(
                                expense.dateEpochMillis,
                                preferences.language,
                                preferences.digitStyle
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = neuColors.textSecondary
                        )
                        SymbolAwareText(
                            text = "${currencyInfo.flag} ${currencyInfo.iso} (${currencyInfo.symbol})",
                            style = MaterialTheme.typography.labelLarge,
                            color = neuColors.textSecondary
                        )
                    }

                    if (!expense.receiptUri.isNullOrBlank()) {
                        AsyncImage(
                            model = expense.receiptUri.toUri(),
                            contentDescription = strings.receiptAttached,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                    }

                    if (expense.notes.isNotBlank()) {
                        NeumorphicCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(14.dp),
                            surfaceColor = neuColors.surfaceRecessed
                        ) {
                            Text(
                                text = expense.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = neuColors.textPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeumorphicReliefButton(
                            text = strings.edit,
                            icon = Icons.Rounded.Edit,
                            onClick = { onEditExpense(expense) },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        NeumorphicOverflowMenuButton(
                            contentDescription = strings.moreActionsDesc,
                            useNeumorphicSurface = true,
                            buttonSize = 48.dp,
                            actions = listOf(
                                OverflowMenuAction(
                                    label = strings.softDelete,
                                    icon = Icons.Rounded.DeleteOutline,
                                    isDestructive = true,
                                    onClick = { onSoftDeleteExpense(expense.id) }
                                )
                            )
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashRecoverySheet(
    trashedExpenses: List<ExpenseEntity>,
    preferences: UserPreferences,
    onDismiss: () -> Unit,
    onRestore: (Long) -> Unit,
    onHardDelete: (Long) -> Unit,
    onPurgeAll: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = neuColors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clearFocusOnTapOutside()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.trashTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = neuColors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (trashedExpenses.isNotEmpty()) {
                    NeumorphicReliefButton(
                        text = strings.purgeAllTrash,
                        accentColor = neuColors.coral,
                        contentColor = neuColors.surfaceElevated,
                        onClick = onPurgeAll,
                        testTag = "purge_all_trash_button"
                    )
                }
            }

            if (trashedExpenses.isEmpty()) {
                Text(
                    text = strings.trashEmpty,
                    style = MaterialTheme.typography.bodyLarge,
                    color = neuColors.textSecondary,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                trashedExpenses.forEach { expense ->
                    NeumorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = expense.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = neuColors.textPrimary
                                )
                                SymbolAwareText(
                                    text = LocaleNumberFormatter.formatCurrency(
                                        amountE4 = expense.amountE4,
                                        currencyIso = expense.currencyIso,
                                        preferences = preferences
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = neuColors.coral
                                )
                            }
                            NeumorphicIconButton(
                                icon = Icons.Rounded.RestoreFromTrash,
                                contentDescription = strings.restore,
                                tint = neuColors.emerald,
                                onClick = { onRestore(expense.id) },
                                testTag = "restore_expense_${expense.id}"
                            )
                            NeumorphicIconButton(
                                icon = Icons.Rounded.DeleteForever,
                                contentDescription = strings.hardDelete,
                                tint = neuColors.coral,
                                onClick = { onHardDelete(expense.id) },
                                testTag = "hard_delete_expense_${expense.id}"
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
