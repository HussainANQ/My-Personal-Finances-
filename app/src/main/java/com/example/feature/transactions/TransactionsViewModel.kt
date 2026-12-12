package com.example.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.local.entity.CategoryEntity
import com.example.core.data.local.entity.CategoryType
import com.example.core.data.local.entity.CategoryWithSubcategories
import com.example.core.data.local.entity.ExpenseEntity
import com.example.core.data.local.entity.IncomeEntity
import com.example.core.data.local.entity.IncomeFrequency
import com.example.core.data.local.entity.SubcategoryEntity
import com.example.core.data.local.entity.TimePeriodFilter
import com.example.core.data.local.entity.WalletBalanceEntity
import com.example.core.data.local.entity.WalletEntity
import com.example.core.data.local.entity.WalletTransferEntity
import com.example.core.data.local.entity.WalletType
import com.example.core.data.preferences.UserPreferences
import com.example.core.data.preferences.UserPreferencesRepository
import com.example.core.data.repository.FinanceRepository
import com.example.core.data.repository.WalletBalanceCalculator
import com.example.core.data.repository.WalletWithBalance
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocaleNumberFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TransactionTypeFilter {
    ALL,
    INCOME,
    EXPENSE
}

enum class IncomeFilterType {
    ALL,
    RECURRING,
    ONE_TIME
}

sealed interface TransactionLedgerItem {
    val stableKey: String
    val dateEpochMillis: Long

    data class IncomeItem(val income: IncomeEntity) : TransactionLedgerItem {
        override val stableKey: String = "inc_${income.id}"
        override val dateEpochMillis: Long = income.dateEpochMillis
    }

    data class ExpenseItem(val expense: ExpenseEntity) : TransactionLedgerItem {
        override val stableKey: String = "exp_${expense.id}"
        override val dateEpochMillis: Long = expense.dateEpochMillis
    }
}

data class DailyTransactionGroup(
    val dayStartMillis: Long,
    val items: List<TransactionLedgerItem>,
    val primaryDayNetE4: Long,
    val netE4ByCurrency: List<Pair<String, Long>> = emptyList()
)

data class TransactionsUiState(
    val items: List<TransactionLedgerItem> = emptyList(),
    val dailyGroups: List<DailyTransactionGroup> = emptyList(),
    val categoriesWithSubcategories: List<CategoryWithSubcategories> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val incomeCategories: List<CategoryEntity> = emptyList(),
    val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
    val subcategoriesById: Map<Long, SubcategoryEntity> = emptyMap(),
    val subcategoriesByCategoryId: Map<Long, List<SubcategoryEntity>> = emptyMap(),
    val incomesById: Map<Long, IncomeEntity> = emptyMap(),
    val expensesById: Map<Long, ExpenseEntity> = emptyMap(),
    val walletsWithBalances: List<WalletWithBalance> = emptyList(),
    val walletsById: Map<Long, WalletWithBalance> = emptyMap(),
    val cashBalancesE4ByCurrency: Map<String, Long> = emptyMap(),
    val customSources: List<String> = emptyList(),
    val trashedExpenses: List<ExpenseEntity> = emptyList(),
    val searchQuery: String = "",
    val typeFilter: TransactionTypeFilter = TransactionTypeFilter.ALL,
    val incomeFilter: IncomeFilterType = IncomeFilterType.ALL,
    val selectedCategoryId: Long? = null,
    val selectedCurrencyIso: String? = null,
    val availableCurrencyIsos: List<String> = emptyList(),
    val summaryCurrencyIso: String = "",
    val otherCurrencyNetSummariesE4: List<Pair<String, Long>> = emptyList(),
    val periodFilter: TimePeriodFilter = TimePeriodFilter.ALL_TIME,
    val periodOffset: Int = 0,
    val filteredPrimaryIncomeE4: Long = 0L,
    val filteredPrimaryExpensesE4: Long = 0L,
    val filteredPrimaryNetE4: Long = 0L,
    val preferences: UserPreferences = UserPreferences()
)

