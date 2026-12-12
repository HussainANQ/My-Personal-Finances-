package com.example.feature.wallets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.local.entity.ExpenseEntity
import com.example.core.data.local.entity.IncomeEntity
import com.example.core.data.local.entity.WalletBalanceEntity
import com.example.core.data.local.entity.WalletEntity
import com.example.core.data.local.entity.WalletMovementType
import com.example.core.data.local.entity.WalletTransferEntity
import com.example.core.data.local.entity.WalletType
import com.example.core.data.preferences.UserPreferences
import com.example.core.data.preferences.UserPreferencesRepository
import com.example.core.data.repository.FinanceRepository
import com.example.core.data.repository.WalletBalanceCalculator
import com.example.core.data.repository.WalletWithBalance
import com.example.core.i18n.InputLimits
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WalletsUiState(
    val wallets: List<WalletWithBalance> = emptyList(),
    val filteredWallets: List<WalletWithBalance> = emptyList(),
    val walletsById: Map<Long, WalletWithBalance> = emptyMap(),
    val transfers: List<WalletTransferEntity> = emptyList(),
    val filteredTransfers: List<WalletTransferEntity> = emptyList(),
    val selectedTypeFilter: WalletType? = null,
    val selectedCurrencyIso: String? = null,
    val summaryCurrencyIso: String = "SAR",
    val totalBalanceInSummaryCurrencyE4: Long = 0L,
    val otherCurrencyWalletTotalsE4: Map<String, Long> = emptyMap(),
    val availableCurrencyIsos: List<String> = listOf("SAR"),
    val userPlatformSuggestions: List<String> = emptyList(),
    val searchQuery: String = "",
    val preferences: UserPreferences = UserPreferences()
)

sealed interface WalletsUiEvent {
    data class SelectTypeFilter(val type: WalletType?) : WalletsUiEvent
    data class SelectCurrency(val currencyIso: String?) : WalletsUiEvent
    data class SearchQueryChanged(val query: String) : WalletsUiEvent
    data class SaveWallet(
        val id: Long = 0L,
        val name: String,
        val walletType: WalletType,
        val platformName: String,
        val initialBalancesE4ByCurrency: Map<String, Long>,
        val colorHex: Long,
        val iconKey: String,
        val iconUri: String,
        val iconHash: String,
        val notes: String
    ) : WalletsUiEvent
    data class DeleteWallet(val walletId: Long) : WalletsUiEvent
    data class SaveTransfer(
        val walletId: Long,
        val destinationWalletId: Long?,
        val movementType: WalletMovementType,
        val amountE4: Long,
        val currencyIso: String,
        val targetCurrencyIso: String = "",
        val targetAmountE4: Long = 0L,
        val exchangeRate: Double = 0.0,
        val platformName: String,
        val counterpartyName: String,
        val transactionReferenceId: String = "",
        val dateEpochMillis: Long,
        val notes: String
    ) : WalletsUiEvent
    data class DeleteTransfer(val transferId: Long) : WalletsUiEvent
}

sealed interface WalletsUiEffect {
    data object WalletSaved : WalletsUiEffect
    data object WalletDeleted : WalletsUiEffect
    data object TransferSaved : WalletsUiEffect
    data object TransferDeleted : WalletsUiEffect
    data object ValidationRequired : WalletsUiEffect
    data object ValidationPositiveAmount : WalletsUiEffect
    data object ValidationDifferentWallet : WalletsUiEffect
    data object ValidationInsufficientBalance : WalletsUiEffect
    data object ValidationSameCurrency : WalletsUiEffect
    data object ValidationPositiveExchangeRate : WalletsUiEffect
    data object DuplicateWalletName : WalletsUiEffect
    data object DuplicateWalletColor : WalletsUiEffect
    data object DuplicateWalletIcon : WalletsUiEffect
}

