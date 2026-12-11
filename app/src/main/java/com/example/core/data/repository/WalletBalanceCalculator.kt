package com.example.core.data.repository

import com.example.core.data.local.entity.ExpenseEntity
import com.example.core.data.local.entity.IncomeEntity
import com.example.core.data.local.entity.WalletBalanceEntity
import com.example.core.data.local.entity.WalletEntity
import com.example.core.data.local.entity.WalletMovementType
import com.example.core.data.local.entity.WalletTransferEntity

/**
 * Derived read model combining a persisted [WalletEntity] with live calculated balances
 * across every currency (primary and all secondary currencies).
 */
data class WalletWithBalance(
    val wallet: WalletEntity,
    val initialBalancesByCurrency: Map<String, Double>,
    val balancesByCurrency: Map<String, Double>,
    val totalInByCurrency: Map<String, Double>,
    val totalOutByCurrency: Map<String, Double>
) {
    fun balanceFor(currencyIso: String): Double =
        balancesByCurrency[currencyIso.trim().uppercase()] ?: 0.0

    fun initialBalanceFor(currencyIso: String): Double =
        initialBalancesByCurrency[currencyIso.trim().uppercase()] ?: 0.0
}

/**
 * Pure calculation helper ensuring consistent multi-currency wallet & cash balance math
 * across Repository, Ledger, Wallets, and unit tests.
 */
object WalletBalanceCalculator {

    fun calculateWalletWithBalance(
        wallet: WalletEntity,
        walletBalances: List<WalletBalanceEntity>,
        incomes: List<IncomeEntity>,
        activeExpenses: List<ExpenseEntity>,
        transfers: List<WalletTransferEntity>,
        configuredCurrencies: List<String> = emptyList()
    ): WalletWithBalance {
        val ownInitial = walletBalances
            .filter { it.walletId == wallet.id }
            .associate { it.currencyIso.trim().uppercase() to it.initialBalance }

        val walletIncomes = incomes.filter { it.walletId == wallet.id }
        val walletExpenses = activeExpenses.filter { it.walletId == wallet.id }
        val receivedOrInTransfers = transfers.filter {
            (it.movementType == WalletMovementType.RECEIVE && it.walletId == wallet.id) ||
                (it.movementType == WalletMovementType.TRANSFER && it.destinationWalletId == wallet.id) ||
                (it.movementType == WalletMovementType.EXCHANGE &&
                    (it.destinationWalletId ?: it.walletId) == wallet.id &&
                    it.targetCurrencyIso.isNotBlank())
        }
        val sentOrOutTransfers = transfers.filter {
            (it.movementType == WalletMovementType.SEND && it.walletId == wallet.id) ||
                (it.movementType == WalletMovementType.TRANSFER && it.walletId == wallet.id) ||
                (it.movementType == WalletMovementType.EXCHANGE && it.walletId == wallet.id)
        }

        val allCurrencyIsos = (
            configuredCurrencies.map { it.trim().uppercase() } +
                ownInitial.keys +
                walletIncomes.map { it.currencyIso.trim().uppercase() } +
                walletExpenses.map { it.currencyIso.trim().uppercase() } +
                receivedOrInTransfers.map {
                    if (it.movementType == WalletMovementType.EXCHANGE) {
                        it.targetCurrencyIso.trim().uppercase()
                    } else {
                        it.currencyIso.trim().uppercase()
                    }
                } +
                sentOrOutTransfers.map { it.currencyIso.trim().uppercase() }
            ).filter { it.isNotBlank() }.distinct()

        val initialMap = mutableMapOf<String, Double>()
        val inMap = mutableMapOf<String, Double>()
        val outMap = mutableMapOf<String, Double>()
        val balanceMap = mutableMapOf<String, Double>()

        allCurrencyIsos.forEach { iso ->
            val initVal = ownInitial[iso] ?: 0.0
            val incVal = walletIncomes
                .filter { it.currencyIso.equals(iso, ignoreCase = true) }
                .sumOf { it.amount }
            val trInVal = receivedOrInTransfers.sumOf { tr ->
                when (tr.movementType) {
                    WalletMovementType.EXCHANGE ->
                        if (tr.targetCurrencyIso.equals(iso, ignoreCase = true)) tr.targetAmount else 0.0
                    else ->
                        if (tr.currencyIso.equals(iso, ignoreCase = true)) tr.amount else 0.0
                }
            }
            val expVal = walletExpenses
                .filter { it.currencyIso.equals(iso, ignoreCase = true) }
                .sumOf { it.amount }
            val trOutVal = sentOrOutTransfers
                .filter { it.currencyIso.equals(iso, ignoreCase = true) }
                .sumOf { it.amount }

            val totalIn = incVal + trInVal
            val totalOut = expVal + trOutVal
            initialMap[iso] = initVal
            inMap[iso] = totalIn
            outMap[iso] = totalOut
            balanceMap[iso] = initVal + totalIn - totalOut
        }

        return WalletWithBalance(
            wallet = wallet,
            initialBalancesByCurrency = initialMap,
            balancesByCurrency = balanceMap,
            totalInByCurrency = inMap,
            totalOutByCurrency = outMap
        )
    }

