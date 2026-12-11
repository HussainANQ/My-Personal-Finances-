package com.example.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.core.data.local.entity.CategoryType
import com.example.core.data.local.entity.DebtType
import com.example.core.data.local.entity.ExpenseEntity
import com.example.core.data.local.entity.WalletMovementType
import com.example.core.data.local.entity.WalletType
import com.example.core.data.preferences.UserPreferences
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.WindowWidthBucket
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.designsystem.softDropShadow
import com.example.core.designsystem.widthBucketFor
import com.example.core.i18n.LocalAppStrings
import com.example.feature.dashboard.DashboardScreen
import com.example.feature.debts.AddEditDebtScreen
import com.example.feature.debts.DebtsScreen
import com.example.feature.settings.AddEditCategoryScreen
import com.example.feature.settings.AppShellViewModel
import com.example.feature.settings.OnboardingScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.transactions.AddEditExpenseScreen
import com.example.feature.transactions.AddEditIncomeScreen
import com.example.feature.transactions.TransactionsScreen
import com.example.feature.wallets.AddEditWalletScreen
import com.example.feature.wallets.WalletTransferScreen
import com.example.feature.wallets.WalletsScreen
import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation Compose route keys serialized via `kotlinx.serialization`.
 */
@Serializable
data object DashboardRoute

@Serializable
data object TransactionsRoute

@Serializable
data object DebtsRoute

@Serializable
data object WalletsRoute

@Serializable
data object SettingsRoute

@Serializable
data class AddEditIncomeRoute(val incomeId: Long? = null)

@Serializable
data class AddEditExpenseRoute(val expenseId: Long? = null)

@Serializable
data class AddEditDebtRoute(
    val debtId: Long? = null,
    val initialType: String = DebtType.DEBT_OWED.name
)

@Serializable
data class AddEditCategoryRoute(
    val categoryId: Long? = null,
    val initialType: String = CategoryType.EXPENSE.name
)

@Serializable
data class AddEditWalletRoute(
    val walletId: Long? = null,
    val initialType: String = WalletType.CASH.name,
    val initialPlatform: String = ""
)

@Serializable
data class WalletTransferRoute(
    val walletId: Long? = null,
    val initialMovementType: String = WalletMovementType.RECEIVE.name
)

private data class TopLevelDestination<T : Any>(
    val route: T,
    val labelProvider: @Composable () -> String,
    val icon: ImageVector,
    val testTag: String
)

/**
 * Adaptive Navigation Shell hosting the first-run Currency Setup gate, Top-Level tabs
 * (Overview, Ledger, Debts, Settings) with context-aware Floating Action Buttons, and
 * full-screen Add/Edit destinations for Income, Expenses, Debts, and Categories.
 */
