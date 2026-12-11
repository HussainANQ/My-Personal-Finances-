package com.example.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.local.entity.TimePeriodFilter
import com.example.core.data.preferences.UserPreferences
import com.example.core.data.preferences.UserPreferencesRepository
import com.example.core.data.repository.DashboardSummary
import com.example.core.data.repository.FinanceRepository
import com.example.core.i18n.LocaleNumberFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val summary: DashboardSummary = DashboardSummary(),
    val preferences: UserPreferences = UserPreferences(),
    val selectedPeriod: TimePeriodFilter = TimePeriodFilter.MONTHLY,
    val periodOffset: Int = 0,
    val activeCurrencyIso: String = "",
    val availableCurrencies: List<String> = emptyList(),
    val isLoading: Boolean = true
)

sealed interface DashboardUiEvent {
    data class SelectPeriod(val period: TimePeriodFilter) : DashboardUiEvent
    data class ShiftPeriod(val delta: Int) : DashboardUiEvent
    data class SelectCurrency(val currencyIso: String) : DashboardUiEvent
    data class SoftDeleteRecentExpense(val expenseId: Long) : DashboardUiEvent
    data class RestoreExpense(val expenseId: Long) : DashboardUiEvent
    data class HardDeleteExpense(val expenseId: Long) : DashboardUiEvent
}

sealed interface DashboardUiEffect {
    data class ShowExpenseMovedToTrashSnackbar(val expenseId: Long) : DashboardUiEffect
}

/**
 * Hilt ViewModel driving the Executive Neumorphic Dashboard screen with Weekly, Monthly,
 * Yearly cash-flow views and multi-currency inspection.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val financeRepository: FinanceRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedPeriodFlow = MutableStateFlow(TimePeriodFilter.MONTHLY)
    private val periodOffsetFlow = MutableStateFlow(0)
    private val selectedCurrencyIsoFlow = MutableStateFlow<String?>(null)

    private data class DashboardParams(
        val prefs: UserPreferences,
        val period: TimePeriodFilter,
        val offset: Int,
        val selectedCurrencyIso: String?
    )

    val uiState: StateFlow<DashboardUiState> = combine(
        preferencesRepository.userPreferences,
        selectedPeriodFlow,
        periodOffsetFlow,
        selectedCurrencyIsoFlow
    ) { prefs, period, offset, selectedCurrency ->
        DashboardParams(prefs, period, offset, selectedCurrency)
    }.flatMapLatest { params ->
        val (startMillis, endMillis) = LocaleNumberFormatter.periodBoundsMillis(
            period = params.period,
            offset = params.offset,
            firstDayOfWeek = params.prefs.firstDayOfWeek
        )
        val effectiveCurrency = params.selectedCurrencyIso
            ?.takeIf { it.isNotBlank() }
            ?: params.prefs.primaryCurrencyIso

        financeRepository.observeDashboardSummary(
            monthStartMillis = startMillis,
            monthEndMillis = endMillis,
            primaryCurrencyIso = effectiveCurrency
        ).map { summary ->
            val available = (
                params.prefs.activeCurrencyIsos +
                    summary.availableCurrencyIsos
                ).map { it.uppercase() }
                .filter { it.isNotBlank() }
                .distinct()

            DashboardUiState(
                summary = summary,
                preferences = params.prefs,
                selectedPeriod = params.period,
                periodOffset = params.offset,
                activeCurrencyIso = effectiveCurrency.ifBlank { available.firstOrNull().orEmpty() },
                availableCurrencies = available,
                isLoading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    private val _effects = MutableSharedFlow<DashboardUiEffect>()
    val effects: SharedFlow<DashboardUiEffect> = _effects.asSharedFlow()

    fun onEvent(event: DashboardUiEvent) {
        when (event) {
            is DashboardUiEvent.SelectPeriod -> {
                selectedPeriodFlow.value = event.period
                periodOffsetFlow.value = 0
            }
            is DashboardUiEvent.ShiftPeriod -> {
                val next = (periodOffsetFlow.value + event.delta).coerceAtMost(0)
                periodOffsetFlow.value = next
            }
            is DashboardUiEvent.SelectCurrency -> {
                selectedCurrencyIsoFlow.value = event.currencyIso
            }
            is DashboardUiEvent.SoftDeleteRecentExpense -> {
                viewModelScope.launch {
                    financeRepository.softDeleteExpense(event.expenseId)
                    _effects.emit(DashboardUiEffect.ShowExpenseMovedToTrashSnackbar(event.expenseId))
                }
            }
            is DashboardUiEvent.RestoreExpense -> {
                viewModelScope.launch { financeRepository.restoreExpense(event.expenseId) }
            }
            is DashboardUiEvent.HardDeleteExpense -> {
                viewModelScope.launch { financeRepository.hardDeleteExpense(event.expenseId) }
            }
        }
    }
}