@HiltViewModel
class WalletsViewModel @Inject constructor(
    private val repository: FinanceRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val typeFilter = MutableStateFlow<WalletType?>(null)
    private val currencyFilter = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")

    private val _effects = MutableSharedFlow<WalletsUiEffect>(extraBufferCapacity = 8)
    val effects = _effects.asSharedFlow()

    private data class FilterSnapshot(
        val typeFilter: WalletType?,
        val currencyFilter: String?,
        val searchQuery: String,
        val preferences: UserPreferences
    )

    private data class DataSnapshot(
        val wallets: List<WalletEntity>,
        val walletBalances: List<WalletBalanceEntity>,
        val transfers: List<WalletTransferEntity>,
        val incomes: List<IncomeEntity>,
        val activeExpenses: List<ExpenseEntity>
    )

    private val filterFlow = combine(
        typeFilter,
        currencyFilter,
        searchQuery,
        preferencesRepository.userPreferences
    ) { type, curr, query, prefs ->
        FilterSnapshot(type, curr, query, prefs)
    }

    private val dataFlow = combine(
        repository.observeAllWallets(),
        repository.observeAllWalletBalances(),
        repository.observeAllTransfers(),
        repository.observeAllIncomes(),
        repository.observeActiveExpenses("", null)
    ) { wallets, walletBalances, transfers, incomes, expenses ->
        DataSnapshot(wallets, walletBalances, transfers, incomes, expenses)
    }

    val uiState: StateFlow<WalletsUiState> = combine(dataFlow, filterFlow) { data, filter ->
        val prefs = filter.preferences
        val configuredCurrencies = prefs.activeCurrencyIsos
            .ifEmpty { listOf(prefs.primaryCurrencyIso) }
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()

        val currencySet = (
            configuredCurrencies +
                data.walletBalances.map { it.currencyIso.trim().uppercase() } +
                data.transfers.map { it.currencyIso.trim().uppercase() } +
                data.transfers.map { it.targetCurrencyIso.trim().uppercase() }
            ).filter { it.isNotBlank() }.distinct()

        val allWallets = WalletBalanceCalculator.calculateAllWalletsWithBalances(
            wallets = data.wallets,
            walletBalances = data.walletBalances,
            incomes = data.incomes,
            activeExpenses = data.activeExpenses,
            transfers = data.transfers,
            configuredCurrencies = currencySet
        )
        val walletsById = allWallets.associateBy { it.wallet.id }

        val activeSummaryIso = filter.currencyFilter?.trim()?.uppercase()
            ?: prefs.primaryCurrencyIso.trim().uppercase()

        val totalsByCurrency = currencySet.associateWith { iso ->
            allWallets.sumOf { it.balanceE4For(iso) }
        }

        val totalInSummary = totalsByCurrency[activeSummaryIso] ?: 0L
        val otherTotals = totalsByCurrency.filterKeys { !it.equals(activeSummaryIso, ignoreCase = true) }

        val queryTrimmed = filter.searchQuery.trim()
        val matchingWallets = allWallets.filter { wb ->
            val typeOk = filter.typeFilter == null || wb.wallet.walletType == filter.typeFilter
            val queryOk = queryTrimmed.isBlank() ||
                wb.wallet.name.contains(queryTrimmed, ignoreCase = true) ||
                wb.wallet.platformName.contains(queryTrimmed, ignoreCase = true) ||
                wb.wallet.notes.contains(queryTrimmed, ignoreCase = true)
            typeOk && queryOk
        }

        val matchingTransfers = data.transfers.filter { tr ->
            val sourceWallet = walletsById[tr.walletId]?.wallet
            val destWallet = tr.destinationWalletId?.let { walletsById[it]?.wallet }
            val typeOk = filter.typeFilter == null ||
                sourceWallet?.walletType == filter.typeFilter ||
                destWallet?.walletType == filter.typeFilter
            val currOk = filter.currencyFilter == null ||
                tr.currencyIso.equals(filter.currencyFilter, ignoreCase = true) ||
                tr.targetCurrencyIso.equals(filter.currencyFilter, ignoreCase = true)
            val queryOk = queryTrimmed.isBlank() ||
                tr.platformName.contains(queryTrimmed, ignoreCase = true) ||
                tr.counterpartyName.contains(queryTrimmed, ignoreCase = true) ||
                tr.transactionReferenceId.contains(queryTrimmed, ignoreCase = true) ||
                tr.currencyIso.contains(queryTrimmed, ignoreCase = true) ||
                tr.targetCurrencyIso.contains(queryTrimmed, ignoreCase = true) ||
                tr.notes.contains(queryTrimmed, ignoreCase = true) ||
                (sourceWallet?.name?.contains(queryTrimmed, ignoreCase = true) == true) ||
                (destWallet?.name?.contains(queryTrimmed, ignoreCase = true) == true)
            typeOk && currOk && queryOk
        }

        val userPlatforms = (
            data.wallets.map { it.platformName.trim() } +
                data.transfers.map { it.platformName.trim() }
            ).filter { it.isNotBlank() }.distinct()

        WalletsUiState(
            wallets = allWallets,
            filteredWallets = matchingWallets,
            walletsById = walletsById,
            transfers = data.transfers,
            filteredTransfers = matchingTransfers,
            selectedTypeFilter = filter.typeFilter,
            selectedCurrencyIso = filter.currencyFilter,
            summaryCurrencyIso = activeSummaryIso,
            totalBalanceInSummaryCurrencyE4 = totalInSummary,
            otherCurrencyWalletTotalsE4 = otherTotals,
            availableCurrencyIsos = currencySet,
            userPlatformSuggestions = userPlatforms,
            searchQuery = filter.searchQuery,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WalletsUiState()
    )

    fun onEvent(event: WalletsUiEvent) {
        when (event) {
            is WalletsUiEvent.SelectTypeFilter -> typeFilter.value = event.type
            is WalletsUiEvent.SelectCurrency -> currencyFilter.value = event.currencyIso
            is WalletsUiEvent.SearchQueryChanged ->
                searchQuery.value = event.query.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
            is WalletsUiEvent.SaveWallet -> saveWallet(event)
            is WalletsUiEvent.DeleteWallet -> {
                viewModelScope.launch {
                    repository.deleteWallet(event.walletId)
                    _effects.tryEmit(WalletsUiEffect.WalletDeleted)
                }
            }
            is WalletsUiEvent.SaveTransfer -> saveTransfer(event)
            is WalletsUiEvent.DeleteTransfer -> {
                viewModelScope.launch {
                    repository.deleteTransfer(event.transferId)
                    _effects.tryEmit(WalletsUiEffect.TransferDeleted)
                }
            }
        }
    }

    private fun saveWallet(event: WalletsUiEvent.SaveWallet) {
        val safeName = event.name.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
        if (safeName.isBlank() || event.iconUri.isBlank() || event.iconHash.isBlank()) {
            _effects.tryEmit(WalletsUiEffect.ValidationRequired)
            return
        }

        val otherWallets = uiState.value.wallets
            .map { it.wallet }
            .filter { it.id != event.id }

        if (otherWallets.any { it.name.trim().equals(safeName, ignoreCase = true) }) {
            _effects.tryEmit(WalletsUiEffect.DuplicateWalletName)
            return
        }
        if (otherWallets.any {
                (event.iconHash.isNotBlank() && it.iconHash == event.iconHash) ||
                    (event.iconUri.isNotBlank() && it.iconUri == event.iconUri)
            }
        ) {
            _effects.tryEmit(WalletsUiEffect.DuplicateWalletIcon)
            return
        }
        if (otherWallets.any { it.colorHex == event.colorHex }) {
            _effects.tryEmit(WalletsUiEffect.DuplicateWalletColor)
            return
        }

        val safePlatform = event.platformName.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
        val safeNotes = event.notes.trim().take(InputLimits.MAX_NOTES_LENGTH)
        val existingCreatedAt = uiState.value.walletsById[event.id]?.wallet?.createdAt
            ?: System.currentTimeMillis()
        val safeBalances = event.initialBalancesE4ByCurrency.entries
            .mapNotNull { (iso, value) ->
                val cleanIso = iso.trim().uppercase()
                if (cleanIso.isBlank()) null else cleanIso to value.coerceAtLeast(0L)
            }
            .toMap()

        viewModelScope.launch {
            repository.saveWallet(
                wallet = WalletEntity(
                    id = event.id,
                    name = safeName,
                    walletType = event.walletType,
                    platformName = safePlatform,
                    colorHex = event.colorHex,
                    iconKey = event.iconKey,
                    iconUri = event.iconUri,
                    iconHash = event.iconHash,
                    notes = safeNotes,
                    createdAt = existingCreatedAt
                ),
                initialBalancesE4ByCurrency = safeBalances
            )
            _effects.tryEmit(WalletsUiEffect.WalletSaved)
        }
    }

    private fun saveTransfer(event: WalletsUiEvent.SaveTransfer) {
        val sourceWalletInfo = uiState.value.walletsById[event.walletId]
        if (sourceWalletInfo == null) {
            _effects.tryEmit(WalletsUiEffect.ValidationRequired)
            return
        }
        if (event.amountE4 <= 0L) {
            _effects.tryEmit(WalletsUiEffect.ValidationPositiveAmount)
            return
        }

        val targetIso = event.currencyIso.trim().uppercase()
            .ifBlank { uiState.value.preferences.primaryCurrencyIso.trim().uppercase() }
        val resolvedExchangeTargetIso = event.targetCurrencyIso.trim().uppercase()
        val sourceBalance = sourceWalletInfo.balanceE4For(targetIso)
        val destWallet = event.destinationWalletId?.let { uiState.value.walletsById[it]?.wallet }

        if (event.movementType == WalletMovementType.TRANSFER) {
            if (destWallet == null || destWallet.id == event.walletId) {
                _effects.tryEmit(WalletsUiEffect.ValidationDifferentWallet)
                return
            }
        }
        if (event.movementType == WalletMovementType.EXCHANGE) {
            if (resolvedExchangeTargetIso.isBlank() || resolvedExchangeTargetIso.equals(targetIso, ignoreCase = true)) {
                _effects.tryEmit(WalletsUiEffect.ValidationSameCurrency)
                return
            }
            if (event.targetAmountE4 <= 0L || event.exchangeRate <= 0.0) {
                _effects.tryEmit(WalletsUiEffect.ValidationPositiveExchangeRate)
                return
            }
        }
        if (event.movementType != WalletMovementType.RECEIVE &&
            event.amountE4 > sourceBalance.coerceAtLeast(0L)
        ) {
            _effects.tryEmit(WalletsUiEffect.ValidationInsufficientBalance)
            return
        }

        val safePlatform = event.platformName.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
        val safeCounterparty = event.counterpartyName.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
        if (event.movementType == WalletMovementType.SEND &&
            safePlatform.isBlank() &&
            safeCounterparty.isBlank()
        ) {
            _effects.tryEmit(WalletsUiEffect.ValidationRequired)
            return
        }

        val resolvedDestId = when (event.movementType) {
            WalletMovementType.TRANSFER -> event.destinationWalletId
            WalletMovementType.EXCHANGE -> event.destinationWalletId?.takeIf { it != event.walletId }
            else -> null
        }
        val includesBankOrDigital = sourceWalletInfo.wallet.walletType != WalletType.CASH ||
            (resolvedDestId != null && destWallet != null && destWallet.walletType != WalletType.CASH)
        val safeTransactionRefId = if (includesBankOrDigital) {
            event.transactionReferenceId.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
        } else {
            ""
        }

        viewModelScope.launch {
            repository.saveTransfer(
                WalletTransferEntity(
                    walletId = event.walletId,
                    destinationWalletId = resolvedDestId,
                    movementType = event.movementType,
                    amountE4 = event.amountE4,
                    currencyIso = targetIso,
                    targetCurrencyIso = if (event.movementType == WalletMovementType.EXCHANGE) {
                        resolvedExchangeTargetIso
                    } else {
                        ""
                    },
                    targetAmountE4 = if (event.movementType == WalletMovementType.EXCHANGE) {
                        event.targetAmountE4
                    } else {
                        0L
                    },
                    exchangeRate = if (event.movementType == WalletMovementType.EXCHANGE) {
                        event.exchangeRate
                    } else {
                        0.0
                    },
                    platformName = safePlatform,
                    counterpartyName = if (event.movementType == WalletMovementType.EXCHANGE) "" else safeCounterparty,
                    transactionReferenceId = safeTransactionRefId,
                    dateEpochMillis = event.dateEpochMillis,
                    notes = event.notes.trim().take(InputLimits.MAX_NOTES_LENGTH)
                )
            )
            _effects.tryEmit(WalletsUiEffect.TransferSaved)
        }
    }
}