@Composable
fun FinanceAppShell(
    preferences: UserPreferences,
    trashedExpenses: List<ExpenseEntity>,
    shellViewModel: AppShellViewModel
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val destinations = listOf(
        TopLevelDestination(DashboardRoute, { strings.navDashboard }, Icons.Rounded.Dashboard, "nav_dashboard"),
        TopLevelDestination(TransactionsRoute, { strings.navTransactions }, Icons.AutoMirrored.Rounded.ReceiptLong, "nav_transactions"),
        TopLevelDestination(WalletsRoute, { strings.navWallets }, Icons.Rounded.AccountBalanceWallet, "nav_wallets"),
        TopLevelDestination(DebtsRoute, { strings.navDebts }, Icons.Rounded.AccountBalance, "nav_debts")
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    var fabExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(currentDestination) {
        fabExpanded = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val isDashboard = currentDestination?.hasRoute(DashboardRoute::class) == true
    val isTransactions = currentDestination?.hasRoute(TransactionsRoute::class) == true
    val isWallets = currentDestination?.hasRoute(WalletsRoute::class) == true
    val isDebts = currentDestination?.hasRoute(DebtsRoute::class) == true
    val isTopLevelDestination = isDashboard || isTransactions || isWallets || isDebts

    fun navigateTopLevel(route: Any) {
        fabExpanded = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openSettings() {
        fabExpanded = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        navController.navigate(SettingsRoute) {
            launchSingleTop = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clearFocusOnTapOutside()
    ) {
        val widthBucket = widthBucketFor(maxWidth)
        val useRail = widthBucket != WindowWidthBucket.COMPACT

        CompositionLocalProvider(LocalWindowWidthBucket provides widthBucket) {
            if (!preferences.isLoaded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(neuColors.background)
                )
            } else if (!preferences.isOnboardingCompleted || !preferences.isCurrencyConfigured) {
                OnboardingScreen(
                    preferences = preferences,
                    onSelectLanguage = shellViewModel::setLanguage,
                    onSelectTheme = shellViewModel::setThemePreference,
                    onSelectDigitStyle = shellViewModel::setDigitStyle,
                    onSelectDecimalPlaces = shellViewModel::setDecimalPlaces,
                    onSetGroupingEnabled = shellViewModel::setGroupingEnabled,
                    onSelectSymbolPosition = shellViewModel::setCurrencySymbolPosition,
                    onSelectSignPosition = shellViewModel::setSignPosition,
                    onSelectFirstDay = shellViewModel::setFirstDayOfWeek,
                    onComplete = shellViewModel::completeOnboardingWithOptionalWallet
                )
            } else {
                Scaffold(
                    containerColor = neuColors.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    floatingActionButton = {
                        when {
                            isDashboard || isTransactions -> {
                                ExpandableFinanceFab(
                                    expanded = fabExpanded,
                                    onToggle = { fabExpanded = !fabExpanded },
                                    onAddIncome = {
                                        fabExpanded = false
                                        navController.navigate(AddEditIncomeRoute(null))
                                    },
                                    onAddExpense = {
                                        fabExpanded = false
                                        navController.navigate(AddEditExpenseRoute(null))
                                    }
                                )
                            }
                            isWallets -> {
                                ExpandableWalletsFab(
                                    expanded = fabExpanded,
                                    onToggle = { fabExpanded = !fabExpanded },
                                    onAddWallet = {
                                        fabExpanded = false
                                        navController.navigate(AddEditWalletRoute())
                                    },
                                    onReceive = {
                                        fabExpanded = false
                                        navController.navigate(
                                            WalletTransferRoute(initialMovementType = WalletMovementType.RECEIVE.name)
                                        )
                                    },
                                    onSend = {
                                        fabExpanded = false
                                        navController.navigate(
                                            WalletTransferRoute(initialMovementType = WalletMovementType.SEND.name)
                                        )
                                    },
                                    onTransfer = {
                                        fabExpanded = false
                                        navController.navigate(
                                            WalletTransferRoute(initialMovementType = WalletMovementType.TRANSFER.name)
                                        )
                                    },
                                    onExchange = {
                                        fabExpanded = false
                                        navController.navigate(
                                            WalletTransferRoute(initialMovementType = WalletMovementType.EXCHANGE.name)
                                        )
                                    }
                                )
                            }
                            isDebts -> {
                                FloatingActionButton(
                                    onClick = {
                                        navController.navigate(
                                            AddEditDebtRoute(
                                                debtId = null,
                                                initialType = DebtType.DEBT_OWED.name
                                            )
                                        )
                                    },
                                    shape = CircleShape,
                                    containerColor = neuColors.slateAccent,
                                    contentColor = neuColors.surfaceElevated,
                                    modifier = Modifier.testTag("add_debt_fab")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = strings.addDebtOrLoan
                                    )
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail && isTopLevelDestination) {
                            NavigationBar(
                                containerColor = neuColors.surface,
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .softDropShadow(cornerRadius = 0.dp, offset = 3.dp, blurRadius = 8.dp)
                            ) {
                                destinations.forEach { dest ->
                                    val selected = currentDestination.hasRoute(dest.route::class) == true
                                    val label = dest.labelProvider()
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = { Icon(dest.icon, contentDescription = label) },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = neuColors.slateAccent,
                                            selectedTextColor = neuColors.slateAccent,
                                            indicatorColor = neuColors.slateAccentContainer,
                                            unselectedIconColor = neuColors.textMuted,
                                            unselectedTextColor = neuColors.textMuted
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail && isTopLevelDestination) {
                            NavigationRail(containerColor = neuColors.surface) {
                                destinations.forEach { dest ->
                                    val selected = currentDestination.hasRoute(dest.route::class) == true
                                    val label = dest.labelProvider()
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = { Icon(dest.icon, contentDescription = label) },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = neuColors.slateAccent,
                                            selectedTextColor = neuColors.slateAccent,
                                            indicatorColor = neuColors.slateAccentContainer,
                                            unselectedIconColor = neuColors.textMuted,
                                            unselectedTextColor = neuColors.textMuted
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = DashboardRoute,
                            enterTransition = {
                                fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.98f, animationSpec = tween(240, easing = FastOutSlowInEasing))
                            },
                            exitTransition = {
                                fadeOut(tween(180, easing = FastOutSlowInEasing))
                            },
                            popEnterTransition = {
                                fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.985f, animationSpec = tween(220, easing = FastOutSlowInEasing))
                            },
                            popExitTransition = {
                                fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                    scaleOut(targetScale = 0.98f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            composable<DashboardRoute> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    DashboardScreen(
                                        snackbarHostState = snackbarHostState,
                                        onOpenWallets = { navigateTopLevel(WalletsRoute) },
                                        onOpenSettings = { openSettings() }
                                    )
                                }
                            }
                            composable<TransactionsRoute> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    TransactionsScreen(
                                        snackbarHostState = snackbarHostState,
                                        onOpenSettings = { openSettings() },
                                        onEditIncome = { incomeId ->
                                            navController.navigate(AddEditIncomeRoute(incomeId))
                                        },
                                        onEditExpense = { expenseId ->
                                            navController.navigate(AddEditExpenseRoute(expenseId))
                                        }
                                    )
                                }
                            }
                            composable<WalletsRoute> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    WalletsScreen(
                                        snackbarHostState = snackbarHostState,
                                        onOpenSettings = { openSettings() },
                                        onQuickCreateWallet = { type, platform ->
                                            navController.navigate(
                                                AddEditWalletRoute(
                                                    walletId = null,
                                                    initialType = type.name,
                                                    initialPlatform = platform
                                                )
                                            )
                                        },
                                        onEditWallet = { walletId ->
                                            navController.navigate(AddEditWalletRoute(walletId = walletId))
                                        },
                                        onLaunchTransfer = { walletId, movementType ->
                                            navController.navigate(
                                                WalletTransferRoute(
                                                    walletId = walletId,
                                                    initialMovementType = movementType.name
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                            composable<DebtsRoute> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    DebtsScreen(
                                        snackbarHostState = snackbarHostState,
                                        onOpenSettings = { openSettings() },
                                        onEditDebt = { debt ->
                                            navController.navigate(
                                                AddEditDebtRoute(
                                                    debtId = debt.id,
                                                    initialType = debt.type.name
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                            composable<SettingsRoute> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    SettingsScreen(
                                        shellViewModel = shellViewModel,
                                        snackbarHostState = snackbarHostState,
                                        onNavigateBack = { navController.popBackStack() },
                                        onAddCategory = { categoryType ->
                                            navController.navigate(
                                                AddEditCategoryRoute(
                                                    categoryId = null,
                                                    initialType = categoryType.name
                                                )
                                            )
                                        },
                                        onEditCategory = { category ->
                                            navController.navigate(
                                                AddEditCategoryRoute(
                                                    categoryId = category.id,
                                                    initialType = category.type.name
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                            composable<AddEditIncomeRoute> { backStackEntry ->
                                val route = backStackEntry.toRoute<AddEditIncomeRoute>()
                                AddEditIncomeScreen(
                                    incomeId = route.incomeId,
                                    onNavigateBack = { navController.popBackStack() },
                                    onCreateWallet = { navController.navigate(AddEditWalletRoute()) }
                                )
                            }
                            composable<AddEditExpenseRoute> { backStackEntry ->
                                val route = backStackEntry.toRoute<AddEditExpenseRoute>()
                                AddEditExpenseScreen(
                                    expenseId = route.expenseId,
                                    onNavigateBack = { navController.popBackStack() },
                                    onCreateWallet = { navController.navigate(AddEditWalletRoute()) }
                                )
                            }
                            composable<AddEditDebtRoute> { backStackEntry ->
                                val route = backStackEntry.toRoute<AddEditDebtRoute>()
                                val debtType = runCatching { DebtType.valueOf(route.initialType) }
                                    .getOrDefault(DebtType.DEBT_OWED)
                                AddEditDebtScreen(
                                    debtId = route.debtId,
                                    initialType = debtType,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            composable<AddEditCategoryRoute> { backStackEntry ->
                                val route = backStackEntry.toRoute<AddEditCategoryRoute>()
                                val catType = runCatching { CategoryType.valueOf(route.initialType) }
                                    .getOrDefault(CategoryType.EXPENSE)
                                AddEditCategoryScreen(
                                    categoryId = route.categoryId,
                                    initialType = catType,
                                    shellViewModel = shellViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            composable<AddEditWalletRoute> { backStackEntry ->
                                val route = backStackEntry.toRoute<AddEditWalletRoute>()
                                val walletType = runCatching { WalletType.valueOf(route.initialType) }
                                    .getOrDefault(WalletType.CASH)
                                AddEditWalletScreen(
                                    walletId = route.walletId,
                                    initialType = walletType,
                                    initialPlatform = route.initialPlatform,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            composable<WalletTransferRoute> { backStackEntry ->
                                val route = backStackEntry.toRoute<WalletTransferRoute>()
                                val movementType = runCatching {
                                    WalletMovementType.valueOf(route.initialMovementType)
                                }.getOrDefault(WalletMovementType.RECEIVE)
                                WalletTransferScreen(
                                    initialWalletId = route.walletId,
                                    initialMovementType = movementType,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableFinanceFab(
    expanded: Boolean,
    onToggle: () -> Unit,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        label = "fab_rotation"
    )

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExtendedFloatingActionButton(
                    onClick = onAddIncome,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = strings.addIncome,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = neuColors.emerald,
                    contentColor = neuColors.surfaceElevated,
                    modifier = Modifier.testTag("fab_add_income")
                )
                ExtendedFloatingActionButton(
                    onClick = onAddExpense,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = strings.addExpense,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = neuColors.coral,
                    contentColor = neuColors.surfaceElevated,
                    modifier = Modifier.testTag("fab_add_expense")
                )
            }
        }

        FloatingActionButton(
            onClick = onToggle,
            shape = CircleShape,
            containerColor = neuColors.slateAccent,
            contentColor = neuColors.surfaceElevated,
            modifier = Modifier.testTag("expandable_transaction_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = strings.addActionDesc,
                modifier = Modifier.rotate(iconRotation)
            )
        }
    }
}

@Composable
private fun ExpandableWalletsFab(
    expanded: Boolean,
    onToggle: () -> Unit,
    onAddWallet: () -> Unit,
    onReceive: () -> Unit,
    onSend: () -> Unit,
    onTransfer: () -> Unit,
    onExchange: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        label = "wallet_fab_rotation"
    )

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExtendedFloatingActionButton(
                    onClick = onAddWallet,
                    icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                    text = { Text(strings.addWallet, fontWeight = FontWeight.SemiBold) },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = neuColors.slateAccent,
                    contentColor = neuColors.surfaceElevated,
                    modifier = Modifier.testTag("fab_add_wallet")
                )
                ExtendedFloatingActionButton(
                    onClick = onReceive,
                    icon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                    text = { Text(strings.receiveMoney, fontWeight = FontWeight.SemiBold) },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = neuColors.emerald,
                    contentColor = neuColors.surfaceElevated,
                    modifier = Modifier.testTag("fab_wallet_receive")
                )
                ExtendedFloatingActionButton(
                    onClick = onSend,
                    icon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                    text = { Text(strings.sendMoney, fontWeight = FontWeight.SemiBold) },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = neuColors.coral,
                    contentColor = neuColors.surfaceElevated,
                    modifier = Modifier.testTag("fab_wallet_send")
                )
                ExtendedFloatingActionButton(
                    onClick = onTransfer,
                    icon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                    text = { Text(strings.transferMoney, fontWeight = FontWeight.SemiBold) },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = neuColors.surfaceElevated,
                    contentColor = neuColors.textPrimary,
                    modifier = Modifier.testTag("fab_wallet_transfer")
                )
                ExtendedFloatingActionButton(
                    onClick = onExchange,
                    icon = { Icon(Icons.Rounded.CurrencyExchange, contentDescription = null) },
                    text = { Text(strings.exchange.exchangeMoney, fontWeight = FontWeight.SemiBold) },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = neuColors.slateAccentContainer,
                    contentColor = neuColors.slateAccent,
                    modifier = Modifier.testTag("fab_wallet_exchange")
                )
            }
        }

        FloatingActionButton(
            onClick = onToggle,
            shape = CircleShape,
            containerColor = neuColors.slateAccent,
            contentColor = neuColors.surfaceElevated,
            modifier = Modifier.testTag("expandable_wallets_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = strings.addActionDesc,
                modifier = Modifier.rotate(iconRotation)
            )
        }
    }
}
