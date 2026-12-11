package com.example.core.data.repository

import com.example.core.data.local.dao.CategoryTotalTuple
import com.example.core.data.local.entity.CategoryEntity
import com.example.core.data.local.entity.CategoryWithSubcategories
import com.example.core.data.local.entity.DebtEntity
import com.example.core.data.local.entity.DebtWithInstallments
import com.example.core.data.local.entity.ExpenseEntity
import com.example.core.data.local.entity.IncomeEntity
import com.example.core.data.local.entity.SubcategoryEntity
import com.example.core.data.local.entity.WalletBalanceEntity
import com.example.core.data.local.entity.WalletEntity
import com.example.core.data.local.entity.WalletTransferEntity
import kotlinx.coroutines.flow.Flow

/**
 * Per-currency financial snapshot for a specific reporting period.
 */
data class CurrencyPeriodSummary(
    val currencyIso: String,
    val totalIncome: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val periodIncome: Double = 0.0,
    val periodExpenses: Double = 0.0,
    val periodCashFlow: Double = 0.0,
    val totalDebtsOwed: Double = 0.0,
    val totalLoansReceivable: Double = 0.0,
    val netWorth: Double = 0.0,
    val debtToIncomeRatio: Double = 0.0
)

/**
 * Aggregated domain model representing the real-time Dashboard financial overview.
 */
data class DashboardSummary(
    val primaryCurrencyIso: String = "SAR",
    val totalIncome: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val monthlyCashFlow: Double = 0.0,
    val totalDebtsOwed: Double = 0.0,
    val totalLoansReceivable: Double = 0.0,
    val netWorth: Double = 0.0,
    val debtToIncomeRatio: Double = 0.0,
    val totalWalletBalances: Double = 0.0,
    val walletsCount: Int = 0,
    val secondaryCurrencyBalances: Map<String, Double> = emptyMap(),
    val availableCurrencyIsos: List<String> = emptyList(),
    val currencySummaries: Map<String, CurrencyPeriodSummary> = emptyMap(),
    val topExpenseCategories: List<CategorySpendBreakdown> = emptyList(),
    val recentIncomes: List<IncomeEntity> = emptyList(),
    val recentExpenses: List<ExpenseEntity> = emptyList(),
    val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
    val subcategoriesById: Map<Long, SubcategoryEntity> = emptyMap(),
    val trashedExpensesCount: Int = 0
)

data class CategorySpendBreakdown(
    val category: CategoryEntity,
    val amount: Double,
    val shareFraction: Float
)

/**
 * Repository contract abstracting all offline-first financial read/write operations from ViewModels.
 */
interface FinanceRepository {

    fun observeDashboardSummary(
        monthStartMillis: Long,
        monthEndMillis: Long,
        primaryCurrencyIso: String
    ): Flow<DashboardSummary>

    // Category & Subcategory CRUD operations
    fun observeCategories(): Flow<List<CategoryEntity>>
    fun observeCategoriesWithSubcategories(): Flow<List<CategoryWithSubcategories>>
    suspend fun ensureDefaultCategoriesSeeded()
    suspend fun saveCategory(category: CategoryEntity): Long
    suspend fun deleteCategory(categoryId: Long)
    suspend fun saveSubcategory(subcategory: SubcategoryEntity): Long
    suspend fun deleteSubcategory(subcategoryId: Long)

    // Income operations
    fun observeAllIncomes(): Flow<List<IncomeEntity>>
    fun observeIncomesInRange(startMillis: Long, endMillis: Long): Flow<List<IncomeEntity>>
    fun observeIncomesByRecurrence(isRecurring: Boolean): Flow<List<IncomeEntity>>
    fun observeDistinctIncomeSources(): Flow<List<String>>
    suspend fun saveIncome(income: IncomeEntity): Long
    suspend fun deleteIncome(incomeId: Long)

    // Expense operations
    fun observeActiveExpenses(searchQuery: String, categoryId: Long?): Flow<List<ExpenseEntity>>
    fun observeTrashedExpenses(): Flow<List<ExpenseEntity>>
    fun observeTopCategories(): Flow<List<CategoryTotalTuple>>
    suspend fun saveExpense(expense: ExpenseEntity): Long
    suspend fun softDeleteExpense(expenseId: Long)
    suspend fun restoreExpense(expenseId: Long)
    suspend fun hardDeleteExpense(expenseId: Long)
    suspend fun purgeTrash()

    // Debt & Loan operations
    fun observeAllDebtsWithInstallments(): Flow<List<DebtWithInstallments>>
    suspend fun saveDebt(debt: DebtEntity): Long
    suspend fun recordInstallment(
        debtId: Long,
        paymentAmount: Double,
        paidAtEpochMillis: Long,
        note: String
    )
    suspend fun deleteDebt(debtId: Long)

    // Wallet & Transfer operations
    fun observeAllWallets(): Flow<List<WalletEntity>>
    fun observeAllWalletBalances(): Flow<List<WalletBalanceEntity>>
    fun observeAllTransfers(): Flow<List<WalletTransferEntity>>
    suspend fun saveWallet(
        wallet: WalletEntity,
        initialBalancesByCurrency: Map<String, Double>
    ): Long
    suspend fun deleteWallet(walletId: Long)
    suspend fun saveTransfer(transfer: WalletTransferEntity): Long
    suspend fun deleteTransfer(transferId: Long)
}
