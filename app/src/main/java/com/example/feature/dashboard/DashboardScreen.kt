package com.example.feature.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.entity.TimePeriodFilter
import com.example.core.designsystem.CategoryIconRegistry
import com.example.core.designsystem.CompactSegmentedBar
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicCategoryPill
import com.example.core.designsystem.NeumorphicEmptyState
import com.example.core.designsystem.NeumorphicIconButton
import com.example.core.designsystem.NeumorphicProgressBar
import com.example.core.designsystem.NeumorphicReliefButton
import com.example.core.designsystem.PeriodNavigatorRow
import com.example.core.designsystem.SegmentedOption
import com.example.core.designsystem.SymbolAwareText
import com.example.core.designsystem.WindowWidthBucket
import com.example.core.designsystem.softDropShadow
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter

/**
 * Executive Neumorphic Dashboard Screen displaying Net Worth, interactive Currency Switcher,
 * Weekly/Monthly/Yearly Cash Flow, Debt-to-Income Ratio, Wallets summary, Secondary Currency balances,
 * and Top Expense Categories.
 * Adapts smoothly from single-column phone layouts to two-pane tablet/foldable/laptop layouts.
 */
@Composable
fun DashboardScreen(
    snackbarHostState: SnackbarHostState,
    onOpenWallets: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current
    val summary = uiState.summary

    val periodSubtitle = when (uiState.selectedPeriod) {
        TimePeriodFilter.WEEKLY -> strings.weeklyCashFlow
        TimePeriodFilter.MONTHLY -> strings.monthlyCashFlow
        TimePeriodFilter.YEARLY -> strings.yearlyCashFlow
        TimePeriodFilter.ALL_TIME -> strings.allTimeCashFlow
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(neuColors.background)
    ) {
        DashboardTopAppBar(
            title = strings.appTitle,
            subtitle = periodSubtitle,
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
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "period_switcher_left") {
                        DashboardPeriodSelector(
                            uiState = uiState,
                            onSelectPeriod = { viewModel.onEvent(DashboardUiEvent.SelectPeriod(it)) },
                            onShiftPeriod = { viewModel.onEvent(DashboardUiEvent.ShiftPeriod(it)) }
                        )
                    }
                    if (uiState.availableCurrencies.size > 1) {
                        item(key = "currency_switcher_left") {
                            DashboardCurrencySwitcher(
                                availableCurrencies = uiState.availableCurrencies,
                                activeCurrencyIso = uiState.activeCurrencyIso,
                                onSelectCurrency = { viewModel.onEvent(DashboardUiEvent.SelectCurrency(it)) }
                            )
                        }
                    }
                    item(key = "hero_left") {
                        NetWorthHeroCard(uiState = uiState)
                    }
                    item(key = "stats_left") {
                        IncomeExpenseStatsRow(uiState = uiState)
                    }
                    item(key = "dti_left") {
                        DebtToIncomeCard(uiState = uiState)
                    }
                    item { Spacer(modifier = Modifier.height(88.dp)) }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (summary.walletsCount > 0) {
                        item(key = "wallets_right") {
                            DashboardWalletsCard(
                                uiState = uiState,
                                onOpenWallets = onOpenWallets
                            )
                        }
                    } else {
                        item(key = "wallets_prompt_right") {
                            DashboardWalletSetupPromptCard(onOpenWallets = onOpenWallets)
                        }
                    }
                    if (summary.secondaryCurrencyBalancesE4.isNotEmpty()) {
                        item(key = "secondary_right") {
                            SecondaryCurrenciesCard(
                                uiState = uiState,
                                onSelectCurrency = { viewModel.onEvent(DashboardUiEvent.SelectCurrency(it)) }
                            )
                        }
                    }
                    if (summary.topExpenseCategories.isNotEmpty()) {
                        item(key = "top_categories_right") {
                            TopCategoriesCard(uiState = uiState)
                        }
                    }
                    if (summary.walletsCount == 0 &&
                        summary.secondaryCurrencyBalancesE4.isEmpty() &&
                        summary.topExpenseCategories.isEmpty()
                    ) {
                        item(key = "wallets_empty_right") {
                            NeumorphicEmptyState(
                                title = strings.noTransactionsYetTitle,
                                subtitle = strings.noTransactionsYetSubtitle
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(88.dp)) }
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
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "period_switcher") {
                        DashboardPeriodSelector(
                            uiState = uiState,
                            onSelectPeriod = { viewModel.onEvent(DashboardUiEvent.SelectPeriod(it)) },
                            onShiftPeriod = { viewModel.onEvent(DashboardUiEvent.ShiftPeriod(it)) }
                        )
                    }
                    if (uiState.availableCurrencies.size > 1) {
                        item(key = "currency_switcher") {
                            DashboardCurrencySwitcher(
                                availableCurrencies = uiState.availableCurrencies,
                                activeCurrencyIso = uiState.activeCurrencyIso,
                                onSelectCurrency = { viewModel.onEvent(DashboardUiEvent.SelectCurrency(it)) }
                            )
                        }
                    }
                    item(key = "net_worth_hero") {
                        NetWorthHeroCard(uiState = uiState)
                    }
                    item(key = "income_expense_stats") {
                        IncomeExpenseStatsRow(uiState = uiState)
                    }
                    item(key = "debt_to_income_card") {
                        DebtToIncomeCard(uiState = uiState)
                    }
                    if (summary.walletsCount > 0) {
                        item(key = "wallets_overview_card") {
                            DashboardWalletsCard(
                                uiState = uiState,
                                onOpenWallets = onOpenWallets
                            )
                        }
                    } else {
                        item(key = "wallets_setup_prompt_card") {
                            DashboardWalletSetupPromptCard(onOpenWallets = onOpenWallets)
                        }
                    }
                    if (summary.secondaryCurrencyBalancesE4.isNotEmpty()) {
                        item(key = "secondary_currencies") {
                            SecondaryCurrenciesCard(
                                uiState = uiState,
                                onSelectCurrency = { viewModel.onEvent(DashboardUiEvent.SelectCurrency(it)) }
                            )
                        }
                    }
                    if (summary.topExpenseCategories.isNotEmpty()) {
                        item(key = "top_categories") {
                            TopCategoriesCard(uiState = uiState)
                        }
                    }
                    item { Spacer(modifier = Modifier.height(88.dp)) }
                }
            }
        }
    }
}

