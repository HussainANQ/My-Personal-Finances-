package com.example.core.data.repository

import com.example.core.data.local.dao.CategoryDao
import com.example.core.data.local.dao.CategoryTotalTuple
import com.example.core.data.local.dao.DebtDao
import com.example.core.data.local.dao.ExpenseDao
import com.example.core.data.local.dao.IncomeDao
import com.example.core.data.local.dao.SubcategoryDao
import com.example.core.data.local.dao.WalletDao
import com.example.core.data.local.entity.CategoryEntity
import com.example.core.data.local.entity.CategoryType
import com.example.core.data.local.entity.CategoryWithSubcategories
import com.example.core.data.local.entity.DebtEntity
import com.example.core.data.local.entity.DebtType
import com.example.core.data.local.entity.DebtWithInstallments
import com.example.core.data.local.entity.ExpenseEntity
import com.example.core.data.local.entity.IncomeEntity
import com.example.core.data.local.entity.SubcategoryEntity
import com.example.core.data.local.entity.WalletBalanceEntity
import com.example.core.data.local.entity.WalletEntity
import com.example.core.data.local.entity.WalletMovementType
import com.example.core.data.local.entity.WalletTransferEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Offline-first [FinanceRepository] implementation backed by Room DAOs.
 */
@Singleton
class OfflineFirstFinanceRepository @Inject constructor(
    private val incomeDao: IncomeDao,
    private val expenseDao: ExpenseDao,
    private val debtDao: DebtDao,
    private val categoryDao: CategoryDao,
    private val subcategoryDao: SubcategoryDao,
    private val walletDao: WalletDao
) : FinanceRepository {

    private val seedMutex = Mutex()

    private data class LedgerFlowSnapshot(
        val incomes: List<IncomeEntity>,
        val activeExpenses: List<ExpenseEntity>,
        val trashedExpenses: List<ExpenseEntity>,
        val debtsWithInstallments: List<DebtWithInstallments>
    )

    private data class WalletFlowSnapshot(
        val wallets: List<WalletEntity>,
        val walletBalances: List<WalletBalanceEntity>,
        val transfers: List<WalletTransferEntity>
    )

    override fun observeDashboardSummary(
        monthStartMillis: Long,
        monthEndMillis: Long,
        primaryCurrencyIso: String
    ): Flow<DashboardSummary> {
        val ledgerFlow = combine(
            incomeDao.observeAllIncomes(),
            expenseDao.observeAllActiveExpenses(),
            expenseDao.observeTrashedExpenses(),
            debtDao.observeAllDebtsWithInstallments()
        ) { incomes, activeExpenses, trashedExpenses, debtsWithInstallments ->
            LedgerFlowSnapshot(incomes, activeExpenses, trashedExpenses, debtsWithInstallments)
        }

        val walletFlow = combine(
            walletDao.observeAllWallets(),
            walletDao.observeAllWalletBalances(),
            walletDao.observeAllTransfers()
        ) { wallets, walletBalances, transfers ->
            WalletFlowSnapshot(wallets, walletBalances, transfers)
        }

        return combine(
            ledgerFlow,
            walletFlow,
            observeCategoriesWithSubcategories()
        ) { ledger, walletData, categoriesWithSub ->
            val incomes = ledger.incomes
            val activeExpenses = ledger.activeExpenses
            val trashedExpenses = ledger.trashedExpenses
            val debtsWithInstallments = ledger.debtsWithInstallments
            val wallets = walletData.wallets
            val walletBalances = walletData.walletBalances
            val transfers = walletData.transfers

            val categoriesById = categoriesWithSub.associate { it.category.id to it.category }
            val subcategoriesById = categoriesWithSub
                .flatMap { it.subcategories }
                .associateBy { it.id }

            val activeCurrencyUpper = primaryCurrencyIso.uppercase()

            val usedCurrencies = (
                listOf(activeCurrencyUpper) +
                    incomes.map { it.currencyIso.uppercase() } +
                    activeExpenses.map { it.currencyIso.uppercase() } +
                    debtsWithInstallments.map { it.debt.currencyIso.uppercase() } +
                    walletBalances.map { it.currencyIso.uppercase() } +
                    transfers.map { it.currencyIso.uppercase() } +
                    transfers.map { it.targetCurrencyIso.uppercase() }
                ).filter { it.isNotBlank() }.distinct()

            val walletsWithBalance = WalletBalanceCalculator.calculateAllWalletsWithBalances(
                wallets = wallets,
                walletBalances = walletBalances,
                incomes = incomes,
                activeExpenses = activeExpenses,
                transfers = transfers,
                configuredCurrencies = usedCurrencies
            )

            fun summarizeCurrency(iso: String): CurrencyPeriodSummary {
                val cIncomes = incomes.filter { it.currencyIso.equals(iso, ignoreCase = true) }
                val cExpenses = activeExpenses.filter { it.currencyIso.equals(iso, ignoreCase = true) }
                val cDebts = debtsWithInstallments
                    .map { it.debt }
                    .filter { it.currencyIso.equals(iso, ignoreCase = true) }
                val cWalletInitial = walletBalances
                    .filter { it.currencyIso.equals(iso, ignoreCase = true) }
                    .sumOf { it.initialBalanceE4 }
                val cTransfers = transfers.filter { it.currencyIso.equals(iso, ignoreCase = true) }

                val cTotalIncome = cIncomes.sumOf { it.amountE4 }
                val cTotalExpenses = cExpenses.sumOf { it.amountE4 }
                val cPeriodIncome = cIncomes
                    .filter { it.dateEpochMillis in monthStartMillis..monthEndMillis }
                    .sumOf { it.amountE4 }
                val cPeriodExpenses = cExpenses
                    .filter { it.dateEpochMillis in monthStartMillis..monthEndMillis }
                    .sumOf { it.amountE4 }
                val cPeriodCashFlow = cPeriodIncome - cPeriodExpenses
                val cDebtsOwed = cDebts
                    .filter { it.type == DebtType.DEBT_OWED && !it.isSettled }
                    .sumOf { it.remainingAmountE4 }
                val cLoansReceivable = cDebts
                    .filter { it.type == DebtType.LOAN_RECEIVABLE && !it.isSettled }
                    .sumOf { it.remainingAmountE4 }

                val cWalletReceive = cTransfers
                    .filter { it.movementType == WalletMovementType.RECEIVE }
                    .sumOf { it.amountE4 }
                val cWalletSend = cTransfers
                    .filter { it.movementType == WalletMovementType.SEND }
                    .sumOf { it.amountE4 }
                val cExchangeOut = cTransfers
                    .filter { it.movementType == WalletMovementType.EXCHANGE }
                    .sumOf { it.amountE4 }
                val cExchangeIn = transfers
                    .filter {
                        it.movementType == WalletMovementType.EXCHANGE &&
                            it.targetCurrencyIso.equals(iso, ignoreCase = true)
                    }
                    .sumOf { it.targetAmountE4 }

                val availableCash = (cTotalIncome + cWalletInitial + cWalletReceive + cExchangeIn) -
                    (cTotalExpenses + cWalletSend + cExchangeOut)
                val cNetWorth = availableCash + cLoansReceivable - cDebtsOwed
                val denom = maxOf(cTotalIncome + cWalletInitial + cWalletReceive + cExchangeIn, cPeriodIncome)
                val cDti = if (denom > 0L) (cDebtsOwed.toDouble() / denom.toDouble()).coerceAtLeast(0.0) else 0.0

                return CurrencyPeriodSummary(
                    currencyIso = iso,
                    totalIncomeE4 = cTotalIncome,
                    totalExpensesE4 = cTotalExpenses,
                    periodIncomeE4 = cPeriodIncome,
                    periodExpensesE4 = cPeriodExpenses,
                    periodCashFlowE4 = cPeriodCashFlow,
                    totalDebtsOwedE4 = cDebtsOwed,
                    totalLoansReceivableE4 = cLoansReceivable,
                    netWorthE4 = cNetWorth,
                    debtToIncomeRatio = cDti
                )
            }

            val currencySummaries = usedCurrencies.associateWith { summarizeCurrency(it) }
            val activeSummary = currencySummaries[activeCurrencyUpper] ?: CurrencyPeriodSummary(activeCurrencyUpper)

            val secondaryBalancesE4 = usedCurrencies
                .filter { it != activeCurrencyUpper }
                .associateWith { iso -> currencySummaries[iso]?.netWorthE4 ?: 0L }

            val periodExpensesForActive = activeExpenses.filter {
                it.currencyIso.equals(activeCurrencyUpper, ignoreCase = true) &&
                    it.dateEpochMillis in monthStartMillis..monthEndMillis
            }

            val topCategories = if (activeSummary.periodExpensesE4 > 0L) {
                periodExpensesForActive
                    .groupBy { it.categoryId }
                    .mapNotNull { (catId, list) ->
                        val cat = categoriesById[catId] ?: return@mapNotNull null
                        val catSum = list.sumOf { it.amountE4 }
                        CategorySpendBreakdown(
                            category = cat,
                            amountE4 = catSum,
                            shareFraction = (catSum.toDouble() / activeSummary.periodExpensesE4.toDouble())
                                .toFloat().coerceIn(0f, 1f)
                        )
                    }
                    .sortedByDescending { it.amountE4 }
                    .take(4)
            } else {
                emptyList()
            }

            DashboardSummary(
                primaryCurrencyIso = activeCurrencyUpper,
                totalIncomeE4 = activeSummary.totalIncomeE4,
                totalExpensesE4 = activeSummary.totalExpensesE4,
                monthlyIncomeE4 = activeSummary.periodIncomeE4,
                monthlyExpensesE4 = activeSummary.periodExpensesE4,
                monthlyCashFlowE4 = activeSummary.periodCashFlowE4,
                totalDebtsOwedE4 = activeSummary.totalDebtsOwedE4,
                totalLoansReceivableE4 = activeSummary.totalLoansReceivableE4,
                netWorthE4 = activeSummary.netWorthE4,
                debtToIncomeRatio = activeSummary.debtToIncomeRatio,
                totalWalletBalancesE4 = walletsWithBalance.sumOf { it.balanceE4For(activeCurrencyUpper) },
                walletsCount = wallets.size,
                secondaryCurrencyBalancesE4 = secondaryBalancesE4,
                availableCurrencyIsos = usedCurrencies,
                currencySummaries = currencySummaries,
                topExpenseCategories = topCategories,
                recentIncomes = incomes.take(4),
                recentExpenses = activeExpenses.take(5),
                categoriesById = categoriesById,
                subcategoriesById = subcategoriesById,
                trashedExpensesCount = trashedExpenses.size
            )
        }
    }

    override fun observeCategories(): Flow<List<CategoryEntity>> =
        categoryDao.observeAllCategories().onStart {
            ensureDefaultCategoriesSeeded()
        }

    override fun observeCategoriesWithSubcategories(): Flow<List<CategoryWithSubcategories>> =
        categoryDao.observeCategoriesWithSubcategories().onStart {
            ensureDefaultCategoriesSeeded()
        }

    override suspend fun ensureDefaultCategoriesSeeded() {
        seedMutex.withLock {
            if (categoryDao.getCategoryCount() == 0) {
                val seeds = defaultCategorySeeds()
                val insertedIds = categoryDao.insertAll(seeds.map { it.category })
                val subcategoriesToInsert = mutableListOf<SubcategoryEntity>()
                seeds.forEachIndexed { index, seed ->
                    val parentId = insertedIds.getOrNull(index)?.takeIf { it > 0L } ?: return@forEachIndexed
                    seed.defaultSubcategories.forEach { (en, ar) ->
                        subcategoriesToInsert.add(
                            SubcategoryEntity(
                                categoryId = parentId,
                                nameEn = en,
                                nameAr = ar
                            )
                        )
                    }
                }
                if (subcategoriesToInsert.isNotEmpty()) {
                    subcategoryDao.insertAll(subcategoriesToInsert)
                }
            }
        }
    }

    override suspend fun saveCategory(category: CategoryEntity): Long =
        categoryDao.upsertCategory(category)

    override suspend fun deleteCategory(categoryId: Long) =
        categoryDao.deleteCategorySafely(categoryId)

    override suspend fun saveSubcategory(subcategory: SubcategoryEntity): Long =
        subcategoryDao.upsertSubcategory(subcategory)

    override suspend fun deleteSubcategory(subcategoryId: Long) =
        subcategoryDao.deleteSubcategorySafely(subcategoryId)

    override fun observeAllIncomes(): Flow<List<IncomeEntity>> = incomeDao.observeAllIncomes()

    override fun observeIncomesInRange(startMillis: Long, endMillis: Long): Flow<List<IncomeEntity>> =
        incomeDao.observeIncomesInRange(startMillis, endMillis)

    override fun observeIncomesByRecurrence(isRecurring: Boolean): Flow<List<IncomeEntity>> =
        incomeDao.observeIncomesByRecurrence(isRecurring)

    override fun observeDistinctIncomeSources(): Flow<List<String>> =
        incomeDao.observeDistinctSources()

    override suspend fun saveIncome(income: IncomeEntity): Long = incomeDao.upsertIncome(income)

    override suspend fun deleteIncome(incomeId: Long) = incomeDao.deleteIncomeById(incomeId)

    override fun observeActiveExpenses(
        searchQuery: String,
        categoryId: Long?
    ): Flow<List<ExpenseEntity>> = expenseDao.observeActiveExpenses(searchQuery, categoryId)

    override fun observeTrashedExpenses(): Flow<List<ExpenseEntity>> =
        expenseDao.observeTrashedExpenses()

    override fun observeTopCategories(): Flow<List<CategoryTotalTuple>> =
        expenseDao.observeTopCategories()

    override suspend fun saveExpense(expense: ExpenseEntity): Long = expenseDao.upsertExpense(expense)

    override suspend fun softDeleteExpense(expenseId: Long) =
        expenseDao.softDeleteExpense(expenseId = expenseId, deletedAt = System.currentTimeMillis())

    override suspend fun restoreExpense(expenseId: Long) =
        expenseDao.restoreExpense(expenseId)

    override suspend fun hardDeleteExpense(expenseId: Long) =
        expenseDao.hardDeleteExpense(expenseId)

    override suspend fun purgeTrash() = expenseDao.purgeAllTrashedExpenses()

    override fun observeAllDebtsWithInstallments(): Flow<List<DebtWithInstallments>> =
        debtDao.observeAllDebtsWithInstallments()

    override suspend fun saveDebt(debt: DebtEntity): Long = debtDao.upsertDebt(debt)

    override suspend fun recordInstallment(
        debtId: Long,
        paymentAmountE4: Long,
        paidAtEpochMillis: Long,
        note: String
    ) = debtDao.recordInstallmentTransaction(
        debtId = debtId,
        paymentAmountE4 = paymentAmountE4,
        paidAtEpochMillis = paidAtEpochMillis,
        note = note
    )

    override suspend fun deleteDebt(debtId: Long) = debtDao.deleteDebtById(debtId)

    override fun observeAllWallets(): Flow<List<WalletEntity>> = walletDao.observeAllWallets()

    override fun observeAllWalletBalances(): Flow<List<WalletBalanceEntity>> =
        walletDao.observeAllWalletBalances()

    override fun observeAllTransfers(): Flow<List<WalletTransferEntity>> = walletDao.observeAllTransfers()

    override suspend fun saveWallet(
        wallet: WalletEntity,
        initialBalancesE4ByCurrency: Map<String, Long>
    ): Long = walletDao.upsertWalletWithBalances(wallet, initialBalancesE4ByCurrency)

    override suspend fun deleteWallet(walletId: Long) = walletDao.deleteWalletSafely(walletId)

    override suspend fun saveTransfer(transfer: WalletTransferEntity): Long =
        walletDao.upsertTransfer(transfer)

    override suspend fun deleteTransfer(transferId: Long) = walletDao.deleteTransferById(transferId)

    private data class DefaultCategorySeed(
        val category: CategoryEntity,
        val defaultSubcategories: List<Pair<String, String>>
    )

    private fun defaultCategorySeeds(): List<DefaultCategorySeed> = listOf(
        // Expense Categories (unique name, unique icon, unique color)
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Food & Dining", nameAr = "طعام ومقاهي", iconKey = "restaurant", colorHex = 0xFFF43F5E, type = CategoryType.EXPENSE, isDefault = true),
            listOf("Groceries" to "بقالة", "Restaurants" to "مطاعم", "Coffee" to "قهوة")
        ),
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Housing", nameAr = "سكن وإيجار", iconKey = "home", colorHex = 0xFF3B82F6, type = CategoryType.EXPENSE, isDefault = true),
            listOf("Rent" to "إيجار", "Maintenance" to "صيانة")
        ),
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Transport", nameAr = "مواصلات", iconKey = "directions_car", colorHex = 0xFFF59E0B, type = CategoryType.EXPENSE, isDefault = true),
            listOf("Fuel" to "وقود", "Ride-Hailing" to "تطبيقات التوصيل")
        ),
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Utilities", nameAr = "فواتير وخدمات", iconKey = "bolt", colorHex = 0xFF8B5CF6, type = CategoryType.EXPENSE, isDefault = true),
            listOf("Electricity" to "كهرباء", "Internet & Phone" to "إنترنت واتصالات")
        ),
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Health", nameAr = "صحة وعلاج", iconKey = "favorite", colorHex = 0xFFEF4444, type = CategoryType.EXPENSE, isDefault = true),
            listOf("Pharmacy" to "صيدلية", "Clinic" to "عيادة")
        ),
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Shopping", nameAr = "تسوق", iconKey = "shopping_bag", colorHex = 0xFFEC4899, type = CategoryType.EXPENSE, isDefault = true),
            listOf("Clothing" to "ملابس", "Electronics" to "إلكترونيات")
        ),
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Leisure", nameAr = "ترفيه", iconKey = "movie", colorHex = 0xFF06B6D4, type = CategoryType.EXPENSE, isDefault = true),
            listOf("Travel" to "سفر", "Subscriptions" to "اشتراكات")
        ),
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Other Expenses", nameAr = "مصروفات أخرى", iconKey = "more_horiz", colorHex = 0xFF64748B, type = CategoryType.EXPENSE, isDefault = true),
            listOf("Miscellaneous" to "متفرقات")
        ),
        // Income Categories (unique name, unique icon, unique color)
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Salary", nameAr = "راتب", iconKey = "payments", colorHex = 0xFF10B981, type = CategoryType.INCOME, isDefault = true),
            listOf("Base Salary" to "الراتب الأساسي", "Bonus" to "مكافأة")
        ),
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Freelance", nameAr = "عمل حر", iconKey = "laptop_mac", colorHex = 0xFF0EA5E9, type = CategoryType.INCOME, isDefault = true),
            listOf("Consulting" to "استشارات", "Projects" to "مشاريع")
        ),
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Business", nameAr = "تجارة وأعمال", iconKey = "storefront", colorHex = 0xFFF97316, type = CategoryType.INCOME, isDefault = true),
            listOf("Sales" to "مبيعات", "Services" to "خدمات")
        ),
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Investments", nameAr = "استثمارات", iconKey = "trending_up", colorHex = 0xFF6366F1, type = CategoryType.INCOME, isDefault = true),
            listOf("Dividends" to "أرباح أسهم", "Real Estate" to "عقار")
        ),
        DefaultCategorySeed(
            CategoryEntity(nameEn = "Gifts & Grants", nameAr = "هدايا ومكافآت", iconKey = "card_giftcard", colorHex = 0xFFA855F7, type = CategoryType.INCOME, isDefault = true),
            listOf("Gift" to "هدية", "Refund" to "استرداد")
        )
    )
}
