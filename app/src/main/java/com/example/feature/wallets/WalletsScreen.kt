package com.example.feature.wallets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.entity.WalletMovementType
import com.example.core.data.local.entity.WalletTransferEntity
import com.example.core.data.local.entity.WalletType
import com.example.core.data.preferences.UserPreferences
import com.example.core.data.repository.WalletWithBalance
import com.example.core.designsystem.CompactSegmentedBar
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicCategoryPill
import com.example.core.designsystem.NeumorphicEmptyState
import com.example.core.designsystem.NeumorphicIconButton
import com.example.core.designsystem.NeumorphicInsetTextField
import com.example.core.designsystem.NeumorphicOverflowMenuButton
import com.example.core.designsystem.OverflowMenuAction
import com.example.core.designsystem.SegmentedOption
import com.example.core.designsystem.SymbolAwareText
import com.example.core.designsystem.WalletAvatarBadge
import com.example.core.designsystem.WindowWidthBucket
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.designsystem.clearFocusWhenTappedOutsideBounds
import com.example.core.designsystem.softDropShadow
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter

/**
 * Adaptive Wallets & Accounts Ledger screen enabling users to manage Cash, Bank Accounts, and
 * Digital Wallets supporting all configured currencies, with custom image icons and offline
 * Receive / Send / Wallet-to-Wallet Transfer logs.
 */