@Composable
private fun DashboardTopAppBar(
    title: String,
    subtitle: String,
    onOpenSettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current

    Surface(
        color = neuColors.background,
        modifier = Modifier
            .fillMaxWidth()
            .softDropShadow(
                cornerRadius = 0.dp,
                offset = 3.dp,
                blurRadius = 8.dp,
                surfaceColor = neuColors.background
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = neuColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = neuColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            NeumorphicIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = strings.navSettings,
                size = 40.dp,
                onClick = onOpenSettings,
                testTag = "dashboard_settings_button"
            )
        }
    }
}

@Composable
private fun DashboardCurrencySwitcher(
    availableCurrencies: List<String>,
    activeCurrencyIso: String,
    onSelectCurrency: (String) -> Unit
) {
    val neuColors = LocalNeumorphicColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        availableCurrencies.forEach { iso ->
            val info = CurrencyCatalog.findByIso(iso)
            val isSelected = iso.equals(activeCurrencyIso, ignoreCase = true)
            NeumorphicCategoryPill(
                label = "${info.flag} ${info.iso}",
                selected = isSelected,
                selectedColor = neuColors.emerald,
                onClick = { onSelectCurrency(iso) },
                testTag = "dashboard_currency_pill_$iso"
            )
        }
    }
}

@Composable
private fun DashboardPeriodSelector(
    uiState: DashboardUiState,
    onSelectPeriod: (TimePeriodFilter) -> Unit,
    onShiftPeriod: (Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CompactSegmentedBar(
            options = listOf(
                SegmentedOption(TimePeriodFilter.WEEKLY, strings.weeklyFilter, neuColors.slateAccent, "dash_period_weekly"),
                SegmentedOption(TimePeriodFilter.MONTHLY, strings.monthlyFilter, neuColors.emerald, "dash_period_monthly"),
                SegmentedOption(TimePeriodFilter.YEARLY, strings.yearlyFilter, neuColors.slateAccent, "dash_period_yearly")
            ),
            selected = uiState.selectedPeriod,
            onSelect = onSelectPeriod
        )
        PeriodNavigatorRow(
            period = uiState.selectedPeriod,
            offset = uiState.periodOffset,
            preferences = uiState.preferences,
            onPrevious = { onShiftPeriod(-1) },
            onNext = { onShiftPeriod(+1) }
        )
    }
}

