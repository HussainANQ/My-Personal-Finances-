package com.example.feature.debts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.local.entity.DebtEntity
import com.example.core.data.local.entity.DebtType
import com.example.core.data.local.entity.DebtWithInstallments
import com.example.core.data.preferences.UserPreferences
import com.example.core.data.preferences.UserPreferencesRepository
import com.example.core.data.repository.FinanceRepository
import com.example.core.i18n.InputLimits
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

enum class DebtStatusFilter {
    ALL,
    ACTIVE,
    SETTLED
}

private data class DebtsFilterCriteria(
    val selectedTab: DebtType,
    val searchQuery: String,
    val selectedCurrencyIso: String?,
    val statusFilter: DebtStatusFilter
)

data class DebtsUiState(
    val selectedTab: DebtType = DebtType.DEBT_OWED,
    val searchQuery: String = "",
    val selectedCurrencyIso: String? = null,
    val statusFilter: DebtStatusFilter = DebtStatusFilter.ALL,
    val items: List<DebtWithInstallments> = emptyList(),
    val debtsById: Map<Long, DebtWithInstallments> = emptyMap(),
    val availableCurrencyIsos: List<String> = emptyList(),
    val recentCounterparties: List<String> = emptyList(),
    val activeSummaryCurrencyIso: String = "",
    val totalDebtsRemainingSummaryE4: Long = 0L,
    val totalLoansRemainingSummaryE4: Long = 0L,
    val otherDebtsTotalsE4ByCurrency: List<Pair<String, Long>> = emptyList(),
    val otherLoansTotalsE4ByCurrency: List<Pair<String, Long>> = emptyList(),
    val preferences: UserPreferences = UserPreferences()
)

sealed interface DebtsUiEvent {
    data class SelectTab(val type: DebtType) : DebtsUiEvent
    data class SearchQueryChanged(val query: String) : DebtsUiEvent
    data class SelectCurrency(val currencyIso: String?) : DebtsUiEvent
    data class SelectStatusFilter(val statusFilter: DebtStatusFilter) : DebtsUiEvent
    data class SaveDebt(
        val id: Long = 0L,
        val counterpartyName: String,
        val type: DebtType,
        val principalAmountE4: Long,
        val currencyIso: String,
        val dueDateEpochMillis: Long,
        val notes: String
    ) : DebtsUiEvent
    data class RecordInstallment(
        val debtId: Long,
        val paymentAmountE4: Long,
        val note: String
    ) : DebtsUiEvent
    data class DeleteDebt(val debtId: Long) : DebtsUiEvent
}

sealed interface DebtsUiEffect {
    data object DebtSaved : DebtsUiEffect
    data object InstallmentRecorded : DebtsUiEffect
    data object ValidationRequired : DebtsUiEffect
    data object ValidationPositiveAmount : DebtsUiEffect
}

/**
 * Hilt ViewModel managing Debts (owed by user), Loans (receivable by user), search, currency
 * and status filtering, edit preservation of prior installments, and multi-currency summaries.
 */