@Composable
fun WalletsScreen(
    snackbarHostState: SnackbarHostState,
    onQuickCreateWallet: (WalletType, String) -> Unit,
    onEditWallet: (Long) -> Unit,
    onLaunchTransfer: (walletId: Long?, movementType: WalletMovementType) -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: WalletsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current
    val prefs = uiState.preferences

    var selectedWalletId by remember { mutableStateOf<Long?>(null) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var searchFieldBounds by remember { mutableStateOf<Rect?>(null) }

    val inspectedWallet = remember(uiState.filteredWallets, selectedWalletId) {
        uiState.filteredWallets.firstOrNull { it.wallet.id == selectedWalletId }
            ?: uiState.filteredWallets.firstOrNull()
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WalletsUiEffect.WalletSaved -> snackbarHostState.showSnackbar(strings.walletSavedMessage)
                WalletsUiEffect.WalletDeleted -> snackbarHostState.showSnackbar(strings.walletDeletedMessage)
                WalletsUiEffect.TransferSaved -> snackbarHostState.showSnackbar(strings.transferSavedMessage)
                WalletsUiEffect.TransferDeleted -> snackbarHostState.showSnackbar(strings.transferDeletedMessage)
                WalletsUiEffect.ValidationRequired -> snackbarHostState.showSnackbar(strings.validationRequiredError)
                WalletsUiEffect.ValidationPositiveAmount -> snackbarHostState.showSnackbar(strings.validationPositiveAmountError)
                WalletsUiEffect.ValidationDifferentWallet -> snackbarHostState.showSnackbar(strings.transferDifferentWalletError)
                WalletsUiEffect.ValidationInsufficientBalance -> snackbarHostState.showSnackbar(strings.insufficientWalletBalanceError)
                WalletsUiEffect.ValidationSameCurrency -> snackbarHostState.showSnackbar(strings.exchange.differentCurrenciesError)
                WalletsUiEffect.ValidationPositiveExchangeRate -> snackbarHostState.showSnackbar(strings.exchange.positiveExchangeRateError)
                WalletsUiEffect.DuplicateWalletName -> snackbarHostState.showSnackbar(strings.duplicateWalletNameError)
                WalletsUiEffect.DuplicateWalletColor -> snackbarHostState.showSnackbar(strings.duplicateWalletColorError)
                WalletsUiEffect.DuplicateWalletIcon -> snackbarHostState.showSnackbar(strings.duplicateWalletIconError)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(neuColors.background)
            .clearFocusWhenTappedOutsideBounds(
                isFocused = isSearchFocused,
                anchorBoundsInWindow = searchFieldBounds
            )
            .clearFocusOnTapOutside()
    ) {
        WalletsTopAppBar(
            searchQuery = uiState.searchQuery,
            onSearchChange = { viewModel.onEvent(WalletsUiEvent.SearchQueryChanged(it)) },
            onSearchFocusChanged = { isSearchFocused = it },
            onSearchFieldBoundsChanged = { searchFieldBounds = it },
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
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "wallets_summary_left") {
                        WalletsSummaryCard(
                            uiState = uiState,
                            onSelectCurrency = { viewModel.onEvent(WalletsUiEvent.SelectCurrency(it)) }
                        )
                    }
                    item(key = "wallets_filters_left") {
                        WalletsFiltersBar(
                            uiState = uiState,
                            onSelectType = { viewModel.onEvent(WalletsUiEvent.SelectTypeFilter(it)) },
                            onSelectCurrency = { viewModel.onEvent(WalletsUiEvent.SelectCurrency(it)) }
                        )
                    }
                    if (uiState.filteredWallets.isEmpty()) {
                        item(key = "wallets_empty_left") {
                            WalletsEmptyStateBlock(onQuickCreateWallet = onQuickCreateWallet)
                        }
                    } else {
                        items(uiState.filteredWallets, key = { it.wallet.id }) { wb ->
                            WalletCard(
                                walletWithBalance = wb,
                                activeCurrencyIso = uiState.summaryCurrencyIso,
                                availableCurrencies = uiState.availableCurrencyIsos,
                                preferences = prefs,
                                isSelected = inspectedWallet?.wallet?.id == wb.wallet.id,
                                onSelect = { selectedWalletId = wb.wallet.id },
                                onReceive = { onLaunchTransfer(wb.wallet.id, WalletMovementType.RECEIVE) },
                                onSend = { onLaunchTransfer(wb.wallet.id, WalletMovementType.SEND) },
                                onTransfer = { onLaunchTransfer(wb.wallet.id, WalletMovementType.TRANSFER) },
                                onExchange = { onLaunchTransfer(wb.wallet.id, WalletMovementType.EXCHANGE) },
                                onEdit = { onEditWallet(wb.wallet.id) },
                                onDelete = { viewModel.onEvent(WalletsUiEvent.DeleteWallet(wb.wallet.id)) }
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(88.dp)) }
                }

                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (inspectedWallet != null) {
                        val walletTransfers = uiState.filteredTransfers.filter {
                            it.walletId == inspectedWallet.wallet.id ||
                                it.destinationWalletId == inspectedWallet.wallet.id
                        }
                        WalletDetailPane(
                            walletWithBalance = inspectedWallet,
                            activeCurrencyIso = uiState.summaryCurrencyIso,
                            availableCurrencies = uiState.availableCurrencyIsos,
                            transfers = walletTransfers,
                            walletsById = uiState.walletsById,
                            preferences = prefs,
                            onReceive = { onLaunchTransfer(inspectedWallet.wallet.id, WalletMovementType.RECEIVE) },
                            onSend = { onLaunchTransfer(inspectedWallet.wallet.id, WalletMovementType.SEND) },
                            onTransfer = { onLaunchTransfer(inspectedWallet.wallet.id, WalletMovementType.TRANSFER) },
                            onExchange = { onLaunchTransfer(inspectedWallet.wallet.id, WalletMovementType.EXCHANGE) },
                            onDeleteTransfer = { viewModel.onEvent(WalletsUiEvent.DeleteTransfer(it)) }
                        )
                    } else {
                        NeumorphicEmptyState(
                            title = strings.recentWalletActivity,
                            subtitle = strings.noWalletActivityYet
                        )
                    }
                    Spacer(modifier = Modifier.height(88.dp))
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
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "wallets_summary") {
                        WalletsSummaryCard(
                            uiState = uiState,
                            onSelectCurrency = { viewModel.onEvent(WalletsUiEvent.SelectCurrency(it)) }
                        )
                    }
                    item(key = "wallets_filters") {
                        WalletsFiltersBar(
                            uiState = uiState,
                            onSelectType = { viewModel.onEvent(WalletsUiEvent.SelectTypeFilter(it)) },
                            onSelectCurrency = { viewModel.onEvent(WalletsUiEvent.SelectCurrency(it)) }
                        )
                    }
                    if (uiState.filteredWallets.isEmpty()) {
                        item(key = "wallets_empty") {
                            WalletsEmptyStateBlock(onQuickCreateWallet = onQuickCreateWallet)
                        }
                    } else {
                        items(uiState.filteredWallets, key = { it.wallet.id }) { wb ->
                            WalletCard(
                                walletWithBalance = wb,
                                activeCurrencyIso = uiState.summaryCurrencyIso,
                                availableCurrencies = uiState.availableCurrencyIsos,
                                preferences = prefs,
                                isSelected = false,
                                onSelect = null,
                                onReceive = { onLaunchTransfer(wb.wallet.id, WalletMovementType.RECEIVE) },
                                onSend = { onLaunchTransfer(wb.wallet.id, WalletMovementType.SEND) },
                                onTransfer = { onLaunchTransfer(wb.wallet.id, WalletMovementType.TRANSFER) },
                                onExchange = { onLaunchTransfer(wb.wallet.id, WalletMovementType.EXCHANGE) },
                                onEdit = { onEditWallet(wb.wallet.id) },
                                onDelete = { viewModel.onEvent(WalletsUiEvent.DeleteWallet(wb.wallet.id)) }
                            )
                        }
                    }

                    if (uiState.wallets.isNotEmpty()) {
                        item(key = "wallets_activity_header") {
                            Text(
                                text = strings.recentWalletActivity,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = neuColors.textPrimary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        if (uiState.filteredTransfers.isEmpty()) {
                            item(key = "wallets_activity_empty") {
                                NeumorphicCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    surfaceColor = neuColors.surfaceRecessed,
                                    contentPadding = PaddingValues(16.dp)
                                ) {
                                    Text(
                                        text = strings.noWalletActivityYet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = neuColors.textSecondary
                                    )
                                }
                            }
                        } else {
                            items(uiState.filteredTransfers.take(25), key = { "tr_${it.id}" }) { tr ->
                                WalletTransferActivityCard(
                                    transfer = tr,
                                    walletsById = uiState.walletsById,
                                    preferences = prefs,
                                    onDelete = { viewModel.onEvent(WalletsUiEvent.DeleteTransfer(tr.id)) }
                                )
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(88.dp)) }
                }
            }
        }
    }
}

