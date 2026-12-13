package com.example

import com.example.core.data.local.dao.CategoryDao
import com.example.core.data.local.dao.CategoryTotalTuple
import com.example.core.data.local.dao.DebtDao
import com.example.core.data.local.dao.ExpenseDao
import com.example.core.data.local.dao.IncomeDao
import com.example.core.data.local.dao.SubcategoryDao
import com.example.core.data.local.dao.WalletDao
import com.example.core.data.local.entity.AppLanguage
import com.example.core.data.local.entity.CategoryEntity
import com.example.core.data.local.entity.CategoryType
import com.example.core.data.local.entity.CategoryWithSubcategories
import com.example.core.data.local.entity.DebtEntity
import com.example.core.data.local.entity.DebtInstallmentEntity
import com.example.core.data.local.entity.DebtType
import com.example.core.data.local.entity.DebtWithInstallments
import com.example.core.data.local.entity.DigitStyle
import com.example.core.data.local.entity.ExpenseEntity
import com.example.core.data.local.entity.FirstDayOfWeek
import com.example.core.data.local.entity.HorizontalPlacement
import com.example.core.data.local.entity.IncomeEntity
import com.example.core.data.local.entity.IncomeFrequency
import com.example.core.data.local.entity.SubcategoryEntity
import com.example.core.data.local.entity.TimePeriodFilter
import com.example.core.data.local.entity.WalletBalanceEntity
import com.example.core.data.local.entity.WalletEntity
import com.example.core.data.local.entity.WalletMovementType
import com.example.core.data.local.entity.WalletTransferEntity
import com.example.core.data.local.entity.WalletType
import com.example.core.data.preferences.UserPreferences
import com.example.core.data.repository.OfflineFirstFinanceRepository
import com.example.core.data.repository.WalletBalanceCalculator
import com.example.core.designsystem.SAUDI_RIYAL_UNICODE
import com.example.core.designsystem.WalletImageColorExtractor
import com.example.core.i18n.ArabicStrings
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocaleNumberFormatter
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.core.money.Money

class ExampleUnitTest {

    /** Converts a literal such as `12345.67` into exact internal units for assertions and fixtures. */
    private fun money(value: Double): Long = Money.parse(value.toString())!!
    @Test
    fun latinDigitsWithDotDecimalAndCommaSeparatorInArabicModeUsesNewSaudiRiyalSymbol() {
        val leftFormatted = LocaleNumberFormatter.formatCurrency(
            amountE4 = money(12345.67),
            currencyIso = "SAR",
            language = AppLanguage.ARABIC,
            digitStyle = DigitStyle.LATIN,
            currencySymbolPosition = HorizontalPlacement.LEFT
        )
        assertEquals("\u2066$SAUDI_RIYAL_UNICODE 12,345.67\u2069", leftFormatted)

        val rightFormatted = LocaleNumberFormatter.formatCurrency(
            amountE4 = money(12345.67),
            currencyIso = "SAR",
            language = AppLanguage.ARABIC,
            digitStyle = DigitStyle.LATIN,
            currencySymbolPosition = HorizontalPlacement.RIGHT
        )
        assertEquals("\u206612,345.67 $SAUDI_RIYAL_UNICODE\u2069", rightFormatted)
        assertEquals(SAUDI_RIYAL_UNICODE, CurrencyCatalog.findByIso("SAR").symbol)
    }

    @Test
    fun arabicIndicDigitsWhenToggledInArabicMode() {
        val formatted = LocaleNumberFormatter.formatCurrency(
            amountE4 = money(1234.5),
            currencyIso = "SAR",
            language = AppLanguage.ARABIC,
            digitStyle = DigitStyle.LOCALE_ARABIC,
            currencySymbolPosition = HorizontalPlacement.RIGHT
        )
        assertEquals("\u2066١,٢٣٤.٥٠ $SAUDI_RIYAL_UNICODE\u2069", formatted)
    }

    @Test
    fun decimalPlacesSettingFormatsZeroOneAndTwoDecimals() {
        assertEquals(
            "\u2066$ 1,235\u2069",
            LocaleNumberFormatter.formatCurrency(
                amountE4 = money(1234.567),
                currencyIso = "USD",
                language = AppLanguage.ENGLISH,
                digitStyle = DigitStyle.LATIN,
                decimalPlaces = 0
            )
        )
        assertEquals(
            "\u2066$ 1,234.6\u2069",
            LocaleNumberFormatter.formatCurrency(
                amountE4 = money(1234.567),
                currencyIso = "USD",
                language = AppLanguage.ENGLISH,
                digitStyle = DigitStyle.LATIN,
                decimalPlaces = 1
            )
        )
        assertEquals(
            "\u2066$ 1,234.57\u2069",
            LocaleNumberFormatter.formatCurrency(
                amountE4 = money(1234.567),
                currencyIso = "USD",
                language = AppLanguage.ENGLISH,
                digitStyle = DigitStyle.LATIN,
                decimalPlaces = 2
            )
        )
    }