sealed interface TransactionsUiEvent {
    data class SearchQueryChanged(val query: String) : TransactionsUiEvent
    data class SelectTypeFilter(val typeFilter: TransactionTypeFilter) : TransactionsUiEvent
    data class SelectIncomeFilter(val incomeFilter: IncomeFilterType) : TransactionsUiEvent
    data class SelectCategory(val categoryId: Long?) : TransactionsUiEvent
    data class SelectCurrency(val currencyIso: String?) : TransactionsUiEvent
    data class SelectPeriodFilter(val periodFilter: TimePeriodFilter) : TransactionsUiEvent
    data class ShiftPeriod(val delta: Int) : TransactionsUiEvent
    data class SaveIncome(
        val id: Long = 0L,
        val title: String,
        val amountE4: Long,
        val currencyIso: String,
        val categoryId: Long? = null,
        val subcategoryId: Long? = null,
        val walletId: Long? = null,
        val sourceName: String = "",
        val transactionReferenceId: String = "",
        val isRecurring: Boolean,
        val frequency: IncomeFrequency,
        val dateEpochMillis: Long,
        val notes: String
    ) : TransactionsUiEvent
    data class DeleteIncome(val incomeId: Long) : TransactionsUiEvent
    data class SaveExpense(
        val id: Long = 0L,
        val title: String,
        val amountE4: Long,
        val currencyIso: String,
        val categoryId: Long,
        val subcategoryId: Long? = null,
        val walletId: Long? = null,
        val dateEpochMillis: Long,
        val receiptUri: String?,
        val transactionReferenceId: String = "",
        val notes: String
    ) : TransactionsUiEvent
    data class SoftDeleteExpense(val expenseId: Long) : TransactionsUiEvent
    data class RestoreExpense(val expenseId: Long) : TransactionsUiEvent
    data class HardDeleteExpense(val expenseId: Long) : TransactionsUiEvent
    data object PurgeTrash : TransactionsUiEvent
}

sealed interface TransactionsUiEffect {
    data object IncomeSaved : TransactionsUiEffect
    data object ExpenseSaved : TransactionsUiEffect
    data class MovedToTrash(val expenseId: Long) : TransactionsUiEffect
    data object ValidationRequired : TransactionsUiEffect
    data object ValidationPositiveAmount : TransactionsUiEffect
    data object ValidationZeroBalance : TransactionsUiEffect
    data object ValidationExceedsBalance : TransactionsUiEffect
}

/**
 * Unified Hilt ViewModel combining Income and Expense tracking, search, category/subcategory/
 * currency/recurrence/period filtering, per-currency available balance enforcement,
 * same-day grouping, receipt attachments, and Soft Delete / Trash Recovery.
 */