@Composable
private fun WalletsTopAppBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSearchFocusChanged: (Boolean) -> Unit,
    onSearchFieldBoundsChanged: (Rect?) -> Unit,
    onOpenSettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    var isSearchExpanded by rememberSaveable { mutableStateOf(searchQuery.isNotEmpty()) }
    var shouldRequestFocus by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    DisposableEffect(Unit) {
        onDispose {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            onSearchFocusChanged(false)
        }
    }

    LaunchedEffect(Unit) {
        if (searchQuery.isEmpty()) {
            isSearchExpanded = false
            onSearchFocusChanged(false)
            onSearchFieldBoundsChanged(null)
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotEmpty()) {
            isSearchExpanded = true
        }
    }

    LaunchedEffect(isSearchExpanded, shouldRequestFocus) {
        if (isSearchExpanded && shouldRequestFocus) {
            searchFocusRequester.requestFocus()
            shouldRequestFocus = false
        } else if (!isSearchExpanded) {
            onSearchFocusChanged(false)
            onSearchFieldBoundsChanged(null)
        }
    }

    BackHandler(enabled = isSearchExpanded) {
        onSearchChange("")
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onSearchFocusChanged(false)
        isSearchExpanded = false
    }

    Surface(
        color = neuColors.background,
        modifier = Modifier
            .fillMaxWidth()
            .softDropShadow(cornerRadius = 0.dp, offset = 3.dp, blurRadius = 8.dp, surfaceColor = neuColors.background)
    ) {
        AnimatedContent(
            targetState = isSearchExpanded,
            label = "wallets_app_bar_search"
        ) { expanded ->
            if (expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeumorphicIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.close,
                        size = 44.dp,
                        onClick = {
                            onSearchChange("")
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onSearchFocusChanged(false)
                            isSearchExpanded = false
                        },
                        testTag = "wallets_search_close"
                    )
                    NeumorphicInsetTextField(
                        value = searchQuery,
                        onValueChange = { onSearchChange(it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)) },
                        placeholder = strings.searchWalletsPlaceholder,
                        leadingIcon = Icons.Rounded.Search,
                        maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                        showCounter = false,
                        trailingContent = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.clearSearch,
                                        tint = neuColors.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        imeAction = ImeAction.Search,
                        fieldModifier = Modifier
                            .focusRequester(searchFocusRequester)
                            .onFocusChanged { onSearchFocusChanged(it.isFocused) },
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { onSearchFieldBoundsChanged(it.boundsInWindow()) },
                        testTag = "wallets_search_input"
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.walletsTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeumorphicIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = strings.searchWalletsPlaceholder,
                            size = 40.dp,
                            onClick = {
                                shouldRequestFocus = true
                                isSearchExpanded = true
                            },
                            testTag = "wallets_search_toggle"
                        )
                        NeumorphicIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = strings.navSettings,
                            size = 40.dp,
                            onClick = onOpenSettings,
                            testTag = "wallets_settings_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletsSummaryCard(
    uiState: WalletsUiState,
    onSelectCurrency: (String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences
    val summaryIso = uiState.summaryCurrencyIso.ifBlank { prefs.primaryCurrencyIso }
    val summaryInfo = CurrencyCatalog.findByIso(summaryIso)

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.totalWalletsBalance} (${summaryInfo.flag} ${summaryInfo.iso})",
                    style = MaterialTheme.typography.labelLarge,
                    color = neuColors.textSecondary
                )
                if (uiState.selectedCurrencyIso != null) {
                    Text(
                        text = strings.allCurrencies,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = neuColors.slateAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectCurrency(null) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            SymbolAwareText(
                text = LocaleNumberFormatter.formatCurrency(
                    amountE4 = uiState.totalBalanceInSummaryCurrencyE4,
                    currencyIso = summaryIso,
                    preferences = prefs
                ),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = if (uiState.totalBalanceInSummaryCurrencyE4 >= 0L) neuColors.emerald else neuColors.coral
            )
            if (uiState.otherCurrencyWalletTotalsE4.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.otherCurrencyWalletTotalsE4.forEach { (iso, bal) ->
                        val info = CurrencyCatalog.findByIso(iso)
                        NeumorphicCategoryPill(
                            label = "${info.flag} ${LocaleNumberFormatter.formatCurrency(bal, iso, prefs)}",
                            selected = true,
                            selectedColor = neuColors.slateAccent,
                            onClick = { onSelectCurrency(iso) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletsFiltersBar(
    uiState: WalletsUiState,
    onSelectType: (WalletType?) -> Unit,
    onSelectCurrency: (String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val prefs = uiState.preferences
    var currencyMenuExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CompactSegmentedBar(
            options = listOf(
                SegmentedOption(null, strings.allWalletsFilter, neuColors.slateAccent, "wallet_filter_all"),
                SegmentedOption(WalletType.CASH, strings.walletTypeCash, neuColors.emerald, "wallet_filter_cash"),
                SegmentedOption(WalletType.BANK_ACCOUNT, strings.walletTypeBank, neuColors.slateAccent, "wallet_filter_bank"),
                SegmentedOption(WalletType.DIGITAL_WALLET, strings.walletTypeDigital, Color(0xFF6366F1), "wallet_filter_digital")
            ),
            selected = uiState.selectedTypeFilter,
            onSelect = onSelectType
        )

        if (uiState.availableCurrencyIsos.size > 1) {
            val activeInfo = uiState.selectedCurrencyIso?.let { CurrencyCatalog.findByIso(it) }
            Box {
                NeumorphicCategoryPill(
                    label = activeInfo?.let { "${it.flag} ${it.iso}" } ?: strings.allCurrencies,
                    icon = if (activeInfo == null) Icons.Rounded.CurrencyExchange else null,
                    selected = uiState.selectedCurrencyIso != null,
                    selectedColor = neuColors.slateAccent,
                    onClick = { currencyMenuExpanded = true },
                    testTag = "wallets_currency_filter"
                )
                DropdownMenu(
                    expanded = currencyMenuExpanded,
                    onDismissRequest = { currencyMenuExpanded = false },
                    containerColor = neuColors.surfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.allCurrencies, color = neuColors.textPrimary) },
                        onClick = {
                            currencyMenuExpanded = false
                            onSelectCurrency(null)
                        }
                    )
                    uiState.availableCurrencyIsos.forEach { iso ->
                        val info = CurrencyCatalog.findByIso(iso)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${info.flag} ${info.iso} (${info.localizedName(prefs.language)})",
                                    color = neuColors.textPrimary
                                )
                            },
                            onClick = {
                                currencyMenuExpanded = false
                                onSelectCurrency(iso)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletsEmptyStateBlock(
    onQuickCreateWallet: (WalletType, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeumorphicEmptyState(
            title = strings.noWalletsYetTitle,
            subtitle = strings.noWalletsYetSubtitle
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NeumorphicCategoryPill(
                label = strings.quickCashWallet,
                icon = Icons.Rounded.AccountBalanceWallet,
                selected = false,
                selectedColor = neuColors.emerald,
                onClick = { onQuickCreateWallet(WalletType.CASH, "") },
                testTag = "quick_create_cash_wallet"
            )
            NeumorphicCategoryPill(
                label = strings.quickBankWallet,
                icon = Icons.Rounded.AccountBalance,
                selected = false,
                selectedColor = neuColors.slateAccent,
                onClick = { onQuickCreateWallet(WalletType.BANK_ACCOUNT, "") },
                testTag = "quick_create_bank_wallet"
            )
            NeumorphicCategoryPill(
                label = strings.quickDigitalWallet,
                icon = Icons.Rounded.Smartphone,
                selected = false,
                selectedColor = Color(0xFF6366F1),
                onClick = { onQuickCreateWallet(WalletType.DIGITAL_WALLET, "") },
                testTag = "quick_create_digital_wallet"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletCard(
    walletWithBalance: WalletWithBalance,
    activeCurrencyIso: String,
    availableCurrencies: List<String>,
    preferences: UserPreferences,
    isSelected: Boolean,
    onSelect: (() -> Unit)?,
    onReceive: () -> Unit,
    onSend: () -> Unit,
    onTransfer: () -> Unit,
    onExchange: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val wallet = walletWithBalance.wallet
    val accent = Color(wallet.colorHex)
    val primaryIso = activeCurrencyIso.ifBlank { preferences.primaryCurrencyIso }
    val primaryBalance = walletWithBalance.balanceE4For(primaryIso)

    val typeLabel = when (wallet.walletType) {
        WalletType.CASH -> strings.walletTypeCash
        WalletType.BANK_ACCOUNT -> strings.walletTypeBank
        WalletType.DIGITAL_WALLET -> strings.walletTypeDigital
    }
    val subtitle = buildString {
        append(typeLabel)
        if (wallet.platformName.isNotBlank()) {
            append(" • ")
            append(wallet.platformName)
        }
    }

    val secondaryCurrencies = availableCurrencies.filter {
        !it.equals(primaryIso, ignoreCase = true)
    }

    val selectionMod = if (isSelected) {
        Modifier.border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
    } else {
        Modifier
    }

    NeumorphicCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(selectionMod)
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (onSelect != null) {
                    Modifier
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onSelect)
                } else {
                    Modifier
                }
            )
            .testTag("wallet_card_${wallet.id}"),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WalletAvatarBadge(wallet = wallet, size = 44.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = wallet.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
                SymbolAwareText(
                    text = LocaleNumberFormatter.formatCurrency(
                        amountE4 = primaryBalance,
                        currencyIso = primaryIso,
                        preferences = preferences
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (primaryBalance >= 0L) neuColors.emerald else neuColors.coral
                )
                NeumorphicOverflowMenuButton(
                    contentDescription = strings.moreActionsDesc,
                    useNeumorphicSurface = false,
                    testTag = "wallet_menu_${wallet.id}",
                    actions = listOf(
                        OverflowMenuAction(
                            label = strings.edit,
                            icon = Icons.Rounded.Edit,
                            testTag = "edit_wallet_${wallet.id}",
                            onClick = onEdit
                        ),
                        OverflowMenuAction(
                            label = strings.delete,
                            icon = Icons.Rounded.DeleteOutline,
                            isDestructive = true,
                            testTag = "delete_wallet_${wallet.id}",
                            onClick = onDelete
                        )
                    )
                )
            }

            if (secondaryCurrencies.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    secondaryCurrencies.forEach { iso ->
                        val info = CurrencyCatalog.findByIso(iso)
                        val bal = walletWithBalance.balanceE4For(iso)
                        SymbolAwareText(
                            text = "${info.flag} ${LocaleNumberFormatter.formatCurrency(bal, iso, preferences)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (bal >= 0L) neuColors.textSecondary else neuColors.coral,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(neuColors.surfaceRecessed.copy(alpha = 0.7f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeumorphicCategoryPill(
                        label = strings.receiveMoney,
                        icon = Icons.Rounded.ArrowDownward,
                        selected = false,
                        selectedColor = neuColors.emerald,
                        onClick = onReceive,
                        modifier = Modifier.weight(1f),
                        testTag = "wallet_receive_${wallet.id}"
                    )
                    NeumorphicCategoryPill(
                        label = strings.sendMoney,
                        icon = Icons.Rounded.ArrowUpward,
                        selected = false,
                        selectedColor = neuColors.coral,
                        onClick = onSend,
                        modifier = Modifier.weight(1f),
                        testTag = "wallet_send_${wallet.id}"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeumorphicCategoryPill(
                        label = strings.transferMoney,
                        icon = Icons.Rounded.SwapHoriz,
                        selected = false,
                        selectedColor = neuColors.slateAccent,
                        onClick = onTransfer,
                        modifier = Modifier.weight(1f),
                        testTag = "wallet_transfer_${wallet.id}"
                    )
                    NeumorphicCategoryPill(
                        label = strings.exchange.exchangeMoney,
                        icon = Icons.Rounded.CurrencyExchange,
                        selected = false,
                        selectedColor = Color(0xFF0EA5E9),
                        onClick = onExchange,
                        modifier = Modifier.weight(1f),
                        testTag = "wallet_exchange_${wallet.id}"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletDetailPane(
    walletWithBalance: WalletWithBalance,
    activeCurrencyIso: String,
    availableCurrencies: List<String>,
    transfers: List<WalletTransferEntity>,
    walletsById: Map<Long, WalletWithBalance>,
    preferences: UserPreferences,
    onReceive: () -> Unit,
    onSend: () -> Unit,
    onTransfer: () -> Unit,
    onExchange: () -> Unit,
    onDeleteTransfer: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val wallet = walletWithBalance.wallet
    val primaryIso = activeCurrencyIso.ifBlank { preferences.primaryCurrencyIso }
    val primaryBalance = walletWithBalance.balanceE4For(primaryIso)

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WalletAvatarBadge(wallet = wallet, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = wallet.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.textPrimary
                    )
                    if (wallet.platformName.isNotBlank()) {
                        Text(
                            text = wallet.platformName,
                            style = MaterialTheme.typography.bodySmall,
                            color = neuColors.textSecondary
                        )
                    }
                }
            }
            SymbolAwareText(
                text = LocaleNumberFormatter.formatCurrency(
                    amountE4 = primaryBalance,
                    currencyIso = primaryIso,
                    preferences = preferences
                ),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = if (primaryBalance >= 0L) neuColors.emerald else neuColors.coral
            )
            if (availableCurrencies.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableCurrencies
                        .filter { !it.equals(primaryIso, ignoreCase = true) }
                        .forEach { iso ->
                            val info = CurrencyCatalog.findByIso(iso)
                            val bal = walletWithBalance.balanceE4For(iso)
                            SymbolAwareText(
                                text = "${info.flag} ${LocaleNumberFormatter.formatCurrency(bal, iso, preferences)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (bal >= 0L) neuColors.textPrimary else neuColors.coral,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(neuColors.surfaceRecessed.copy(alpha = 0.7f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                }
            }
            if (wallet.notes.isNotBlank()) {
                Text(
                    text = wallet.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = neuColors.textSecondary
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeumorphicCategoryPill(
                        label = strings.receiveMoney,
                        icon = Icons.Rounded.ArrowDownward,
                        selected = false,
                        selectedColor = neuColors.emerald,
                        onClick = onReceive,
                        modifier = Modifier.weight(1f)
                    )
                    NeumorphicCategoryPill(
                        label = strings.sendMoney,
                        icon = Icons.Rounded.ArrowUpward,
                        selected = false,
                        selectedColor = neuColors.coral,
                        onClick = onSend,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeumorphicCategoryPill(
                        label = strings.transferMoney,
                        icon = Icons.Rounded.SwapHoriz,
                        selected = false,
                        selectedColor = neuColors.slateAccent,
                        onClick = onTransfer,
                        modifier = Modifier.weight(1f)
                    )
                    NeumorphicCategoryPill(
                        label = strings.exchange.exchangeMoney,
                        icon = Icons.Rounded.CurrencyExchange,
                        selected = false,
                        selectedColor = Color(0xFF0EA5E9),
                        onClick = onExchange,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    Text(
        text = strings.recentWalletActivity,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = neuColors.textPrimary
    )
    if (transfers.isEmpty()) {
        NeumorphicEmptyState(
            title = strings.recentWalletActivity,
            subtitle = strings.noWalletActivityYet
        )
    } else {
        transfers.forEach { tr ->
            WalletTransferActivityCard(
                transfer = tr,
                walletsById = walletsById,
                preferences = preferences,
                onDelete = { onDeleteTransfer(tr.id) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WalletTransferActivityCard(
    transfer: WalletTransferEntity,
    walletsById: Map<Long, WalletWithBalance>,
    preferences: UserPreferences,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val sourceWalletName = walletsById[transfer.walletId]?.wallet?.name ?: strings.selectWalletLabel
    val destWalletName = transfer.destinationWalletId?.let { walletsById[it]?.wallet?.name }

    val (icon, tint, titleText, signedAmount) = when (transfer.movementType) {
        WalletMovementType.RECEIVE -> Quadruple(
            Icons.Rounded.ArrowDownward,
            neuColors.emerald,
            listOfNotNull(
                strings.receiveMoney,
                transfer.counterpartyName.takeIf { it.isNotBlank() },
                sourceWalletName
            ).joinToString(" • "),
            transfer.amountE4
        )
        WalletMovementType.SEND -> Quadruple(
            Icons.Rounded.ArrowUpward,
            neuColors.coral,
            listOfNotNull(
                strings.sendMoney,
                transfer.counterpartyName.takeIf { it.isNotBlank() },
                sourceWalletName
            ).joinToString(" • "),
            -transfer.amountE4
        )
        WalletMovementType.TRANSFER -> Quadruple(
            Icons.Rounded.SwapHoriz,
            neuColors.slateAccent,
            "$sourceWalletName → ${destWalletName ?: sourceWalletName}",
            transfer.amountE4
        )
        WalletMovementType.EXCHANGE -> Quadruple(
            Icons.Rounded.CurrencyExchange,
            Color(0xFF0EA5E9),
            buildString {
                append(strings.exchange.exchangeMoney)
                append(" • ")
                append(sourceWalletName)
                if (destWalletName != null && destWalletName != sourceWalletName) {
                    append(" → ")
                    append(destWalletName)
                }
            },
            transfer.amountE4
        )
    }

    val subtitleText = buildString {
        if (transfer.movementType == WalletMovementType.EXCHANGE &&
            transfer.targetCurrencyIso.isNotBlank() &&
            transfer.exchangeRate > 0.0
        ) {
            append("1 ${transfer.currencyIso} = ")
            append(
                LocaleNumberFormatter.formatDecimal(
                    amount = transfer.exchangeRate,
                    digitStyle = preferences.digitStyle,
                    decimalPlaces = if (transfer.exchangeRate >= 10.0) 2 else 4,
                    groupingEnabled = preferences.groupingEnabled
                )
            )
            append(" ${transfer.targetCurrencyIso} • ")
        }
        if (transfer.platformName.isNotBlank()) {
            append(transfer.platformName)
            append(" • ")
        }
        if (transfer.transactionReferenceId.isNotBlank()) {
            append("${strings.transactionIdShort}: ${transfer.transactionReferenceId}")
            append(" • ")
        }
        append(
            LocaleNumberFormatter.formatDateTime(
                epochMillis = transfer.dateEpochMillis,
                language = preferences.language,
                digitStyle = preferences.digitStyle
            )
        )
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        NeumorphicCard(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(
                    onClick = {},
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuExpanded = true
                    }
                )
                .testTag("wallet_transfer_item_${transfer.id}"),
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = neuColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = neuColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (transfer.movementType == WalletMovementType.EXCHANGE &&
                    transfer.targetCurrencyIso.isNotBlank()
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        SymbolAwareText(
                            text = LocaleNumberFormatter.formatCurrency(
                                amountE4 = transfer.targetAmountE4,
                                currencyIso = transfer.targetCurrencyIso,
                                preferences = preferences,
                                showSign = true
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = neuColors.emerald
                        )
                        SymbolAwareText(
                            text = LocaleNumberFormatter.formatCurrency(
                                amountE4 = -transfer.amountE4,
                                currencyIso = transfer.currencyIso,
                                preferences = preferences,
                                showSign = true
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = neuColors.coral
                        )
                    }
                } else {
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = signedAmount,
                            currencyIso = transfer.currencyIso,
                            preferences = preferences,
                            showSign = transfer.movementType != WalletMovementType.TRANSFER
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = tint
                    )
                }
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = neuColors.surfaceElevated
        ) {
            DropdownMenuItem(
                text = { Text(strings.delete, color = neuColors.coral) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = neuColors.coral
                    )
                },
                onClick = {
                    menuExpanded = false
                    onDelete()
                },
                modifier = Modifier.testTag("delete_transfer_${transfer.id}")
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