    @Test
    fun numberDisplayPreferencesRemainIdenticalAcrossLanguageSwitches() {
        val arabicPrefs = UserPreferences(
            language = AppLanguage.ARABIC,
            digitStyle = DigitStyle.LOCALE_ARABIC,
            decimalPlaces = 1,
            groupingEnabled = false,
            currencySymbolPosition = HorizontalPlacement.RIGHT,
            signPosition = HorizontalPlacement.RIGHT
        )
        val englishPrefs = arabicPrefs.copy(language = AppLanguage.ENGLISH)

        val formattedAr = LocaleNumberFormatter.formatCurrency(
            amountE4 = money(-2500.75),
            currencyIso = "USD",
            preferences = arabicPrefs,
            showSign = true
        )
        val formattedEn = LocaleNumberFormatter.formatCurrency(
            amountE4 = money(-2500.75),
            currencyIso = "USD",
            preferences = englishPrefs,
            showSign = true
        )
        assertEquals(formattedEn, formattedAr)
        assertEquals("\u2066٢٥٠٠.٨ $-\u2069", formattedEn)

        val positiveLeftPrefs = UserPreferences(
            language = AppLanguage.ARABIC,
            digitStyle = DigitStyle.LATIN,
            decimalPlaces = 2,
            groupingEnabled = true,
            currencySymbolPosition = HorizontalPlacement.LEFT,
            signPosition = HorizontalPlacement.LEFT
        )
        assertEquals(
            "\u2066+$ 1,234.50\u2069",
            LocaleNumberFormatter.formatCurrency(money(1234.5), "USD", positiveLeftPrefs, showSign = true)
        )
    }