@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val financeRepository: FinanceRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val typeFilterFlow = MutableStateFlow(TransactionTypeFilter.ALL)
    private val incomeFilterFlow = MutableStateFlow(IncomeFilterType.ALL)
    private val selectedCategoryIdFlow = MutableStateFlow<Long?>(null)
    private val selectedCurrencyIsoFlow = MutableStateFlow<String?>(null)
    private val periodFilterFlow = MutableStateFlow(TimePeriodFilter.ALL_TIME)
    private val periodOffsetFlow = MutableStateFlow(0)

    private data class BaseFilterParams(
        val query: String,
        val typeFilter: TransactionTypeFilter,
        val incomeFilter: IncomeFilterType,
        val categoryId: Long?,
        val currencyIso: String?
    )

    private data class FilterParams(
        val query: String,
        val typeFilter: TransactionTypeFilter,
        val incomeFilter: IncomeFilterType,
        val categoryId: Long?,
        val currencyIso: String?,
        val periodFilter: TimePeriodFilter,
        val periodOffset: Int
    )

    private val baseFilterParamsFlow = combine(
        searchQueryFlow,
        typeFilterFlow,
        incomeFilterFlow,
        selectedCategoryIdFlow,
        selectedCurrencyIsoFlow
    ) { query, typeFilter, incomeFilter, categoryId, currencyIso ->
        BaseFilterParams(
            query = query,
            typeFilter = typeFilter,
            incomeFilter = incomeFilter,
            categoryId = categoryId,
            currencyIso = currencyIso
        )
    }

    private val filterParamsFlow = combine(
        baseFilterParamsFlow,
        periodFilterFlow,
        periodOffsetFlow
    ) { base, periodFilter, periodOffset ->
        FilterParams(
            query = base.query,
            typeFilter = base.typeFilter,
            incomeFilter = base.incomeFilter,
            categoryId = base.categoryId,
            currencyIso = base.currencyIso,
            periodFilter = periodFilter,
            periodOffset = periodOffset
        )
    }

    private data class BaseLedgerSnapshot(
        val incomes: List<IncomeEntity>,
        val expenses: List<ExpenseEntity>,
        val categoriesWithSubs: List<CategoryWithSubcategories>,
        val trashedExpenses: List<ExpenseEntity>,
        val sources: List<String>
    )

    private data class DataSnapshot(
        val incomes: List<IncomeEntity>,
        val expenses: List<ExpenseEntity>,
        val categoriesWithSubs: List<CategoryWithSubcategories>,
        val trashedExpenses: List<ExpenseEntity>,
        val sources: List<String>,
        val wallets: List<WalletEntity>,
        val walletBalances: List<WalletBalanceEntity>,
        val transfers: List<WalletTransferEntity>
    )

    private val baseLedgerSnapshotFlow = combine(
        financeRepository.observeAllIncomes(),
        financeRepository.observeActiveExpenses(searchQuery = "", categoryId = null),
        financeRepository.observeCategoriesWithSubcategories(),
        financeRepository.observeTrashedExpenses(),
        financeRepository.observeDistinctIncomeSources()
    ) { incomes, expenses, categoriesWithSubs, trashed, sources ->
        BaseLedgerSnapshot(incomes, expenses, categoriesWithSubs, trashed, sources)
    }

    private val dataSnapshotFlow = combine(
        baseLedgerSnapshotFlow,
        financeRepository.observeAllWallets(),
        financeRepository.observeAllWalletBalances(),
        financeRepository.observeAllTransfers()
    ) { base, wallets, walletBalances, transfers ->
        DataSnapshot(
            incomes = base.incomes,
            expenses = base.expenses,
            categoriesWithSubs = base.categoriesWithSubs,
            trashedExpenses = base.trashedExpenses,
            sources = base.sources,
            wallets = wallets,
            walletBalances = walletBalances,
            transfers = transfers
        )
    }

    val uiState: StateFlow<TransactionsUiState> = combine(
        dataSnapshotFlow,
        filterParamsFlow,
        preferencesRepository.userPreferences
    ) { data, filters, prefs ->
        val q = filters.query.trim().lowercase()
        val (periodStart, periodEnd) = LocaleNumberFormatter.periodBoundsMillis(
            period = filters.periodFilter,
            offset = filters.periodOffset,
            firstDayOfWeek = prefs.firstDayOfWeek
        )

        val allCategories = data.categoriesWithSubs.map { it.category }
        val expenseCategories = allCategories.filter { it.type == CategoryType.EXPENSE }
        val incomeCategories = allCategories.filter { it.type == CategoryType.INCOME }
        val categoriesById = allCategories.associateBy { it.id }
        val allSubcategories = data.categoriesWithSubs.flatMap { it.subcategories }
        val subcategoriesById = allSubcategories.associateBy { it.id }
        val subcategoriesByCategoryId = data.categoriesWithSubs.associate {
            it.category.id to it.subcategories
        }

        val availableCurrencies = (
            prefs.activeCurrencyIsos +
                data.incomes.map { it.currencyIso.uppercase() } +
                data.expenses.map { it.currencyIso.uppercase() } +
                data.walletBalances.map { it.currencyIso.uppercase() } +
                data.transfers.map { it.currencyIso.uppercase() }
            ).map { it.uppercase() }
            .filter { it.isNotBlank() }
            .distinct()

        val walletsWithBalances = WalletBalanceCalculator.calculateAllWalletsWithBalances(
            wallets = data.wallets,
            walletBalances = data.walletBalances,
            incomes = data.incomes,
            activeExpenses = data.expenses,
            transfers = data.transfers,
            configuredCurrencies = availableCurrencies
        )
        val walletsById = walletsWithBalances.associateBy { it.wallet.id }

        val rawCashMap = WalletBalanceCalculator.calculateAvailableCashByCurrency(
            walletBalances = data.walletBalances,
            incomes = data.incomes,
            activeExpenses = data.expenses,
            transfers = data.transfers
        )
        val cashBalancesE4ByCurrency = availableCurrencies.associateWith { iso ->
            rawCashMap[iso.uppercase()] ?: 0L
        }

        val activeCurrencyFilter = filters.currencyIso?.takeIf { iso ->
            availableCurrencies.any { it.equals(iso, ignoreCase = true) }
        }

        val filteredIncomes = if (filters.typeFilter == TransactionTypeFilter.EXPENSE) {
            emptyList()
        } else {
            data.incomes.filter { income ->
                val catName = income.categoryId?.let { categoriesById[it]?.localizedName(prefs.language)?.lowercase() }.orEmpty()
                val subName = income.subcategoryId?.let { subcategoriesById[it]?.localizedName(prefs.language)?.lowercase() }.orEmpty()
                val walletName = income.walletId?.let { walletsById[it]?.wallet?.name?.lowercase() }.orEmpty()
                val matchesQuery = q.isEmpty() ||
                    income.title.lowercase().contains(q) ||
                    income.sourceName.lowercase().contains(q) ||
                    income.transactionReferenceId.lowercase().contains(q) ||
                    walletName.contains(q) ||
                    income.notes.lowercase().contains(q) ||
                    catName.contains(q) ||
                    subName.contains(q)
                val matchesCategory = filters.categoryId == null || income.categoryId == filters.categoryId
                val matchesRecurrence = when (filters.incomeFilter) {
                    IncomeFilterType.ALL -> true
                    IncomeFilterType.RECURRING -> income.isRecurring
                    IncomeFilterType.ONE_TIME -> !income.isRecurring
                }
                val matchesCurrency = activeCurrencyFilter == null ||
                    income.currencyIso.equals(activeCurrencyFilter, ignoreCase = true)
                val matchesDate = income.dateEpochMillis in periodStart..periodEnd
                matchesQuery && matchesCategory && matchesRecurrence && matchesCurrency && matchesDate
            }
        }

        val filteredExpenses = if (filters.typeFilter == TransactionTypeFilter.INCOME) {
            emptyList()
        } else {
            data.expenses.filter { expense ->
                val catName = categoriesById[expense.categoryId]?.localizedName(prefs.language)?.lowercase().orEmpty()
                val subName = expense.subcategoryId?.let { subcategoriesById[it]?.localizedName(prefs.language)?.lowercase() }.orEmpty()
                val walletName = expense.walletId?.let { walletsById[it]?.wallet?.name?.lowercase() }.orEmpty()
                val matchesQuery = q.isEmpty() ||
                    expense.title.lowercase().contains(q) ||
                    expense.transactionReferenceId.lowercase().contains(q) ||
                    walletName.contains(q) ||
                    expense.notes.lowercase().contains(q) ||
                    catName.contains(q) ||
                    subName.contains(q)
                val matchesCategory = filters.categoryId == null || expense.categoryId == filters.categoryId
                val matchesCurrency = activeCurrencyFilter == null ||
                    expense.currencyIso.equals(activeCurrencyFilter, ignoreCase = true)
                val matchesDate = expense.dateEpochMillis in periodStart..periodEnd
                matchesQuery && matchesCategory && matchesCurrency && matchesDate
            }
        }

        val summaryCurrency = (
            activeCurrencyFilter
                ?: prefs.primaryCurrencyIso
            ).ifBlank { availableCurrencies.firstOrNull().orEmpty() }

        val mergedItems = (
            filteredIncomes.map { TransactionLedgerItem.IncomeItem(it) } +
                filteredExpenses.map { TransactionLedgerItem.ExpenseItem(it) }
            ).sortedByDescending { it.dateEpochMillis }

        val dailyGroups = mergedItems
            .groupBy { LocaleNumberFormatter.startOfDayMillis(it.dateEpochMillis) }
            .entries
            .sortedByDescending { it.key }
            .map { (dayStart, dayItems) ->
                val dayCurrencies = dayItems.map {
                    when (it) {
                        is TransactionLedgerItem.IncomeItem -> it.income.currencyIso.uppercase()
                        is TransactionLedgerItem.ExpenseItem -> it.expense.currencyIso.uppercase()
                    }
                }.distinct().sortedBy { iso ->
                    if (iso.equals(summaryCurrency, ignoreCase = true)) 0 else 1
                }

                val netE4ByCurrency = dayCurrencies.map { iso ->
                    val inc = dayItems.filterIsInstance<TransactionLedgerItem.IncomeItem>()
                        .filter { it.income.currencyIso.equals(iso, ignoreCase = true) }
                        .sumOf { it.income.amountE4 }
                    val exp = dayItems.filterIsInstance<TransactionLedgerItem.ExpenseItem>()
                        .filter { it.expense.currencyIso.equals(iso, ignoreCase = true) }
                        .sumOf { it.expense.amountE4 }
                    iso to (inc - exp)
                }

                val primaryDayNetE4 = netE4ByCurrency
                    .firstOrNull { it.first.equals(summaryCurrency, ignoreCase = true) }
                    ?.second
                    ?: 0L

                DailyTransactionGroup(
                    dayStartMillis = dayStart,
                    items = dayItems,
                    primaryDayNetE4 = primaryDayNetE4,
                    netE4ByCurrency = netE4ByCurrency
                )
            }

        val primaryIncomeTotal = filteredIncomes
            .filter { it.currencyIso.equals(summaryCurrency, ignoreCase = true) }
            .sumOf { it.amountE4 }
        val primaryExpenseTotal = filteredExpenses
            .filter { it.currencyIso.equals(summaryCurrency, ignoreCase = true) }
            .sumOf { it.amountE4 }

        val otherCurrencyNets = if (activeCurrencyFilter == null) {
            (filteredIncomes.map { it.currencyIso.uppercase() } +
                filteredExpenses.map { it.currencyIso.uppercase() })
                .distinct()
                .filter { !it.equals(summaryCurrency, ignoreCase = true) && it.isNotBlank() }
                .map { iso ->
                    val inc = filteredIncomes.filter { it.currencyIso.equals(iso, true) }.sumOf { it.amountE4 }
                    val exp = filteredExpenses.filter { it.currencyIso.equals(iso, true) }.sumOf { it.amountE4 }
                    iso to (inc - exp)
                }
        } else {
            emptyList()
        }

        TransactionsUiState(
            items = mergedItems,
            dailyGroups = dailyGroups,
            categoriesWithSubcategories = data.categoriesWithSubs,
            categories = allCategories,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            categoriesById = categoriesById,
            subcategoriesById = subcategoriesById,
            subcategoriesByCategoryId = subcategoriesByCategoryId,
            incomesById = data.incomes.associateBy { it.id },
            expensesById = data.expenses.associateBy { it.id },
            walletsWithBalances = walletsWithBalances,
            walletsById = walletsById,
            cashBalancesE4ByCurrency = cashBalancesE4ByCurrency,
            customSources = data.sources,
            trashedExpenses = data.trashedExpenses,
            searchQuery = filters.query,
            typeFilter = filters.typeFilter,
            incomeFilter = filters.incomeFilter,
            selectedCategoryId = filters.categoryId,
            selectedCurrencyIso = activeCurrencyFilter,
            availableCurrencyIsos = availableCurrencies,
            summaryCurrencyIso = summaryCurrency,
            otherCurrencyNetSummariesE4 = otherCurrencyNets,
            periodFilter = filters.periodFilter,
            periodOffset = filters.periodOffset,
            filteredPrimaryIncomeE4 = primaryIncomeTotal,
            filteredPrimaryExpensesE4 = primaryExpenseTotal,
            filteredPrimaryNetE4 = primaryIncomeTotal - primaryExpenseTotal,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState()
    )

    private val _effects = MutableSharedFlow<TransactionsUiEffect>()
    val effects: SharedFlow<TransactionsUiEffect> = _effects.asSharedFlow()

    fun onEvent(event: TransactionsUiEvent) {
        when (event) {
            is TransactionsUiEvent.SearchQueryChanged ->
                searchQueryFlow.value = event.query.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
            is TransactionsUiEvent.SelectTypeFilter -> {
                typeFilterFlow.value = event.typeFilter
                val currentCatId = selectedCategoryIdFlow.value
                if (currentCatId != null && event.typeFilter != TransactionTypeFilter.ALL) {
                    val cat = uiState.value.categoriesById[currentCatId]
                    val matchesType = when (event.typeFilter) {
                        TransactionTypeFilter.INCOME -> cat?.type == CategoryType.INCOME
                        TransactionTypeFilter.EXPENSE -> cat?.type == CategoryType.EXPENSE
                        TransactionTypeFilter.ALL -> true
                    }
                    if (!matchesType) {
                        selectedCategoryIdFlow.value = null
                    }
                }
            }
            is TransactionsUiEvent.SelectIncomeFilter -> incomeFilterFlow.value = event.incomeFilter
            is TransactionsUiEvent.SelectCategory -> selectedCategoryIdFlow.value = event.categoryId
            is TransactionsUiEvent.SelectCurrency -> selectedCurrencyIsoFlow.value = event.currencyIso
            is TransactionsUiEvent.SelectPeriodFilter -> {
                periodFilterFlow.value = event.periodFilter
                periodOffsetFlow.value = 0
            }
            is TransactionsUiEvent.ShiftPeriod -> {
                periodOffsetFlow.value = (periodOffsetFlow.value + event.delta).coerceAtMost(0)
            }
            is TransactionsUiEvent.SaveIncome -> saveIncome(event)
            is TransactionsUiEvent.DeleteIncome -> {
                viewModelScope.launch { financeRepository.deleteIncome(event.incomeId) }
            }
            is TransactionsUiEvent.SaveExpense -> saveExpense(event)
            is TransactionsUiEvent.SoftDeleteExpense -> {
                viewModelScope.launch {
                    financeRepository.softDeleteExpense(event.expenseId)
                    _effects.emit(TransactionsUiEffect.MovedToTrash(event.expenseId))
                }
            }
            is TransactionsUiEvent.RestoreExpense -> {
                viewModelScope.launch { financeRepository.restoreExpense(event.expenseId) }
            }
            is TransactionsUiEvent.HardDeleteExpense -> {
                viewModelScope.launch { financeRepository.hardDeleteExpense(event.expenseId) }
            }
            TransactionsUiEvent.PurgeTrash -> {
                viewModelScope.launch { financeRepository.purgeTrash() }
            }
        }
    }

    private fun saveIncome(event: TransactionsUiEvent.SaveIncome) {
        viewModelScope.launch {
            val safeTitle = event.title.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
            val allWallets = financeRepository.observeAllWallets().first()
            val targetWallet = event.walletId?.let { id -> allWallets.firstOrNull { it.id == id } }
            if (safeTitle.isBlank() || targetWallet == null) {
                _effects.emit(TransactionsUiEffect.ValidationRequired)
                return@launch
            }
            if (event.amountE4 <= 0L) {
                _effects.emit(TransactionsUiEffect.ValidationPositiveAmount)
                return@launch
            }
            val safeTxId = if (targetWallet.walletType != WalletType.CASH) {
                event.transactionReferenceId.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
            } else {
                ""
            }
            financeRepository.saveIncome(
                IncomeEntity(
                    id = event.id,
                    title = safeTitle,
                    amountE4 = event.amountE4,
                    currencyIso = event.currencyIso.trim().uppercase(),
                    categoryId = event.categoryId,
                    subcategoryId = event.subcategoryId,
                    walletId = targetWallet.id,
                    sourceName = event.sourceName.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH),
                    transactionReferenceId = safeTxId,
                    isRecurring = event.isRecurring,
                    frequency = if (event.isRecurring) event.frequency else IncomeFrequency.ONE_TIME,
                    dateEpochMillis = event.dateEpochMillis,
                    notes = event.notes.trim().take(InputLimits.MAX_NOTES_LENGTH)
                )
            )
            _effects.emit(TransactionsUiEffect.IncomeSaved)
        }
    }

    private fun saveExpense(event: TransactionsUiEvent.SaveExpense) {
        viewModelScope.launch {
            val safeTitle = event.title.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
            val allWallets = financeRepository.observeAllWallets().first()
            val targetWallet = event.walletId?.let { id -> allWallets.firstOrNull { it.id == id } }
            if (safeTitle.isBlank() || targetWallet == null) {
                _effects.emit(TransactionsUiEffect.ValidationRequired)
                return@launch
            }
            if (event.amountE4 <= 0L) {
                _effects.emit(TransactionsUiEffect.ValidationPositiveAmount)
                return@launch
            }
            val targetIso = event.currencyIso.trim().uppercase()
            val allIncomes = financeRepository.observeAllIncomes().first()
            val allExpenses = financeRepository.observeActiveExpenses(searchQuery = "", categoryId = null).first()
            val allWalletBalances = financeRepository.observeAllWalletBalances().first()
            val allTransfers = financeRepository.observeAllTransfers().first()

            val existingExpense = if (event.id != 0L) {
                allExpenses.firstOrNull { it.id == event.id }
            } else {
                null
            }

            val walletBalance = WalletBalanceCalculator.calculateWalletWithBalance(
                wallet = targetWallet,
                walletBalances = allWalletBalances,
                incomes = allIncomes,
                activeExpenses = allExpenses,
                transfers = allTransfers,
                configuredCurrencies = listOf(targetIso)
            ).balanceE4For(targetIso)

            val creditBackWallet = if (
                existingExpense != null &&
                existingExpense.walletId == targetWallet.id &&
                existingExpense.currencyIso.equals(targetIso, ignoreCase = true)
            ) {
                existingExpense.amountE4
            } else {
                0L
            }
            val maxAllowed = walletBalance + creditBackWallet

            if (maxAllowed <= 0L) {
                _effects.emit(TransactionsUiEffect.ValidationZeroBalance)
                return@launch
            }
            if (event.amountE4 > maxAllowed) {
                _effects.emit(TransactionsUiEffect.ValidationExceedsBalance)
                return@launch
            }

            val safeTxId = if (targetWallet.walletType != WalletType.CASH) {
                event.transactionReferenceId.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
            } else {
                ""
            }
            financeRepository.saveExpense(
                ExpenseEntity(
                    id = event.id,
                    title = safeTitle,
                    amountE4 = event.amountE4,
                    currencyIso = targetIso,
                    categoryId = event.categoryId,
                    subcategoryId = event.subcategoryId,
                    walletId = targetWallet.id,
                    dateEpochMillis = event.dateEpochMillis,
                    receiptUri = event.receiptUri,
                    transactionReferenceId = safeTxId,
                    notes = event.notes.trim().take(InputLimits.MAX_NOTES_LENGTH),
                    isDeleted = false,
                    deletedAt = null
                )
            )
            _effects.emit(TransactionsUiEffect.ExpenseSaved)
        }
    }
}
