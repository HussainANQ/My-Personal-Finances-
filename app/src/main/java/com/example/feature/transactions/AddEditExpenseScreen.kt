package com.example.feature.transactions

import com.example.core.money.Money
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.data.local.entity.WalletType
import com.example.core.designsystem.AdaptiveFormBody
import com.example.core.designsystem.CategoryIconRegistry
import com.example.core.designsystem.DateSelectorRow
import com.example.core.designsystem.FormScreenTopAppBar
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicAmountWithCurrencyRow
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicCategoryPill
import com.example.core.designsystem.NeumorphicInsetTextField
import com.example.core.designsystem.NeumorphicReliefButton
import com.example.core.designsystem.NeumorphicTitleWithWalletRow
import com.example.core.designsystem.RequiredFieldsLegend
import com.example.core.designsystem.RequiredSectionLabel
import com.example.core.designsystem.SheetActionFooter
import com.example.core.designsystem.SymbolAwareText
import com.example.core.designsystem.adaptiveFormMaxWidth
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.designsystem.softDropShadow
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter
import java.io.File

/**
 * Full-screen adaptive destination for adding or editing an Expense transaction.
 * Enforces positive wallet balance in the selected currency, pairs Title beside Wallet dropdown,
 * places Notes directly under Title + Wallet, supports receipt Gallery/Camera capture, and renders
 * as a two-pane layout on wide/tablet screens.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditExpenseScreen(
    expenseId: Long?,
    onNavigateBack: () -> Unit,
    onCreateWallet: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TransactionsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current
    val prefs = uiState.preferences
    val nowMillis = remember { System.currentTimeMillis() }

    val existingExpense = expenseId?.let { uiState.expensesById[it] }
    var initialized by remember(expenseId) { mutableStateOf(expenseId == null) }

    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var currencyIso by remember { mutableStateOf(prefs.primaryCurrencyIso) }
    var selectedCategoryId by remember { mutableLongStateOf(0L) }
    var selectedSubcategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedWalletId by remember { mutableStateOf<Long?>(null) }
    var dateEpochMillis by remember { mutableLongStateOf(nowMillis) }
    var receiptUri by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var transactionReferenceId by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existingExpense) {
        if (!initialized && existingExpense != null) {
            title = existingExpense.title
            amountText = LocaleNumberFormatter.formatRawEditableAmount(
                existingExpense.amountE4,
                prefs.decimalPlaces
            )
            currencyIso = existingExpense.currencyIso
            selectedCategoryId = existingExpense.categoryId
            selectedSubcategoryId = existingExpense.subcategoryId
            selectedWalletId = existingExpense.walletId
            dateEpochMillis = existingExpense.dateEpochMillis
            receiptUri = existingExpense.receiptUri
            transactionReferenceId = existingExpense.transactionReferenceId
            notes = existingExpense.notes
            initialized = true
        }
    }

    LaunchedEffect(prefs.primaryCurrencyIso) {
        if (expenseId == null && currencyIso.isBlank() && prefs.primaryCurrencyIso.isNotBlank()) {
            currencyIso = prefs.primaryCurrencyIso
        }
    }

    LaunchedEffect(uiState.expenseCategories) {
        if (selectedCategoryId == 0L && uiState.expenseCategories.isNotEmpty()) {
            selectedCategoryId = uiState.expenseCategories.first().id
        }
    }

    LaunchedEffect(uiState.walletsWithBalances) {
        if (uiState.walletsWithBalances.isNotEmpty() &&
            (selectedWalletId == null || uiState.walletsWithBalances.none { it.wallet.id == selectedWalletId })
        ) {
            selectedWalletId = uiState.walletsWithBalances.first().wallet.id
        } else if (uiState.walletsWithBalances.isEmpty()) {
            selectedWalletId = null
        }
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TransactionsUiEffect.ExpenseSaved -> onNavigateBack()
                TransactionsUiEffect.ValidationRequired -> {
                    validationError = strings.validationRequiredError
                }
                TransactionsUiEffect.ValidationPositiveAmount -> {
                    validationError = strings.validationPositiveAmountError
                }
                TransactionsUiEffect.ValidationZeroBalance -> {
                    validationError = strings.zeroBalanceExpenseError
                }
                TransactionsUiEffect.ValidationExceedsBalance -> {
                    validationError = strings.exceedsBalanceError
                }
                else -> Unit
            }
        }
    }

    BackHandler(onBack = onNavigateBack)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            receiptUri = uri.toString()
            validationError = null
        }
    }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        if (captured) {
            pendingCameraUri?.let { uri ->
                receiptUri = uri.toString()
                validationError = null
            }
        }
    }

    val effectiveCurrency = currencyIso.ifBlank { prefs.primaryCurrencyIso }.trim().uppercase()
    val allExpenseWallets = uiState.walletsWithBalances
    val selectedWalletWithBalance = selectedWalletId?.let { id ->
        allExpenseWallets.firstOrNull { it.wallet.id == id }
    }
    val availableBalance = if (selectedWalletWithBalance != null) {
        val creditBackWallet = if (
            existingExpense != null &&
            existingExpense.walletId == selectedWalletWithBalance.wallet.id &&
            existingExpense.currencyIso.equals(effectiveCurrency, ignoreCase = true)
        ) {
            existingExpense.amountE4
        } else {
            0L
        }
        selectedWalletWithBalance.balanceE4For(effectiveCurrency) + creditBackWallet
    } else {
        0L
    }
    val hasZeroOrNegativeBalance = availableBalance <= 0L
    val maxAllowedBalance = availableBalance.coerceAtLeast(0L)
    LaunchedEffect(maxAllowedBalance, prefs.decimalPlaces) {
        if (amountText.isNotBlank()) {
            val entered = Money.parseOrZero(amountText)
            if (entered > maxAllowedBalance) {
                amountText = if (maxAllowedBalance > 0L) {
                    InputLimits.sanitizeClampedAmountInput(
                        rawInput = amountText,
                        decimalPlaces = prefs.decimalPlaces,
                        maxAmountE4 = maxAllowedBalance
                    )
                } else {
                    ""
                }
            }
        }
    }
    val availableSubcategories = remember(selectedCategoryId, uiState.subcategoriesByCategoryId) {
        uiState.subcategoriesByCategoryId[selectedCategoryId].orEmpty()
    }
    val currencyInfo = CurrencyCatalog.findByIso(effectiveCurrency)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(neuColors.background)
            .clearFocusOnTapOutside()
    ) {
        FormScreenTopAppBar(
            title = if (expenseId != null) strings.editExpense else strings.addExpense,
            icon = Icons.Rounded.ArrowUpward,
            accentColor = neuColors.coral,
            onBack = onNavigateBack,
            backTestTag = "expense_back_button"
        )

        AdaptiveFormBody(
            widthBucket = widthBucket,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            topHeader = { RequiredFieldsLegend() },
            leftPane = {
                NeumorphicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_available_balance_card"),
                    surfaceColor = if (hasZeroOrNegativeBalance) {
                        neuColors.coralContainer.copy(alpha = 0.55f)
                    } else {
                        neuColors.emeraldContainer.copy(alpha = 0.45f)
                    },
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    tint = if (hasZeroOrNegativeBalance) neuColors.coral else neuColors.emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${strings.availableBalanceLabel} (${currencyInfo.flag} ${currencyInfo.iso})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = neuColors.textPrimary
                                )
                            }
                            SymbolAwareText(
                                text = LocaleNumberFormatter.formatCurrency(
                                    amountE4 = availableBalance,
                                    currencyIso = effectiveCurrency,
                                    preferences = prefs
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (hasZeroOrNegativeBalance) neuColors.coral else neuColors.emerald
                            )
                        }
                        if (hasZeroOrNegativeBalance) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = neuColors.coral,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.zeroBalanceExpenseError,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = neuColors.coral
                                )
                            }
                        }
                    }
                }

                NeumorphicAmountWithCurrencyRow(
                    amountText = amountText,
                    onAmountChange = {
                        amountText = it
                        validationError = null
                    },
                    amountLabel = strings.amountLabel,
                    currencyIso = effectiveCurrency,
                    onCurrencySelected = {
                        currencyIso = it
                        validationError = null
                    },
                    preferences = prefs,
                    required = true,
                    maxAmountE4 = maxAllowedBalance,
                    amountEnabled = !hasZeroOrNegativeBalance,
                    amountHelperText = "${strings.maxAllowedLabel}: ${
                        LocaleNumberFormatter.formatCurrency(
                            amountE4 = maxAllowedBalance,
                            currencyIso = effectiveCurrency,
                            preferences = prefs
                        )
                    }",
                    accentColor = neuColors.coral,
                    amountTestTag = "expense_amount_input",
                    currencyTestTag = "expense_currency_selector"
                )

                NeumorphicTitleWithWalletRow(
                    title = title,
                    onTitleChange = {
                        title = it
                        validationError = null
                    },
                    wallets = allExpenseWallets,
                    selectedWalletId = selectedWalletId,
                    onWalletSelected = {
                        selectedWalletId = it
                        validationError = null
                    },
                    onCreateWallet = onCreateWallet,
                    currencyIso = effectiveCurrency,
                    preferences = prefs,
                    accentColor = neuColors.coral,
                    titleTestTag = "expense_title_input",
                    walletTestTag = "expense_wallet_selector",
                    createWalletTestTag = "expense_create_wallet_button"
                )

                if (allExpenseWallets.isEmpty()) {
                    NeumorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        surfaceColor = neuColors.coralContainer.copy(alpha = 0.45f),
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.createWalletFirstHint,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = neuColors.coral
                            )
                            NeumorphicReliefButton(
                                text = strings.addWallet,
                                icon = Icons.Rounded.Add,
                                accentColor = neuColors.slateAccentContainer,
                                contentColor = neuColors.slateAccent,
                                onClick = onCreateWallet,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "expense_create_wallet_banner_button"
                            )
                        }
                    }
                }

                NeumorphicInsetTextField(
                    value = notes,
                    onValueChange = { notes = it.take(InputLimits.MAX_NOTES_LENGTH) },
                    label = strings.notesLabel,
                    placeholder = strings.notesLabel,
                    maxLength = InputLimits.MAX_NOTES_LENGTH,
                    imeAction = ImeAction.Next,
                    singleLine = false,
                    testTag = "expense_notes_input"
                )

                DateSelectorRow(
                    label = strings.dateLabel,
                    dateEpochMillis = dateEpochMillis,
                    preferences = prefs,
                    accentColor = neuColors.coral,
                    onDateSelected = { dateEpochMillis = it },
                    quickPresets = listOf(
                        strings.todayLabel to nowMillis,
                        strings.yesterdayLabel to (nowMillis - 86_400_000L)
                    )
                )
            },
            rightPane = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RequiredSectionLabel(
                        label = strings.categoryLabel,
                        required = true
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.expenseCategories.forEach { category ->
                            val catColor = Color(category.colorHex)
                            NeumorphicCategoryPill(
                                label = category.localizedName(prefs.language),
                                icon = CategoryIconRegistry.resolveIcon(category.iconKey),
                                selected = selectedCategoryId == category.id,
                                selectedColor = catColor,
                                onClick = {
                                    if (selectedCategoryId != category.id) {
                                        selectedCategoryId = category.id
                                        selectedSubcategoryId = null
                                    }
                                },
                                testTag = "expense_category_pill_${category.id}"
                            )
                        }
                    }
                }

                if (availableSubcategories.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.optionalSubcategoryLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = neuColors.textSecondary
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableSubcategories.forEach { sub ->
                                val isSelected = selectedSubcategoryId == sub.id
                                NeumorphicCategoryPill(
                                    label = sub.localizedName(prefs.language),
                                    selected = isSelected,
                                    selectedColor = neuColors.coral,
                                    onClick = {
                                        selectedSubcategoryId = if (isSelected) null else sub.id
                                    },
                                    testTag = "expense_subcategory_pill_${sub.id}"
                                )
                            }
                        }
                    }
                }

                if (selectedWalletWithBalance != null &&
                    selectedWalletWithBalance.wallet.walletType != WalletType.CASH
                ) {
                    NeumorphicInsetTextField(
                        value = transactionReferenceId,
                        onValueChange = {
                            transactionReferenceId = it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                        },
                        label = strings.transactionIdLabel,
                        placeholder = strings.transactionIdLabel,
                        maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                        imeAction = ImeAction.Done,
                        testTag = "expense_transaction_id_input"
                    )
                }

                NeumorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    surfaceColor = neuColors.surfaceRecessed,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeumorphicReliefButton(
                                text = if (receiptUri == null) strings.attachReceipt else strings.changeReceipt,
                                icon = Icons.Rounded.PhotoLibrary,
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "attach_receipt_button"
                            )
                            NeumorphicReliefButton(
                                text = strings.takeReceiptPhoto,
                                icon = Icons.Rounded.CameraAlt,
                                onClick = {
                                    runCatching {
                                        val targetUri = createReceiptCaptureUri(context)
                                        pendingCameraUri = targetUri
                                        takePhotoLauncher.launch(targetUri)
                                    }.onFailure {
                                        validationError = strings.cameraUnavailableError
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "take_receipt_photo_button"
                            )
                        }

                        if (receiptUri != null) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                AsyncImage(
                                    model = receiptUri?.toUri(),
                                    contentDescription = strings.receiptAttached,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                            NeumorphicReliefButton(
                                text = strings.removeReceipt,
                                icon = Icons.Rounded.DeleteOutline,
                                accentColor = neuColors.coralContainer,
                                contentColor = neuColors.coral,
                                onClick = { receiptUri = null },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "remove_receipt_button"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        )

        Surface(
            color = neuColors.background,
            modifier = Modifier
                .fillMaxWidth()
                .softDropShadow(cornerRadius = 0.dp, offset = (-3).dp, blurRadius = 8.dp, surfaceColor = neuColors.background)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                SheetActionFooter(
                    errorMessage = validationError,
                    accentColor = neuColors.coral,
                    onCancel = onNavigateBack,
                    saveTestTag = "save_expense_button",
                    modifier = Modifier.widthIn(max = adaptiveFormMaxWidth(widthBucket)),
                    onSave = {
                        val amountE4 = Money.parseOrZero(amountText)
                        when {
                            allExpenseWallets.isEmpty() -> {
                                validationError = strings.createWalletFirstHint
                            }
                            selectedWalletId == null -> {
                                validationError = strings.validationRequiredError
                            }
                            hasZeroOrNegativeBalance -> {
                                validationError = strings.zeroBalanceExpenseError
                            }
                            title.isBlank() -> {
                                validationError = strings.validationRequiredError
                            }
                            amountE4 <= 0L -> {
                                validationError = strings.validationPositiveAmountError
                            }
                            amountE4 > maxAllowedBalance -> {
                                validationError = strings.exceedsBalanceError
                            }
                            else -> {
                                viewModel.onEvent(
                                    TransactionsUiEvent.SaveExpense(
                                        id = expenseId ?: 0L,
                                        title = title,
                                        amountE4 = amountE4,
                                        currencyIso = effectiveCurrency,
                                        categoryId = selectedCategoryId,
                                        subcategoryId = selectedSubcategoryId,
                                        walletId = selectedWalletId,
                                        dateEpochMillis = dateEpochMillis,
                                        receiptUri = receiptUri,
                                        transactionReferenceId = transactionReferenceId,
                                        notes = notes
                                    )
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

private fun createReceiptCaptureUri(context: Context): Uri {
    val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
    val imageFile = File.createTempFile("receipt_${System.currentTimeMillis()}_", ".jpg", receiptsDir)
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        imageFile
    )
}
