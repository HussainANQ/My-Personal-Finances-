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
    val initialBalancesE4ByCurrency: Map<String, Long>,
    val balancesE4ByCurrency: Map<String, Long>,
    val totalInE4ByCurrency: Map<String, Long>,
    val totalOutE4ByCurrency: Map<String, Long>
) {
    fun balanceE4For(currencyIso: String): Long =
        balancesE4ByCurrency[currencyIso.trim().uppercase()] ?: 0L

    fun initialBalanceE4For(currencyIso: String): Long =
        initialBalancesE4ByCurrency[currencyIso.trim().uppercase()] ?: 0L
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
            .associate { it.currencyIso.trim().uppercase() to it.initialBalanceE4 }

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

        val initialMap = mutableMapOf<String, Long>()
        val inMap = mutableMapOf<String, Long>()
        val outMap = mutableMapOf<String, Long>()
        val balanceMap = mutableMapOf<String, Long>()

        allCurrencyIsos.forEach { iso ->
            val initVal = ownInitial[iso] ?: 0L
            val incVal = walletIncomes
                .filter { it.currencyIso.equals(iso, ignoreCase = true) }
                .sumOf { it.amountE4 }
            val trInVal = receivedOrInTransfers.sumOf { tr ->
                when (tr.movementType) {
                    WalletMovementType.EXCHANGE ->
                        if (tr.targetCurrencyIso.equals(iso, ignoreCase = true)) tr.targetAmountE4 else 0L
                    else ->
                        if (tr.currencyIso.equals(iso, ignoreCase = true)) tr.amountE4 else 0L
                }
            }
            val expVal = walletExpenses
                .filter { it.currencyIso.equals(iso, ignoreCase = true) }
                .sumOf { it.amountE4 }
            val trOutVal = sentOrOutTransfers
                .filter { it.currencyIso.equals(iso, ignoreCase = true) }
                .sumOf { it.amountE4 }

            val totalIn = incVal + trInVal
            val totalOut = expVal + trOutVal
            initialMap[iso] = initVal
            inMap[iso] = totalIn
            outMap[iso] = totalOut
            balanceMap[iso] = initVal + totalIn - totalOut
        }

        return WalletWithBalance(
            wallet = wallet,
            initialBalancesE4ByCurrency = initialMap,
            balancesE4ByCurrency = balanceMap,
            totalInE4ByCurrency = inMap,
            totalOutE4ByCurrency = outMap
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
     * `sum(walletBalances.initialBalanceE4) + sum(incomes) + sum(RECEIVE) + sum(EXCHANGE in)
     *  - sum(activeExpenses) - sum(SEND) - sum(EXCHANGE out)`.
     * Internal same-currency wallet-to-wallet [WalletMovementType.TRANSFER] entries net to 0.
     */
    fun calculateAvailableCashByCurrency(
        walletBalances: List<WalletBalanceEntity>,
        incomes: List<IncomeEntity>,
        activeExpenses: List<ExpenseEntity>,
        transfers: List<WalletTransferEntity>
    ): Map<String, Long> {
        val cashMap = mutableMapOf<String, Long>()
        incomes.forEach { income ->
            val iso = income.currencyIso.trim().uppercase()
            if (iso.isNotBlank()) cashMap[iso] = (cashMap[iso] ?: 0L) + income.amountE4
        }
        activeExpenses.forEach { expense ->
            val iso = expense.currencyIso.trim().uppercase()
            if (iso.isNotBlank()) cashMap[iso] = (cashMap[iso] ?: 0L) - expense.amountE4
        }
        walletBalances.forEach { bal ->
            val iso = bal.currencyIso.trim().uppercase()
            if (iso.isNotBlank()) cashMap[iso] = (cashMap[iso] ?: 0L) + bal.initialBalanceE4
        }
        transfers.forEach { transfer ->
            val iso = transfer.currencyIso.trim().uppercase()
            if (iso.isNotBlank()) {
                when (transfer.movementType) {
                    WalletMovementType.RECEIVE ->
                        cashMap[iso] = (cashMap[iso] ?: 0L) + transfer.amountE4
                    WalletMovementType.SEND ->
                        cashMap[iso] = (cashMap[iso] ?: 0L) - transfer.amountE4
                    WalletMovementType.TRANSFER -> Unit
                    WalletMovementType.EXCHANGE -> {
                        cashMap[iso] = (cashMap[iso] ?: 0L) - transfer.amountE4
                        val targetIso = transfer.targetCurrencyIso.trim().uppercase()
                        if (targetIso.isNotBlank()) {
                            cashMap[targetIso] = (cashMap[targetIso] ?: 0L) + transfer.targetAmountE4
                        }
                    }
                }
            }
        }
        return cashMap
    }
}