@HiltViewModel
class DebtsViewModel @Inject constructor(
    private val financeRepository: FinanceRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedTabFlow = MutableStateFlow(DebtType.DEBT_OWED)
    private val searchQueryFlow = MutableStateFlow("")
    private val selectedCurrencyIsoFlow = MutableStateFlow<String?>(null)
    private val statusFilterFlow = MutableStateFlow(DebtStatusFilter.ALL)

    private val filterCriteriaFlow = combine(
        selectedTabFlow,
        searchQueryFlow,
        selectedCurrencyIsoFlow,
        statusFilterFlow
    ) { tab, query, currencyIso, status ->
        DebtsFilterCriteria(
            selectedTab = tab,
            searchQuery = query,
            selectedCurrencyIso = currencyIso,
            statusFilter = status
        )
    }

    val uiState: StateFlow<DebtsUiState> = combine(
        financeRepository.observeAllDebtsWithInstallments(),
        filterCriteriaFlow,
        preferencesRepository.userPreferences
    ) { allDebts, filter, prefs ->
        val availableCurrencies = (prefs.activeCurrencyIsos + allDebts.map { it.debt.currencyIso })
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()

        val activeCurrencyFilter = filter.selectedCurrencyIso
            ?.trim()
            ?.uppercase()
            ?.takeIf { it in availableCurrencies }

        val recentCounterparties = allDebts
            .asSequence()
            .map { it.debt.counterpartyName.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(6)
            .toList()

        val trimmedQuery = filter.searchQuery.trim()
        val filtered = allDebts.filter { entry ->
            val debt = entry.debt
            val matchesTab = debt.type == filter.selectedTab
            val matchesCurrency = activeCurrencyFilter == null ||
                debt.currencyIso.equals(activeCurrencyFilter, ignoreCase = true)
            val matchesStatus = when (filter.statusFilter) {
                DebtStatusFilter.ALL -> true
                DebtStatusFilter.ACTIVE -> !debt.isSettled
                DebtStatusFilter.SETTLED -> debt.isSettled
            }
            val matchesSearch = trimmedQuery.isBlank() ||
                debt.counterpartyName.contains(trimmedQuery, ignoreCase = true) ||
                debt.notes.contains(trimmedQuery, ignoreCase = true) ||
                debt.currencyIso.contains(trimmedQuery, ignoreCase = true)

            matchesTab && matchesCurrency && matchesStatus && matchesSearch
        }

        val summaryCurrency = activeCurrencyFilter
            ?: prefs.primaryCurrencyIso.ifBlank { availableCurrencies.firstOrNull().orEmpty() }

        val debtsByCurrency = allDebts
            .asSequence()
            .map { it.debt }
            .filter { it.type == DebtType.DEBT_OWED && !it.isSettled }
            .groupBy { it.currencyIso.trim().uppercase() }
            .mapValues { (_, list) -> list.sumOf { it.remainingAmountE4 } }

        val loansByCurrency = allDebts
            .asSequence()
            .map { it.debt }
            .filter { it.type == DebtType.LOAN_RECEIVABLE && !it.isSettled }
            .groupBy { it.currencyIso.trim().uppercase() }
            .mapValues { (_, list) -> list.sumOf { it.remainingAmountE4 } }

        val summaryUpper = summaryCurrency.uppercase()
        val totalOwed = debtsByCurrency[summaryUpper] ?: 0L
        val totalLoans = loansByCurrency[summaryUpper] ?: 0L

        val otherDebts = debtsByCurrency.entries
            .filter { !it.key.equals(summaryUpper, ignoreCase = true) && it.value > 0L }
            .map { it.key to it.value }

        val otherLoans = loansByCurrency.entries
            .filter { !it.key.equals(summaryUpper, ignoreCase = true) && it.value > 0L }
            .map { it.key to it.value }

        DebtsUiState(
            selectedTab = filter.selectedTab,
            searchQuery = filter.searchQuery,
            selectedCurrencyIso = activeCurrencyFilter,
            statusFilter = filter.statusFilter,
            items = filtered,
            debtsById = allDebts.associateBy { it.debt.id },
            availableCurrencyIsos = availableCurrencies,
            recentCounterparties = recentCounterparties,
            activeSummaryCurrencyIso = summaryCurrency,
            totalDebtsRemainingSummaryE4 = totalOwed,
            totalLoansRemainingSummaryE4 = totalLoans,
            otherDebtsTotalsE4ByCurrency = otherDebts,
            otherLoansTotalsE4ByCurrency = otherLoans,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DebtsUiState()
    )

    private val _effects = MutableSharedFlow<DebtsUiEffect>()
    val effects: SharedFlow<DebtsUiEffect> = _effects.asSharedFlow()

    fun onEvent(event: DebtsUiEvent) {
        when (event) {
            is DebtsUiEvent.SelectTab -> selectedTabFlow.value = event.type
            is DebtsUiEvent.SearchQueryChanged -> searchQueryFlow.value = event.query.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
            is DebtsUiEvent.SelectCurrency -> selectedCurrencyIsoFlow.value = event.currencyIso
            is DebtsUiEvent.SelectStatusFilter -> statusFilterFlow.value = event.statusFilter
            is DebtsUiEvent.SaveDebt -> saveDebt(event)
            is DebtsUiEvent.RecordInstallment -> recordInstallment(event)
            is DebtsUiEvent.DeleteDebt -> {
                viewModelScope.launch { financeRepository.deleteDebt(event.debtId) }
            }
        }
    }

    private fun saveDebt(event: DebtsUiEvent.SaveDebt) {
        viewModelScope.launch {
            if (event.counterpartyName.isBlank()) {
                _effects.emit(DebtsUiEffect.ValidationRequired)
                return@launch
            }
            if (event.principalAmountE4 <= 0L) {
                _effects.emit(DebtsUiEffect.ValidationPositiveAmount)
                return@launch
            }
            val existing = if (event.id != 0L) {
                financeRepository.observeAllDebtsWithInstallments()
                    .first()
                    .firstOrNull { it.debt.id == event.id }
                    ?.debt
            } else {
                null
            }
            val alreadyPaid = if (existing != null) {
                (existing.principalAmountE4 - existing.remainingAmountE4).coerceAtLeast(0L)
            } else {
                0L
            }
            val newRemaining = (event.principalAmountE4 - alreadyPaid).coerceAtLeast(0L)
            val settled = newRemaining == 0L

            financeRepository.saveDebt(
                DebtEntity(
                    id = event.id,
                    counterpartyName = event.counterpartyName.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH),
                    type = event.type,
                    principalAmountE4 = event.principalAmountE4,
                    remainingAmountE4 = newRemaining,
                    currencyIso = event.currencyIso.trim().uppercase(),
                    dueDateEpochMillis = event.dueDateEpochMillis,
                    notes = event.notes.trim().take(InputLimits.MAX_NOTES_LENGTH),
                    isSettled = settled
                )
            )
            _effects.emit(DebtsUiEffect.DebtSaved)
        }
    }

    private fun recordInstallment(event: DebtsUiEvent.RecordInstallment) {
        viewModelScope.launch {
            if (event.paymentAmountE4 <= 0L) {
                _effects.emit(DebtsUiEffect.ValidationPositiveAmount)
                return@launch
            }
            financeRepository.recordInstallment(
                debtId = event.debtId,
                paymentAmountE4 = event.paymentAmountE4,
                paidAtEpochMillis = System.currentTimeMillis(),
                note = event.note.trim().take(InputLimits.MAX_NOTES_LENGTH)
            )
            _effects.emit(DebtsUiEffect.InstallmentRecorded)
        }
    }
}