    @Test
    fun amountSanitizationAndDateTimeMergingWorkCorrectly() {
        assertEquals("1234.56", LocaleNumberFormatter.sanitizeAmountInput("١,٢٣٤.٥٦٧٨", decimalPlaces = 2))
        assertEquals("1234", LocaleNumberFormatter.sanitizeAmountInput("١,٢٣٤.٥٦", decimalPlaces = 0))
        assertEquals("1250", LocaleNumberFormatter.formatRawEditableAmount(money(1250.4), decimalPlaces = 0))
        assertEquals("1250.4", LocaleNumberFormatter.formatRawEditableAmount(money(1250.4), decimalPlaces = 1))
        assertEquals("1250.40", LocaleNumberFormatter.formatRawEditableAmount(money(1250.4), decimalPlaces = 2))

        val base = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 10, 14, 35, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val pickedUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.JUNE, 22, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val mergedDate = LocaleNumberFormatter.mergeDateWithExistingTime(base, pickedUtc)
        val mergedCal = Calendar.getInstance().apply { timeInMillis = mergedDate }
        assertEquals(2026, mergedCal.get(Calendar.YEAR))
        assertEquals(Calendar.JUNE, mergedCal.get(Calendar.MONTH))
        assertEquals(22, mergedCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(14, mergedCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(35, mergedCal.get(Calendar.MINUTE))

        val updatedTime = LocaleNumberFormatter.updateTimeKeepingDate(mergedDate, hourOfDay = 9, minute = 15)
        val timeCal = Calendar.getInstance().apply { timeInMillis = updatedTime }
        assertEquals(22, timeCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, timeCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(15, timeCal.get(Calendar.MINUTE))
    }

    @Test
    fun currencyCatalogIsAlphabeticallySortedAndIncludesMetadata() {
        val list = CurrencyCatalog.allCurrencies
        assertTrue(list.size > 100)
        val isos = list.map { it.iso }
        assertEquals(isos.sorted(), isos)
        assertTrue(list.all { it.iso.isNotBlank() && it.symbol.isNotBlank() && it.flag.isNotBlank() })
    }

    @Test
    fun userPreferencesDoNotAssumeDefaultCurrenciesAndDefaultToZeroDecimals() {
        val defaults = UserPreferences()
        assertFalse(defaults.isCurrencyConfigured)
        assertFalse(defaults.isOnboardingCompleted)
        assertEquals("", defaults.primaryCurrencyIso)
        assertTrue(defaults.secondaryCurrencyIsos.isEmpty())
        assertEquals(0, defaults.decimalPlaces)
    }

    @Test
    fun walletImageColorExtractorPullsDominantColorsIgnoringNeutralBackgroundsAndHonorsUniqueness() {
        // 80% pure white background, 15% vibrant cobalt blue (0x2563EB), 5% warm coral (0xEF4444)
        val pixels = IntArray(100) { idx ->
            when {
                idx < 80 -> 0xFFFFFFFF.toInt()
                idx < 95 -> 0xFF2563EB.toInt()
                else -> 0xFFEF4444.toInt()
            }
        }
        val extracted = WalletImageColorExtractor.extractDominantColorsFromPixels(pixels, maxColors = 4)
        assertTrue(extracted.isNotEmpty())
        val top = extracted.first()
        val topBlue = (top and 0xFFL).toInt()
        val topRed = ((top shr 16) and 0xFFL).toInt()
        assertTrue("Expected cobalt blue as dominant accent over white bg", topBlue > topRed + 80)

        // When top color is already used by another wallet, pickBestUniqueColor picks an unused option
        val uniquePick = WalletImageColorExtractor.pickBestUniqueColor(
            extractedColors = extracted,
            usedColors = setOf(top)
        )
        assertNotEquals(top, uniquePick)
    }

    @Test
    fun defaultSeededCategoriesAreStrictlyUniqueAndIncludeBothTypesAndSubcategories() = runTest {
        val catDao = FakeCategoryDao(emptyList())
        val subDao = FakeSubcategoryDao()
        val repo = OfflineFirstFinanceRepository(
            incomeDao = FakeIncomeDao(emptyList()),
            expenseDao = FakeExpenseDao(emptyList()),
            debtDao = FakeDebtDao(emptyList()),
            categoryDao = catDao,
            subcategoryDao = subDao,
            walletDao = FakeWalletDao()
        )

        repo.ensureDefaultCategoriesSeeded()
        val seeded = catDao.getAllCategoriesOnce()
        val expenseCats = seeded.filter { it.type == CategoryType.EXPENSE }
        val incomeCats = seeded.filter { it.type == CategoryType.INCOME }

        assertTrue(expenseCats.isNotEmpty())
        assertTrue(incomeCats.isNotEmpty())

        assertEquals(seeded.size, seeded.map { it.nameEn.trim().lowercase() }.distinct().size)
        assertEquals(seeded.size, seeded.map { it.nameAr.trim().lowercase() }.distinct().size)
        assertEquals(seeded.size, seeded.map { it.iconKey }.distinct().size)
        assertEquals(seeded.size, seeded.map { it.colorHex }.distinct().size)

        val subs = subDao.observeAllSubcategories().first()
        assertTrue(subs.isNotEmpty())
    }

    @Test
    fun currentWeekBoundsStartsOnConfiguredFirstDayOfWeek() {
        FirstDayOfWeek.entries.forEach { firstDay ->
            val (start, end) = LocaleNumberFormatter.currentWeekBoundsMillis(firstDay)
            val startCal = Calendar.getInstance().apply { timeInMillis = start }
            assertEquals(firstDay.calendarConstant, startCal.get(Calendar.DAY_OF_WEEK))
            assertTrue(end > start)
        }
    }

    @Test
    fun periodBoundsMillisCoversWeeklyMonthlyYearlyAndAllTime() {
        val (wStart, wEnd) = LocaleNumberFormatter.periodBoundsMillis(
            period = TimePeriodFilter.WEEKLY,
            offset = 0,
            firstDayOfWeek = FirstDayOfWeek.MONDAY
        )
        val (prevWStart, prevWEnd) = LocaleNumberFormatter.periodBoundsMillis(
            period = TimePeriodFilter.WEEKLY,
            offset = -1,
            firstDayOfWeek = FirstDayOfWeek.MONDAY
        )
        assertTrue(prevWEnd < wStart)
        assertTrue(wEnd > wStart)
        assertTrue(prevWEnd > prevWStart)

        val (mStart, mEnd) = LocaleNumberFormatter.periodBoundsMillis(TimePeriodFilter.MONTHLY, offset = 0)
        val mStartCal = Calendar.getInstance().apply { timeInMillis = mStart }
        val mEndCal = Calendar.getInstance().apply { timeInMillis = mEnd }
        assertEquals(1, mStartCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(mEndCal.getActualMaximum(Calendar.DAY_OF_MONTH), mEndCal.get(Calendar.DAY_OF_MONTH))

        val (yStart, yEnd) = LocaleNumberFormatter.periodBoundsMillis(TimePeriodFilter.YEARLY, offset = -1)
        val yStartCal = Calendar.getInstance().apply { timeInMillis = yStart }
        val yEndCal = Calendar.getInstance().apply { timeInMillis = yEnd }
        assertEquals(Calendar.JANUARY, yStartCal.get(Calendar.MONTH))
        assertEquals(1, yStartCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.DECEMBER, yEndCal.get(Calendar.MONTH))
        assertEquals(31, yEndCal.get(Calendar.DAY_OF_MONTH))

        val (allStart, allEnd) = LocaleNumberFormatter.periodBoundsMillis(TimePeriodFilter.ALL_TIME)
        assertEquals(0L, allStart)
        assertEquals(Long.MAX_VALUE, allEnd)
    }

    @Test
    fun startOfDayMillisGroupsSameDayTimestampsTogether() {
        val morning = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 15, 8, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val evening = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 15, 22, 45, 30)
            set(Calendar.MILLISECOND, 500)
        }.timeInMillis
        val nextDay = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 16, 1, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertEquals(
            LocaleNumberFormatter.startOfDayMillis(morning),
            LocaleNumberFormatter.startOfDayMillis(evening)
        )
        assertNotEquals(
            LocaleNumberFormatter.startOfDayMillis(morning),
            LocaleNumberFormatter.startOfDayMillis(nextDay)
        )
    }

    @Test
    fun dashboardSummaryComputesPerCurrencySummariesAndSecondaryNetWorthAccurately() = runTest {
        val incomes = listOf(
            IncomeEntity(id = 1, title = "Salary", amountE4 = money(5000.0), currencyIso = "SAR", sourceName = "Work", isRecurring = true, frequency = IncomeFrequency.MONTHLY, dateEpochMillis = 1_500L),
            IncomeEntity(id = 2, title = "Prior Bonus", amountE4 = money(1000.0), currencyIso = "SAR", sourceName = "Bonus", isRecurring = false, frequency = IncomeFrequency.ONE_TIME, dateEpochMillis = 500L),
            IncomeEntity(id = 3, title = "Consulting", amountE4 = money(800.0), currencyIso = "USD", sourceName = "Client", isRecurring = false, frequency = IncomeFrequency.ONE_TIME, dateEpochMillis = 1_600L)
        )
        val expenses = listOf(
            ExpenseEntity(id = 1, title = "Rent", amountE4 = money(1500.0), currencyIso = "SAR", categoryId = 1, subcategoryId = 10, dateEpochMillis = 1_700L),
            ExpenseEntity(id = 2, title = "Software", amountE4 = money(150.0), currencyIso = "USD", categoryId = 1, dateEpochMillis = 1_800L)
        )
        val debts = listOf(
            DebtWithInstallments(
                debt = DebtEntity(
                    id = 1,
                    counterpartyName = "Omar",
                    type = DebtType.DEBT_OWED,
                    principalAmountE4 = money(500.0),
                    remainingAmountE4 = money(300.0),
                    currencyIso = "SAR",
                    dueDateEpochMillis = 5_000L
                ),
                installments = emptyList()
            ),
            DebtWithInstallments(
                debt = DebtEntity(
                    id = 2,
                    counterpartyName = "Sara",
                    type = DebtType.LOAN_RECEIVABLE,
                    principalAmountE4 = money(200.0),
                    remainingAmountE4 = money(200.0),
                    currencyIso = "USD",
                    dueDateEpochMillis = 6_000L
                ),
                installments = emptyList()
            )
        )
        val categories = listOf(
            CategoryEntity(id = 1, type = CategoryType.EXPENSE, nameEn = "Housing", nameAr = "سكن", iconKey = "home", colorHex = 0xFF3B82F6, isDefault = true)
        )
        val subcategories = listOf(
            SubcategoryEntity(id = 10, categoryId = 1, nameEn = "Rent", nameAr = "إيجار")
        )

        val repo = OfflineFirstFinanceRepository(
            incomeDao = FakeIncomeDao(incomes),
            expenseDao = FakeExpenseDao(expenses),
            debtDao = FakeDebtDao(debts),
            categoryDao = FakeCategoryDao(categories, subcategories),
            subcategoryDao = FakeSubcategoryDao(subcategories),
            walletDao = FakeWalletDao()
        )

        val summary = repo.observeDashboardSummary(
            monthStartMillis = 1_000L,
            monthEndMillis = 2_000L,
            primaryCurrencyIso = "SAR"
        ).first()

        assertEquals(listOf("SAR", "USD"), summary.availableCurrencyIsos)
        assertEquals(money(4200.0), summary.netWorthE4)
        assertEquals(money(3500.0), summary.monthlyCashFlowE4)
        assertEquals(300.0 / 6000.0, summary.debtToIncomeRatio, 0.0001)
        assertEquals("Rent", summary.subcategoriesById[10L]?.nameEn)

        val usdSummary = summary.currencySummaries.getValue("USD")
        assertEquals(money(800.0), usdSummary.periodIncomeE4)
        assertEquals(money(150.0), usdSummary.periodExpensesE4)
        assertEquals(money(650.0), usdSummary.periodCashFlowE4)
        assertEquals(money(200.0), usdSummary.totalLoansReceivableE4)
        assertEquals(money(850.0), usdSummary.netWorthE4)
        assertEquals(money(850.0), summary.secondaryCurrencyBalancesE4.getValue("USD"))
    }

    @Test
    fun appTitleMatchesRequestedEnglishAndPreservedArabicNames() {
        assertEquals("My Personal Finances", EnglishStrings.appTitle)
        assertEquals("شؤوني المالية", ArabicStrings.appTitle)
    }

    @Test
    fun inputLimitsEnforceCharacterAndBalanceBounds() {
        assertEquals(99, InputLimits.MAX_TITLE_OR_NAME_LENGTH)
        assertEquals(999, InputLimits.MAX_NOTES_LENGTH)
        assertEquals("250.00", InputLimits.sanitizeClampedAmountInput("500.75", decimalPlaces = 2, maxAmountE4 = money(250.0)))
        assertEquals("250", InputLimits.sanitizeClampedAmountInput("500", decimalPlaces = 0, maxAmountE4 = money(250.0)))
        assertEquals("123.45", InputLimits.sanitizeClampedAmountInput("123.45", decimalPlaces = 2, maxAmountE4 = money(250.0)))
    }

    @Test
    fun walletBalancesTransfersAndDashboardIntegrationComputeAccurately() = runTest {
        val wallets = listOf(
            WalletEntity(
                id = 1L,
                name = "Cash Pocket",
                walletType = WalletType.CASH,
                platformName = "Cash",
                colorHex = 0xFF10B981,
                iconKey = "account_balance_wallet"
            ),
            WalletEntity(
                id = 2L,
                name = "Digital Card",
                walletType = WalletType.DIGITAL_WALLET,
                platformName = "Online Wallet",
                colorHex = 0xFF6366F1,
                iconKey = "smartphone"
            )
        )
        val walletBalances = listOf(
            WalletBalanceEntity(walletId = 1L, currencyIso = "USD", initialBalanceE4 = money(100.0)),
            WalletBalanceEntity(walletId = 2L, currencyIso = "USD", initialBalanceE4 = money(200.0)),
            WalletBalanceEntity(walletId = 2L, currencyIso = "SAR", initialBalanceE4 = money(1000.0))
        )
        val incomes = listOf(
            IncomeEntity(
                id = 1L,
                title = "Salary",
                amountE4 = money(500.0),
                currencyIso = "USD",
                walletId = 2L,
                sourceName = "Work",
                transactionReferenceId = "TX-9001",
                isRecurring = false,
                frequency = IncomeFrequency.ONE_TIME,
                dateEpochMillis = 1_500L
            )
        )
        val expenses = listOf(
            ExpenseEntity(
                id = 1L,
                title = "Lunch",
                amountE4 = money(25.0),
                currencyIso = "USD",
                categoryId = 1L,
                walletId = 1L,
                dateEpochMillis = 1_600L
            ),
            ExpenseEntity(
                id = 2L,
                title = "Groceries",
                amountE4 = money(250.0),
                currencyIso = "SAR",
                categoryId = 1L,
                walletId = 2L,
                transactionReferenceId = "POS-441",
                dateEpochMillis = 1_620L
            )
        )
        val transfers = listOf(
            WalletTransferEntity(
                id = 1L,
                walletId = 2L,
                movementType = WalletMovementType.RECEIVE,
                amountE4 = money(150.0),
                currencyIso = "USD",
                platformName = "Online Wallet",
                counterpartyName = "Client",
                transactionReferenceId = "RCV-101",
                dateEpochMillis = 1_650L
            ),
            WalletTransferEntity(
                id = 2L,
                walletId = 2L,
                movementType = WalletMovementType.SEND,
                amountE4 = money(50.0),
                currencyIso = "USD",
                platformName = "Online Wallet",
                counterpartyName = "Vendor",
                dateEpochMillis = 1_700L
            ),
            WalletTransferEntity(
                id = 3L,
                walletId = 2L,
                destinationWalletId = 1L,
                movementType = WalletMovementType.TRANSFER,
                amountE4 = money(40.0),
                currencyIso = "USD",
                platformName = "Bank Transfer",
                dateEpochMillis = 1_750L
            )
        )

        val calculated = WalletBalanceCalculator.calculateAllWalletsWithBalances(
            wallets = wallets,
            walletBalances = walletBalances,
            incomes = incomes,
            activeExpenses = expenses,
            transfers = transfers,
            configuredCurrencies = listOf("USD", "SAR")
        ).associateBy { it.wallet.id }

        // Cash Pocket: 100 initial + 40 transfer in - 25 expense = 115 USD
        assertEquals(money(115.0), calculated.getValue(1L).balanceE4For("USD"))
        // Digital Card: 200 initial + 500 income + 150 receive - 50 send - 40 transfer out = 760 USD; and 1000 - 250 = 750 SAR
        assertEquals(money(760.0), calculated.getValue(2L).balanceE4For("USD"))
        assertEquals(money(750.0), calculated.getValue(2L).balanceE4For("SAR"))
        assertEquals("TX-9001", incomes.first().transactionReferenceId)
        assertEquals("POS-441", expenses[1].transactionReferenceId)
        assertEquals("RCV-101", transfers.first().transactionReferenceId)

        val repo = OfflineFirstFinanceRepository(
            incomeDao = FakeIncomeDao(incomes),
            expenseDao = FakeExpenseDao(expenses),
            debtDao = FakeDebtDao(emptyList()),
            categoryDao = FakeCategoryDao(emptyList()),
            subcategoryDao = FakeSubcategoryDao(emptyList()),
            walletDao = FakeWalletDao(wallets, walletBalances, transfers)
        )
        val summary = repo.observeDashboardSummary(
            monthStartMillis = 1_000L,
            monthEndMillis = 2_000L,
            primaryCurrencyIso = "USD"
        ).first()

        assertEquals(2, summary.walletsCount)
        assertEquals(money(875.0), summary.totalWalletBalancesE4)
        assertEquals(money(875.0), summary.netWorthE4)
        assertEquals(money(750.0), summary.secondaryCurrencyBalancesE4.getValue("SAR"))
    }

    @Test
    fun currencyExchangeCalculationsAndDashboardIntegrationWorkAccurately() = runTest {
        val wallets = listOf(
            WalletEntity(
                id = 1L,
                name = "USD Account",
                walletType = WalletType.BANK_ACCOUNT,
                platformName = "Local Bank",
                colorHex = 0xFF3B82F6,
                iconKey = "account_balance"
            ),
            WalletEntity(
                id = 2L,
                name = "Travel Card",
                walletType = WalletType.DIGITAL_WALLET,
                platformName = "Card App",
                colorHex = 0xFF0EA5E9,
                iconKey = "smartphone"
            )
        )
        val walletBalances = listOf(
            WalletBalanceEntity(walletId = 1L, currencyIso = "USD", initialBalanceE4 = money(1000.0))
        )
        val transfers = listOf(
            // Same-wallet exchange: 200 USD -> 750 SAR inside Wallet 1
            WalletTransferEntity(
                id = 1L,
                walletId = 1L,
                destinationWalletId = null,
                movementType = WalletMovementType.EXCHANGE,
                amountE4 = money(200.0),
                currencyIso = "USD",
                targetCurrencyIso = "SAR",
                targetAmountE4 = money(750.0),
                exchangeRate = 3.75,
                platformName = "FX Desk",
                dateEpochMillis = 1_500L
            ),
            // Cross-wallet exchange: 100 USD from Wallet 1 -> 92 EUR into Wallet 2
            WalletTransferEntity(
                id = 2L,
                walletId = 1L,
                destinationWalletId = 2L,
                movementType = WalletMovementType.EXCHANGE,
                amountE4 = money(100.0),
                currencyIso = "USD",
                targetCurrencyIso = "EUR",
                targetAmountE4 = money(92.0),
                exchangeRate = 0.92,
                platformName = "Travel Conversion",
                dateEpochMillis = 1_600L
            )
        )

        val calculated = WalletBalanceCalculator.calculateAllWalletsWithBalances(
            wallets = wallets,
            walletBalances = walletBalances,
            incomes = emptyList(),
            activeExpenses = emptyList(),
            transfers = transfers,
            configuredCurrencies = listOf("USD", "SAR")
        ).associateBy { it.wallet.id }

        // Wallet 1: 1000 - 200 - 100 = 700 USD, +750 SAR
        assertEquals(money(700.0), calculated.getValue(1L).balanceE4For("USD"))
        assertEquals(money(750.0), calculated.getValue(1L).balanceE4For("SAR"))
        // Wallet 2: +92 EUR
        assertEquals(money(92.0), calculated.getValue(2L).balanceE4For("EUR"))

        val repo = OfflineFirstFinanceRepository(
            incomeDao = FakeIncomeDao(emptyList()),
            expenseDao = FakeExpenseDao(emptyList()),
            debtDao = FakeDebtDao(emptyList()),
            categoryDao = FakeCategoryDao(emptyList()),
            subcategoryDao = FakeSubcategoryDao(emptyList()),
            walletDao = FakeWalletDao(wallets, walletBalances, transfers)
        )
        val summary = repo.observeDashboardSummary(
            monthStartMillis = 1_000L,
            monthEndMillis = 2_000L,
            primaryCurrencyIso = "USD"
        ).first()

        assertTrue(summary.availableCurrencyIsos.containsAll(listOf("USD", "SAR", "EUR")))
        assertEquals(money(700.0), summary.netWorthE4)
        assertEquals(money(750.0), summary.secondaryCurrencyBalancesE4.getValue("SAR"))
        assertEquals(money(92.0), summary.secondaryCurrencyBalancesE4.getValue("EUR"))
    }

    @Test
    fun exchangeRateSanitizationAndBilingualTerminologyAreConsistent() {
        assertEquals("3.75", LocaleNumberFormatter.sanitizeExchangeRateInput("٣.٧٥"))
        assertEquals("0.27027", LocaleNumberFormatter.formatExchangeRateEditable(0.270270))
        assertEquals("3.75", LocaleNumberFormatter.formatExchangeRateEditable(3.75))
        // Very small rates keep their significant digits instead of collapsing to an empty string.
        assertEquals("0.0000000238", LocaleNumberFormatter.formatExchangeRateEditable(2.38e-8))
        assertEquals("0.000123456", LocaleNumberFormatter.formatExchangeRateEditable(0.000123456))
        assertEquals("0.0000000238", LocaleNumberFormatter.sanitizeExchangeRateInput("0.0000000238"))
        assertEquals("", LocaleNumberFormatter.formatExchangeRateEditable(1e-15))

        assertTrue(EnglishStrings.exchange.exchangeCurrencyTitle.isNotBlank())
        assertTrue(ArabicStrings.exchange.exchangeCurrencyTitle.isNotBlank())
        assertTrue(EnglishStrings.noExpensesYetSubtitle.contains("+"))
        assertTrue(ArabicStrings.noExpensesYetSubtitle.contains("+"))
    }


    private class FakeIncomeDao(initial: List<IncomeEntity>) : IncomeDao {
        private val state = MutableStateFlow(initial)
        override fun observeAllIncomes(): Flow<List<IncomeEntity>> = state
        override fun observeIncomesInRange(startMillis: Long, endMillis: Long): Flow<List<IncomeEntity>> =
            state.map { list -> list.filter { it.dateEpochMillis in startMillis..endMillis } }
        override fun observeIncomesByRecurrence(isRecurring: Boolean): Flow<List<IncomeEntity>> =
            state.map { list -> list.filter { it.isRecurring == isRecurring } }
        override fun observeDistinctSources(): Flow<List<String>> =
            state.map { list -> list.map { it.sourceName }.distinct() }
        override suspend fun upsertIncome(income: IncomeEntity): Long = income.id
        override suspend fun updateIncome(income: IncomeEntity) = Unit
        override suspend fun deleteIncomeById(incomeId: Long) = Unit
    }

    private class FakeExpenseDao(initial: List<ExpenseEntity>) : ExpenseDao {
        private val state = MutableStateFlow(initial)
        override fun observeActiveExpenses(searchQuery: String, categoryId: Long?): Flow<List<ExpenseEntity>> = state
        override fun observeAllActiveExpenses(): Flow<List<ExpenseEntity>> = state
        override fun observeTrashedExpenses(): Flow<List<ExpenseEntity>> = flowOf(emptyList())
        override fun observeTopCategories(): Flow<List<CategoryTotalTuple>> = flowOf(emptyList())
        override suspend fun upsertExpense(expense: ExpenseEntity): Long = expense.id
        override suspend fun updateExpense(expense: ExpenseEntity) = Unit
        override suspend fun softDeleteExpense(expenseId: Long, deletedAt: Long) = Unit
        override suspend fun restoreExpense(expenseId: Long) = Unit
        override suspend fun hardDeleteExpense(expenseId: Long) = Unit
        override suspend fun purgeAllTrashedExpenses() = Unit
    }

    private class FakeDebtDao(initial: List<DebtWithInstallments>) : DebtDao {
        private val state = MutableStateFlow(initial)
        override fun observeAllDebtsWithInstallments(): Flow<List<DebtWithInstallments>> = state
        override suspend fun getDebtById(debtId: Long): DebtEntity? =
            state.value.firstOrNull { it.debt.id == debtId }?.debt
        override suspend fun upsertDebt(debt: DebtEntity): Long = debt.id
        override suspend fun updateDebt(debt: DebtEntity) = Unit
        override suspend fun insertInstallment(installment: DebtInstallmentEntity): Long = installment.id
        override suspend fun deleteDebtById(debtId: Long) = Unit
    }

    private class FakeCategoryDao(
        initial: List<CategoryEntity>,
        initialSubcategories: List<SubcategoryEntity> = emptyList()
    ) : CategoryDao {
        private val state = MutableStateFlow(initial)
        private val subState = MutableStateFlow(initialSubcategories)
        private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

        override fun observeAllCategories(): Flow<List<CategoryEntity>> = state
        override fun observeCategoriesWithSubcategories(): Flow<List<CategoryWithSubcategories>> =
            state.map { cats ->
                cats.map { cat ->
                    CategoryWithSubcategories(
                        category = cat,
                        subcategories = subState.value.filter { it.categoryId == cat.id }
                    )
                }
            }
        override suspend fun getAllCategoriesOnce(): List<CategoryEntity> = state.value
        override suspend fun getCategoryCount(): Int = state.value.size
        override suspend fun insertCategory(category: CategoryEntity): Long {
            val id = if (category.id == 0L) nextId++ else category.id
            state.value = state.value + category.copy(id = id)
            return id
        }
        override suspend fun insertAll(categories: List<CategoryEntity>): List<Long> {
            val assigned = categories.map { cat ->
                val id = if (cat.id == 0L) nextId++ else cat.id
                cat.copy(id = id)
            }
            state.value = state.value + assigned
            return assigned.map { it.id }
        }
        override suspend fun updateCategory(category: CategoryEntity) {
            state.value = state.value.map { if (it.id == category.id) category else it }
        }
        override suspend fun reassignExpensesCategory(deletedCategoryId: Long, fallbackCategoryId: Long) = Unit
        override suspend fun reassignIncomesCategory(deletedCategoryId: Long, fallbackCategoryId: Long) = Unit
        override suspend fun deleteCategoryById(categoryId: Long) {
            state.value = state.value.filterNot { it.id == categoryId }
        }
    }

    private class FakeSubcategoryDao(
        initial: List<SubcategoryEntity> = emptyList()
    ) : SubcategoryDao {
        private val state = MutableStateFlow(initial)
        private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

        override fun observeAllSubcategories(): Flow<List<SubcategoryEntity>> = state
        override fun observeSubcategoriesForCategory(categoryId: Long): Flow<List<SubcategoryEntity>> =
            state.map { list -> list.filter { it.categoryId == categoryId } }
        override suspend fun getSubcategoriesForCategoryOnce(categoryId: Long): List<SubcategoryEntity> =
            state.value.filter { it.categoryId == categoryId }
        override suspend fun insertSubcategory(subcategory: SubcategoryEntity): Long {
            val id = if (subcategory.id == 0L) nextId++ else subcategory.id
            state.value = state.value + subcategory.copy(id = id)
            return id
        }
        override suspend fun insertAll(subcategories: List<SubcategoryEntity>) {
            val assigned = subcategories.map { sub ->
                val id = if (sub.id == 0L) nextId++ else sub.id
                sub.copy(id = id)
            }
            state.value = state.value + assigned
        }
        override suspend fun updateSubcategory(subcategory: SubcategoryEntity) {
            state.value = state.value.map { if (it.id == subcategory.id) subcategory else it }
        }
        override suspend fun clearExpensesSubcategory(subcategoryId: Long) = Unit
        override suspend fun clearIncomesSubcategory(subcategoryId: Long) = Unit
        override suspend fun deleteSubcategoryById(subcategoryId: Long) {
            state.value = state.value.filterNot { it.id == subcategoryId }
        }
    }

    private class FakeWalletDao(
        initialWallets: List<WalletEntity> = emptyList(),
        initialWalletBalances: List<WalletBalanceEntity> = emptyList(),
        initialTransfers: List<WalletTransferEntity> = emptyList()
    ) : WalletDao {
        private val walletsState = MutableStateFlow(initialWallets)
        private val walletBalancesState = MutableStateFlow(initialWalletBalances)
        private val transfersState = MutableStateFlow(initialTransfers)
        private var nextWalletId = (initialWallets.maxOfOrNull { it.id } ?: 0L) + 1L
        private var nextTransferId = (initialTransfers.maxOfOrNull { it.id } ?: 0L) + 1L

        override fun observeAllWallets(): Flow<List<WalletEntity>> = walletsState
        override fun observeAllWalletBalances(): Flow<List<WalletBalanceEntity>> = walletBalancesState
        override suspend fun insertWallet(wallet: WalletEntity): Long {
            val id = if (wallet.id == 0L) nextWalletId++ else wallet.id
            walletsState.value = walletsState.value + wallet.copy(id = id)
            return id
        }
        override suspend fun updateWallet(wallet: WalletEntity) {
            walletsState.value = walletsState.value.map { if (it.id == wallet.id) wallet else it }
        }
        override suspend fun insertWalletBalances(balances: List<WalletBalanceEntity>) {
            walletBalancesState.value = walletBalancesState.value + balances
        }
        override suspend fun deleteBalancesForWallet(walletId: Long) {
            walletBalancesState.value = walletBalancesState.value.filterNot { it.walletId == walletId }
        }
        override fun observeAllTransfers(): Flow<List<WalletTransferEntity>> = transfersState
        override suspend fun insertTransfer(transfer: WalletTransferEntity): Long {
            val id = if (transfer.id == 0L) nextTransferId++ else transfer.id
            transfersState.value = transfersState.value + transfer.copy(id = id)
            return id
        }
        override suspend fun updateTransfer(transfer: WalletTransferEntity) {
            transfersState.value = transfersState.value.map { if (it.id == transfer.id) transfer else it }
        }
        override suspend fun deleteTransferById(transferId: Long) {
            transfersState.value = transfersState.value.filterNot { it.id == transferId }
        }
        override suspend fun unlinkIncomesFromWallet(walletId: Long) = Unit
        override suspend fun unlinkExpensesFromWallet(walletId: Long) = Unit
        override suspend fun deleteTransfersForWallet(walletId: Long) {
            transfersState.value = transfersState.value.filterNot {
                it.walletId == walletId || it.destinationWalletId == walletId
            }
        }
        override suspend fun deleteWalletRow(walletId: Long) {
            walletsState.value = walletsState.value.filterNot { it.id == walletId }
        }
    }
}