    fun calculateAllWalletsWithBalances(
        wallets: List<WalletEntity>,
        walletBalances: List<WalletBalanceEntity>,
        incomes: List<IncomeEntity>,
        activeExpenses: List<ExpenseEntity>,
        transfers: List<WalletTransferEntity>,
        configuredCurrencies: List<String> = emptyList()
    ): List<WalletWithBalance> = wallets.map { wallet ->
        calculateWalletWithBalance(
            wallet = wallet,
            walletBalances = walletBalances,
            incomes = incomes,
            activeExpenses = activeExpenses,
            transfers = transfers,
            configuredCurrencies = configuredCurrencies
        )
    }

    /**
     * Computes net available cash per currency ISO across all wallets and ledger entries:
     * `sum(walletBalances.initialBalance) + sum(incomes) + sum(RECEIVE) + sum(EXCHANGE in)
     *  - sum(activeExpenses) - sum(SEND) - sum(EXCHANGE out)`.
     * Internal same-currency wallet-to-wallet [WalletMovementType.TRANSFER] entries net to 0.
     */
    fun calculateAvailableCashByCurrency(
        walletBalances: List<WalletBalanceEntity>,
        incomes: List<IncomeEntity>,
        activeExpenses: List<ExpenseEntity>,
        transfers: List<WalletTransferEntity>
    ): Map<String, Double> {
        val cashMap = mutableMapOf<String, Double>()
        incomes.forEach { income ->
            val iso = income.currencyIso.trim().uppercase()
            if (iso.isNotBlank()) cashMap[iso] = (cashMap[iso] ?: 0.0) + income.amount
        }
        activeExpenses.forEach { expense ->
            val iso = expense.currencyIso.trim().uppercase()
            if (iso.isNotBlank()) cashMap[iso] = (cashMap[iso] ?: 0.0) - expense.amount
        }
        walletBalances.forEach { bal ->
            val iso = bal.currencyIso.trim().uppercase()
            if (iso.isNotBlank()) cashMap[iso] = (cashMap[iso] ?: 0.0) + bal.initialBalance
        }
        transfers.forEach { transfer ->
            val iso = transfer.currencyIso.trim().uppercase()
            if (iso.isNotBlank()) {
                when (transfer.movementType) {
                    WalletMovementType.RECEIVE ->
                        cashMap[iso] = (cashMap[iso] ?: 0.0) + transfer.amount
                    WalletMovementType.SEND ->
                        cashMap[iso] = (cashMap[iso] ?: 0.0) - transfer.amount
                    WalletMovementType.TRANSFER -> Unit
                    WalletMovementType.EXCHANGE -> {
                        cashMap[iso] = (cashMap[iso] ?: 0.0) - transfer.amount
                        val targetIso = transfer.targetCurrencyIso.trim().uppercase()
                        if (targetIso.isNotBlank()) {
                            cashMap[targetIso] = (cashMap[targetIso] ?: 0.0) + transfer.targetAmount
                        }
                    }
                }
            }
        }
        return cashMap
    }
}