@Composable
private fun NetWorthHeroCard(
    uiState: DashboardUiState
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences
    val summary = uiState.summary
    val activeIso = uiState.activeCurrencyIso.ifBlank { prefs.primaryCurrencyIso }
    val activeInfo = CurrencyCatalog.findByIso(activeIso)

    NeumorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("net_worth_card"),
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = neuColors.emerald
                    )
                    Text(
                        text = strings.netWorth,
                        style = MaterialTheme.typography.titleMedium,
                        color = neuColors.textSecondary
                    )
                }
                SymbolAwareText(
                    text = "${activeInfo.flag} ${activeInfo.iso}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = neuColors.slateAccent
                )
            }

            val formattedNetWorth = LocaleNumberFormatter.formatCurrency(
                amountE4 = summary.netWorthE4,
                currencyIso = activeIso,
                preferences = prefs
            )
            AnimatedContent(
                targetState = formattedNetWorth,
                transitionSpec = {
                    fadeIn(tween(220, easing = FastOutSlowInEasing))
                        .togetherWith(fadeOut(tween(150, easing = FastOutSlowInEasing)))
                },
                label = "net_worth_value_anim"
            ) { displayText ->
                SymbolAwareText(
                    text = displayText,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = if (summary.netWorthE4 >= 0L) neuColors.textPrimary else neuColors.coral
                )
            }
        }
    }
}

@Composable
private fun IncomeExpenseStatsRow(uiState: DashboardUiState) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences
    val summary = uiState.summary
    val activeIso = uiState.activeCurrencyIso.ifBlank { prefs.primaryCurrencyIso }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NeumorphicCard(
            modifier = Modifier
                .weight(1f)
                .testTag("monthly_income_card"),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = neuColors.emerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.monthlyIncome,
                        style = MaterialTheme.typography.labelMedium,
                        color = neuColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SymbolAwareText(
                    text = LocaleNumberFormatter.formatCurrency(
                        amountE4 = summary.monthlyIncomeE4,
                        currencyIso = activeIso,
                        preferences = prefs
                    ),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = neuColors.emerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        NeumorphicCard(
            modifier = Modifier
                .weight(1f)
                .testTag("monthly_expenses_card"),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = neuColors.coral,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.monthlyExpenses,
                        style = MaterialTheme.typography.labelMedium,
                        color = neuColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SymbolAwareText(
                    text = LocaleNumberFormatter.formatCurrency(
                        amountE4 = summary.monthlyExpensesE4,
                        currencyIso = activeIso,
                        preferences = prefs
                    ),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = neuColors.coral,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DebtToIncomeCard(uiState: DashboardUiState) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences
    val summary = uiState.summary
    val activeIso = uiState.activeCurrencyIso.ifBlank { prefs.primaryCurrencyIso }

    NeumorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("debt_to_income_card"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.debtToIncomeRatio,
                    style = MaterialTheme.typography.titleMedium,
                    color = neuColors.textPrimary
                )
                Text(
                    text = LocaleNumberFormatter.formatPercent(
                        ratio = summary.debtToIncomeRatio,
                        language = prefs.language,
                        digitStyle = prefs.digitStyle,
                        groupingEnabled = prefs.groupingEnabled
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (summary.debtToIncomeRatio > 0.4) neuColors.coral else neuColors.slateAccent
                )
            }

            NeumorphicProgressBar(
                progress = summary.debtToIncomeRatio.toFloat().coerceIn(0f, 1f),
                fillColor = if (summary.debtToIncomeRatio > 0.4) neuColors.coral else neuColors.slateAccent
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SymbolAwareText(
                    text = "${strings.debtsOwedShort}: ${
                        LocaleNumberFormatter.formatCurrency(
                            amountE4 = summary.totalDebtsOwedE4,
                            currencyIso = activeIso,
                            preferences = prefs
                        )
                    }",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neuColors.coral
                )
                SymbolAwareText(
                    text = "${strings.loansReceivableShort}: ${
                        LocaleNumberFormatter.formatCurrency(
                            amountE4 = summary.totalLoansReceivableE4,
                            currencyIso = activeIso,
                            preferences = prefs
                        )
                    }",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neuColors.emerald
                )
            }
        }
    }
}

