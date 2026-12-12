package com.example.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.data.preferences.UserPreferences
import com.example.core.data.repository.WalletWithBalance
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter

/**
 * Returns the maximum comfortable form width for the active [WindowWidthBucket], aligning
 * the scrollable body and pinned footer seamlessly across phones, foldables, and tablets.
 */
fun adaptiveFormMaxWidth(widthBucket: WindowWidthBucket): Dp = when (widthBucket) {
    WindowWidthBucket.COMPACT -> 620.dp
    WindowWidthBucket.MEDIUM -> 760.dp
    WindowWidthBucket.EXPANDED -> 1060.dp
}

/**
 * Responsive two-pane form container:
 * - On [WindowWidthBucket.EXPANDED] (>= 840dp), renders an optional full-width header followed by
 *   two side-by-side independently scrollable cards/columns (`weight(1f)` each) inside a 1060dp container.
 * - On [WindowWidthBucket.COMPACT] / [WindowWidthBucket.MEDIUM], stacks both panes seamlessly in a
 *   single scrollable column.
 */
@Composable
fun AdaptiveFormBody(
    widthBucket: WindowWidthBucket,
    modifier: Modifier = Modifier,
    topHeader: (@Composable () -> Unit)? = null,
    leftPane: @Composable ColumnScope.() -> Unit,
    rightPane: @Composable ColumnScope.() -> Unit
) {
    val maxWidth = adaptiveFormMaxWidth(widthBucket)
    val horizontalPad = if (widthBucket == WindowWidthBucket.COMPACT) 20.dp else 24.dp

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (widthBucket == WindowWidthBucket.EXPANDED) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = maxWidth)
                    .padding(horizontal = horizontalPad, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (topHeader != null) {
                    topHeader()
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        leftPane()
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        rightPane()
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = maxWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = horizontalPad, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (topHeader != null) {
                    topHeader()
                }
                leftPane()
                rightPane()
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Side-by-side Title input field (`weight(1f)`) and compact Wallet selector dropdown pill
 * showing each wallet's custom icon badge and live balance in [currencyIso].
 */
@Composable
fun NeumorphicTitleWithWalletRow(
    title: String,
    onTitleChange: (String) -> Unit,
    wallets: List<WalletWithBalance>,
    selectedWalletId: Long?,
    onWalletSelected: (Long) -> Unit,
    onCreateWallet: () -> Unit,
    currencyIso: String,
    preferences: UserPreferences,
    accentColor: Color,
    titleTestTag: String,
    walletTestTag: String,
    createWalletTestTag: String,
    modifier: Modifier = Modifier,
    titleLabel: String? = null,
    titlePlaceholder: String? = null
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    var dropdownExpanded by remember { mutableStateOf(false) }

    val selectedWalletWithBalance = remember(wallets, selectedWalletId) {
        wallets.firstOrNull { it.wallet.id == selectedWalletId } ?: wallets.firstOrNull()
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        NeumorphicInsetTextField(
            value = title,
            onValueChange = { onTitleChange(it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)) },
            label = titleLabel ?: strings.titleLabel,
            placeholder = titlePlaceholder ?: strings.titleLabel,
            required = true,
            maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
            imeAction = ImeAction.Next,
            modifier = Modifier.weight(1f),
            testTag = titleTestTag
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.widthIn(min = 128.dp, max = 176.dp)
        ) {
            RequiredSectionLabel(
                label = strings.walletLabelRequired,
                required = true,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            if (wallets.isEmpty()) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .softDropShadow(
                            cornerRadius = 16.dp,
                            offset = 3.dp,
                            blurRadius = 7.dp,
                            surfaceColor = neuColors.slateAccentContainer
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onCreateWallet)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .testTag(createWalletTestTag),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = strings.addWallet,
                        tint = neuColors.slateAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.addWallet,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.slateAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                val activeWallet = selectedWalletWithBalance?.wallet
                val walletAccent = activeWallet?.let { Color(it.colorHex) } ?: accentColor
                Box {
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 52.dp)
                            .softDropShadow(
                                cornerRadius = 16.dp,
                                offset = 3.dp,
                                blurRadius = 7.dp,
                                surfaceColor = neuColors.surfaceElevated
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { dropdownExpanded = true }
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                            .testTag(walletTestTag),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (activeWallet != null) {
                            WalletAvatarBadge(wallet = activeWallet, size = 24.dp)
                        }
                        Text(
                            text = activeWallet?.name ?: strings.selectWalletLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = walletAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = strings.selectWalletLabel,
                            tint = neuColors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        containerColor = neuColors.surfaceElevated
                    ) {
                        wallets.forEach { wb ->
                            val isSelected = wb.wallet.id == activeWallet?.id
                            val bal = wb.balanceE4For(currencyIso)
                            val formattedBal = LocaleNumberFormatter.formatCurrency(
                                amountE4 = bal,
                                currencyIso = currencyIso,
                                preferences = preferences
                            )
                            DropdownMenuItem(
                                leadingIcon = { WalletAvatarBadge(wallet = wb.wallet, size = 26.dp) },
                                text = {
                                    Column {
                                        Text(
                                            text = wb.wallet.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) Color(wb.wallet.colorHex) else neuColors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        SymbolAwareText(
                                            text = formattedBal,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (bal >= 0.0) neuColors.textSecondary else neuColors.coral
                                        )
                                    }
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(wb.wallet.colorHex),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    dropdownExpanded = false
                                    onWalletSelected(wb.wallet.id)
                                },
                                modifier = Modifier.testTag("${walletTestTag}_option_${wb.wallet.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact currency dropdown selector that displays configured currencies at top and optionally
 * provides an "Other Currency..." world directory dialog for cross-currency exchange destinations.
 */
@Composable
fun NeumorphicCurrencyDropdownPill(
    label: String,
    selectedCurrencyIso: String,
    onCurrencySelected: (String) -> Unit,
    preferences: UserPreferences,
    accentColor: Color,
    modifier: Modifier = Modifier,
    allowAllWorldCurrencies: Boolean = false,
    testTag: String? = null
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showWorldPicker by remember { mutableStateOf(false) }
    var worldSearch by remember { mutableStateOf("") }

    val selectedInfo = remember(selectedCurrencyIso) { CurrencyCatalog.findByIso(selectedCurrencyIso) }
    val quickCurrencies = remember(preferences.activeCurrencyIsos, selectedCurrencyIso) {
        (preferences.activeCurrencyIsos + selectedCurrencyIso)
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = neuColors.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .softDropShadow(
                        cornerRadius = 16.dp,
                        offset = 3.dp,
                        blurRadius = 7.dp,
                        surfaceColor = neuColors.surfaceElevated
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { menuExpanded = true }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = selectedInfo.flag, style = MaterialTheme.typography.titleMedium)
                    Column {
                        Text(
                            text = selectedInfo.iso,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                        Text(
                            text = selectedInfo.localizedName(preferences.language),
                            style = MaterialTheme.typography.labelSmall,
                            color = neuColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = strings.chooseCurrency,
                    tint = neuColors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = neuColors.surfaceElevated
            ) {
                quickCurrencies.forEach { iso ->
                    val info = CurrencyCatalog.findByIso(iso)
                    val isSelected = iso.equals(selectedCurrencyIso, ignoreCase = true)
                    DropdownMenuItem(
                        text = {
                            SymbolAwareText(
                                text = "${info.flag} ${info.iso} (${info.symbol})",
                                color = if (isSelected) accentColor else neuColors.textPrimary
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            menuExpanded = false
                            onCurrencySelected(iso)
                        }
                    )
                }
                if (allowAllWorldCurrencies) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = strings.exchange.allWorldCurrencies,
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            worldSearch = ""
                            showWorldPicker = true
                        }
                    )
                }
            }
        }
    }

    if (showWorldPicker) {
        val matches = remember(worldSearch) { CurrencyCatalog.search(worldSearch) }
        AlertDialog(
            onDismissRequest = { showWorldPicker = false },
            containerColor = neuColors.surfaceElevated,
            title = {
                Text(
                    text = strings.chooseCurrency,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = neuColors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeumorphicInsetTextField(
                        value = worldSearch,
                        onValueChange = { worldSearch = it },
                        placeholder = strings.searchCurrencyPlaceholder,
                        leadingIcon = Icons.Rounded.Search,
                        showCounter = false,
                        imeAction = ImeAction.Search
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(matches, key = { it.iso }) { info ->
                            CurrencyDirectoryRow(
                                currency = info,
                                language = preferences.language,
                                selected = info.iso.equals(selectedCurrencyIso, ignoreCase = true),
                                isPrimaryLocked = false,
                                primaryBadgeText = "",
                                testTagPrefix = "world_currency_pick",
                                onClick = {
                                    onCurrencySelected(info.iso)
                                    showWorldPicker = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWorldPicker = false }) {
                    Text(strings.close, color = accentColor)
                }
            }
        )
    }
}