@Composable
private fun DashboardWalletsCard(
    uiState: DashboardUiState,
    onOpenWallets: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences
    val summary = uiState.summary
    val activeIso = uiState.activeCurrencyIso.ifBlank { prefs.primaryCurrencyIso }

    NeumorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenWallets)
            .testTag("dashboard_wallets_card"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = neuColors.slateAccent,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = strings.walletsTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = neuColors.textPrimary
                    )
                    Text(
                        text = "${summary.walletsCount} • ${strings.totalWalletsBalance}",
                        style = MaterialTheme.typography.bodySmall,
                        color = neuColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SymbolAwareText(
                    text = LocaleNumberFormatter.formatCurrency(
                        amountE4 = summary.totalWalletBalancesE4,
                        currencyIso = activeIso,
                        preferences = prefs
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (summary.totalWalletBalancesE4 >= 0L) neuColors.emerald else neuColors.coral
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = strings.viewAll,
                    tint = neuColors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DashboardWalletSetupPromptCard(
    onOpenWallets: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current

    NeumorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_wallet_setup_prompt"),
        surfaceColor = neuColors.surfaceElevated,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = neuColors.slateAccent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = strings.onboarding.dashboardSetupWalletTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = neuColors.textPrimary
                )
            }
            Text(
                text = strings.onboarding.dashboardSetupWalletSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = neuColors.textSecondary
            )
            NeumorphicReliefButton(
                text = strings.onboarding.dashboardSetupWalletAction,
                icon = Icons.Rounded.AccountBalanceWallet,
                accentColor = neuColors.slateAccent,
                contentColor = neuColors.surfaceElevated,
                onClick = onOpenWallets,
                modifier = Modifier.fillMaxWidth(),
                testTag = "dashboard_create_wallet_cta"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecondaryCurrenciesCard(
    uiState: DashboardUiState,
    onSelectCurrency: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = strings.secondaryBalancesLabel,
                style = MaterialTheme.typography.titleMedium,
                color = neuColors.textPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.summary.secondaryCurrencyBalancesE4.forEach { (iso, balance) ->
                    val info = CurrencyCatalog.findByIso(iso)
                    val formatted = LocaleNumberFormatter.formatCurrency(
                        amountE4 = balance,
                        currencyIso = iso,
                        preferences = prefs
                    )
                    NeumorphicCategoryPill(
                        label = "${info.flag} $iso: $formatted",
                        selected = true,
                        selectedColor = if (balance >= 0) neuColors.emerald else neuColors.coral,
                        onClick = { onSelectCurrency(iso) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopCategoriesCard(uiState: DashboardUiState) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences
    val activeIso = uiState.activeCurrencyIso.ifBlank { prefs.primaryCurrencyIso }

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = strings.topExpenseCategories,
                style = MaterialTheme.typography.titleMedium,
                color = neuColors.textPrimary
            )
            uiState.summary.topExpenseCategories.forEach { breakdown ->
                val catColor = Color(breakdown.category.colorHex)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = CategoryIconRegistry.resolveIcon(breakdown.category.iconKey),
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = breakdown.category.localizedName(prefs.language),
                                style = MaterialTheme.typography.bodyMedium,
                                color = neuColors.textSecondary
                            )
                        }
                        SymbolAwareText(
                            text = LocaleNumberFormatter.formatCurrency(
                                amountE4 = breakdown.amountE4,
                                currencyIso = activeIso,
                                preferences = prefs
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = neuColors.textPrimary
                        )
                    }
                    NeumorphicProgressBar(
                        progress = breakdown.shareFraction,
                        fillColor = catColor,
                        height = 9.dp
                    )
                }
            }
        }
    }
}
