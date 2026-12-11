package com.example.feature.wallets

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.data.local.entity.WalletType
import com.example.core.designsystem.AdaptiveFormBody
import com.example.core.designsystem.CategoryIconRegistry
import com.example.core.designsystem.CompactSegmentedBar
import com.example.core.designsystem.FormScreenTopAppBar
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicAmountTextField
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicCategoryPill
import com.example.core.designsystem.NeumorphicInsetTextField
import com.example.core.designsystem.NeumorphicReliefButton
import com.example.core.designsystem.RequiredFieldsLegend
import com.example.core.designsystem.RequiredSectionLabel
import com.example.core.designsystem.SegmentedOption
import com.example.core.designsystem.SheetActionFooter
import com.example.core.designsystem.WalletImageColorExtractor
import com.example.core.designsystem.adaptiveFormMaxWidth
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.designsystem.softDropShadow
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter
import java.io.File
import java.security.MessageDigest

/**
 * Full-screen adaptive Add/Edit Wallet destination allowing users to configure Cash, Bank Accounts,
 * or Digital Wallets across every configured currency, with Notes under Wallet Name, custom
 * user-picked icon images, extracted palette colors, and two-pane tablet responsiveness.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditWalletScreen(
    walletId: Long?,
    initialType: WalletType,
    initialPlatform: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WalletsViewModel = hiltViewModel()
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = uiState.preferences

    val editingId = walletId ?: 0L
    val existingWalletEntry = walletId?.let { uiState.walletsById[it] }
    val existingWallet = existingWalletEntry?.wallet
    var initialized by remember(walletId) { mutableStateOf(walletId == null) }

    val otherWallets = remember(uiState.wallets, editingId) {
        uiState.wallets.map { it.wallet }.filter { it.id != editingId }
    }
    val usedColors = remember(otherWallets) { otherWallets.map { it.colorHex }.toSet() }
    val usedIconHashes = remember(otherWallets) {
        otherWallets.map { it.iconHash }.filter { it.isNotBlank() }.toSet()
    }
    val usedIconUris = remember(otherWallets) {
        otherWallets.map { it.iconUri }.filter { it.isNotBlank() }.toSet()
    }
    val usedNames = remember(otherWallets) {
        otherWallets.map { it.name.trim().lowercase() }.toSet()
    }

    val defaultFreeColor = remember(usedColors) {
        CategoryIconRegistry.colorPresets.firstOrNull { it !in usedColors }
            ?: CategoryIconRegistry.colorPresets.first()
    }

    var walletType by remember(walletId) { mutableStateOf(initialType) }
    var name by remember(walletId) {
        mutableStateOf(if (walletId == null && initialPlatform.isNotBlank()) initialPlatform else "")
    }
    var platformName by remember(walletId) { mutableStateOf(initialPlatform) }
    val balanceTextsByCurrency = remember(walletId) { mutableStateMapOf<String, String>() }
    var colorHex by remember(walletId) { mutableLongStateOf(defaultFreeColor) }
    var hasPickedColorManually by remember(walletId) { mutableStateOf(walletId != null) }
    var iconKey by remember(walletId) {
        mutableStateOf(
            when (initialType) {
                WalletType.CASH -> "account_balance_wallet"
                WalletType.BANK_ACCOUNT -> "account_balance"
                WalletType.DIGITAL_WALLET -> "smartphone"
            }
        )
    }
    var iconUri by remember(walletId) { mutableStateOf("") }
    var iconHash by remember(walletId) { mutableStateOf("") }
    var extractedImageColors by remember(walletId) { mutableStateOf<List<Long>>(emptyList()) }
    var autoExtractedApplied by remember(walletId) { mutableStateOf(false) }
    var notes by remember(walletId) { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val activeCurrencies = remember(prefs.activeCurrencyIsos, uiState.availableCurrencyIsos) {
        (prefs.activeCurrencyIsos + uiState.availableCurrencyIsos)
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    LaunchedEffect(defaultFreeColor, walletId) {
        if (walletId == null && !hasPickedColorManually && colorHex in usedColors) {
            colorHex = defaultFreeColor
        }
    }

    LaunchedEffect(existingWalletEntry) {
        if (!initialized && existingWallet != null) {
            walletType = existingWallet.walletType
            name = existingWallet.name
            platformName = existingWallet.platformName
            colorHex = existingWallet.colorHex
            iconKey = existingWallet.iconKey
            iconUri = existingWallet.iconUri
            iconHash = existingWallet.iconHash
            notes = existingWallet.notes
            balanceTextsByCurrency.clear()
            existingWalletEntry.initialBalancesByCurrency.forEach { (iso, bal) ->
                if (bal > 0.0) {
                    balanceTextsByCurrency[iso] = LocaleNumberFormatter.formatRawEditableAmount(
                        bal,
                        prefs.decimalPlaces
                    )
                }
            }
            initialized = true
        }
    }

    LaunchedEffect(iconUri) {
        if (iconUri.isNotBlank() && extractedImageColors.isEmpty()) {
            extractedImageColors = WalletImageColorExtractor.extractPaletteFromUri(context, iconUri)
        }
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WalletsUiEffect.WalletSaved -> onNavigateBack()
                WalletsUiEffect.ValidationRequired -> {
                    validationError = strings.validationRequiredError
                }
                WalletsUiEffect.DuplicateWalletName -> {
                    validationError = strings.duplicateWalletNameError
                }
                WalletsUiEffect.DuplicateWalletColor -> {
                    validationError = strings.duplicateWalletColorError
                }
                WalletsUiEffect.DuplicateWalletIcon -> {
                    validationError = strings.duplicateWalletIconError
                }
                else -> Unit
            }
        }
    }

    val iconPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            val saved = persistWalletIconImage(context, pickedUri)
            if (saved != null) {
                iconUri = saved.uri
                iconHash = saved.hash
                extractedImageColors = saved.extractedColors
                if (saved.extractedColors.isNotEmpty()) {
                    colorHex = WalletImageColorExtractor.pickBestUniqueColor(
                        extractedColors = saved.extractedColors,
                        usedColors = usedColors
                    )
                    autoExtractedApplied = true
                    hasPickedColorManually = true
                }
                validationError = if (saved.hash in usedIconHashes || saved.uri in usedIconUris) {
                    strings.duplicateWalletIconError
                } else {
                    null
                }
            }
        }
    }

    BackHandler(onBack = onNavigateBack)

    val walletAccent by animateColorAsState(
        targetValue = Color(colorHex),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "wallet_accent_color"
    )
    val typeFallbackIcon = when (walletType) {
        WalletType.CASH -> Icons.Rounded.AccountBalanceWallet
        WalletType.BANK_ACCOUNT -> Icons.Rounded.AccountBalance
        WalletType.DIGITAL_WALLET -> Icons.Rounded.Smartphone
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(neuColors.background)
            .clearFocusOnTapOutside()
    ) {
        FormScreenTopAppBar(
            title = if (walletId != null) strings.editWallet else strings.addWallet,
            icon = typeFallbackIcon,
            accentColor = walletAccent,
            onBack = onNavigateBack
        )

        AdaptiveFormBody(
            widthBucket = widthBucket,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            topHeader = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RequiredFieldsLegend()
                    CompactSegmentedBar(
                        options = listOf(
                            SegmentedOption(WalletType.CASH, strings.walletTypeCash, neuColors.emerald, "wallet_type_cash"),
                            SegmentedOption(WalletType.BANK_ACCOUNT, strings.walletTypeBank, neuColors.slateAccent, "wallet_type_bank"),
                            SegmentedOption(WalletType.DIGITAL_WALLET, strings.walletTypeDigital, Color(0xFF6366F1), "wallet_type_digital")
                        ),
                        selected = walletType,
                        onSelect = { selectedType ->
                            walletType = selectedType
                            iconKey = when (selectedType) {
                                WalletType.CASH -> "account_balance_wallet"
                                WalletType.BANK_ACCOUNT -> "account_balance"
                                WalletType.DIGITAL_WALLET -> "smartphone"
                            }
                        }
                    )
                }
            },
            leftPane = {
                NeumorphicInsetTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                        validationError = null
                    },
                    label = strings.walletNameLabel,
                    placeholder = strings.walletNameLabel,
                    required = true,
                    maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                    imeAction = ImeAction.Next,
                    testTag = "wallet_name_input"
                )

                NeumorphicInsetTextField(
                    value = notes,
                    onValueChange = { notes = it.take(InputLimits.MAX_NOTES_LENGTH) },
                    label = strings.notesLabel,
                    placeholder = strings.notesLabel,
                    maxLength = InputLimits.MAX_NOTES_LENGTH,
                    singleLine = false,
                    imeAction = ImeAction.Next,
                    testTag = "wallet_notes_input"
                )

                NeumorphicInsetTextField(
                    value = platformName,
                    onValueChange = { platformName = it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH) },
                    label = strings.walletPlatformLabel,
                    placeholder = strings.walletPlatformHint,
                    maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                    imeAction = ImeAction.Next,
                    testTag = "wallet_platform_input"
                )

                if (uiState.userPlatformSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.userPlatformSuggestions.forEach { previousPlatform ->
                            val selected = platformName.equals(previousPlatform, ignoreCase = true)
                            NeumorphicCategoryPill(
                                label = previousPlatform,
                                selected = selected,
                                selectedColor = walletAccent,
                                onClick = {
                                    platformName = previousPlatform
                                    validationError = null
                                }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RequiredSectionLabel(label = strings.initialBalancesSectionLabel, required = false)
                    NeumorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        surfaceColor = neuColors.surfaceRecessed,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            activeCurrencies.forEach { iso ->
                                val info = CurrencyCatalog.findByIso(iso)
                                NeumorphicAmountTextField(
                                    value = balanceTextsByCurrency[iso].orEmpty(),
                                    onValueChange = { updated ->
                                        balanceTextsByCurrency[iso] = updated
                                        validationError = null
                                    },
                                    label = "${info.flag} ${info.iso} (${info.symbol})",
                                    preferences = prefs,
                                    required = false,
                                    imeAction = ImeAction.Next,
                                    testTag = "wallet_balance_input_$iso"
                                )
                            }
                        }
                    }
                }
            },
            rightPane = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RequiredSectionLabel(label = strings.walletIconImageLabel, required = true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .softDropShadow(
                                    cornerRadius = 34.dp,
                                    offset = 4.dp,
                                    blurRadius = 8.dp,
                                    surfaceColor = neuColors.surfaceElevated
                                )
                                .clip(CircleShape)
                                .border(2.5.dp, walletAccent, CircleShape)
                                .background(walletAccent.copy(alpha = 0.14f))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable {
                                    iconPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("wallet_icon_preview"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (iconUri.isNotBlank()) {
                                AsyncImage(
                                    model = iconUri,
                                    contentDescription = strings.walletIconImageLabel,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = strings.chooseWalletIconImage,
                                    tint = walletAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        NeumorphicReliefButton(
                            text = if (iconUri.isBlank()) {
                                strings.chooseWalletIconImage
                            } else {
                                strings.changeWalletIconImage
                            },
                            icon = Icons.Rounded.AddPhotoAlternate,
                            accentColor = walletAccent.copy(alpha = 0.16f),
                            contentColor = walletAccent,
                            onClick = {
                                iconPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "pick_wallet_icon_image_button"
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RequiredSectionLabel(label = strings.walletIconColorLabel, required = true)

                    AnimatedVisibility(visible = extractedImageColors.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.extractedColorsLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = neuColors.textSecondary
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                extractedImageColors.forEach { hex ->
                                    val selected = colorHex == hex
                                    val inUseByOther = hex in usedColors
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .alpha(if (inUseByOther) 0.28f else 1f)
                                            .background(Color(hex))
                                            .then(
                                                if (selected) {
                                                    Modifier.border(3.dp, neuColors.textPrimary, CircleShape)
                                                } else {
                                                    Modifier.border(1.5.dp, neuColors.divider, CircleShape)
                                                }
                                            )
                                            .pointerHoverIcon(PointerIcon.Hand)
                                            .clickable(enabled = !inUseByOther) {
                                                colorHex = hex
                                                hasPickedColorManually = true
                                                autoExtractedApplied = true
                                                validationError = null
                                            }
                                            .testTag("wallet_extracted_color_${hex.toString(16)}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (inUseByOther) {
                                            Icon(
                                                imageVector = Icons.Rounded.Block,
                                                contentDescription = strings.inUseLabel,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (autoExtractedApplied) {
                                Text(
                                    text = strings.extractedColorAppliedHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = walletAccent
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CategoryIconRegistry.colorPresets.forEach { hex ->
                            val selected = colorHex == hex
                            val inUseByOther = hex in usedColors
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .alpha(if (inUseByOther) 0.28f else 1f)
                                    .background(Color(hex))
                                    .then(
                                        if (selected) {
                                            Modifier.border(3.dp, neuColors.textPrimary, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable(enabled = !inUseByOther) {
                                        colorHex = hex
                                        hasPickedColorManually = true
                                        autoExtractedApplied = false
                                        validationError = null
                                    }
                                    .testTag("wallet_color_${hex.toString(16)}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (inUseByOther) {
                                    Icon(
                                        imageVector = Icons.Rounded.Block,
                                        contentDescription = strings.inUseLabel,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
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
                .softDropShadow(
                    cornerRadius = 0.dp,
                    offset = 4.dp,
                    blurRadius = 10.dp,
                    surfaceColor = neuColors.background
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                SheetActionFooter(
                    errorMessage = validationError,
                    accentColor = walletAccent,
                    onCancel = onNavigateBack,
                    saveTestTag = "save_wallet_button",
                    modifier = Modifier.widthIn(max = adaptiveFormMaxWidth(widthBucket)),
                    onSave = {
                        val trimmedName = name.trim()
                        val parsedBalances = activeCurrencies.associateWith { iso ->
                            balanceTextsByCurrency[iso]
                                .orEmpty()
                                .replace(",", "")
                                .toDoubleOrNull()
                                ?.coerceAtLeast(0.0)
                                ?: 0.0
                        }
                        when {
                            trimmedName.isBlank() -> {
                                validationError = strings.validationRequiredError
                            }
                            trimmedName.lowercase() in usedNames -> {
                                validationError = strings.duplicateWalletNameError
                            }
                            iconUri.isBlank() || iconHash.isBlank() -> {
                                validationError = strings.validationRequiredError
                            }
                            iconHash in usedIconHashes || iconUri in usedIconUris -> {
                                validationError = strings.duplicateWalletIconError
                            }
                            colorHex in usedColors -> {
                                validationError = strings.duplicateWalletColorError
                            }
                            else -> {
                                viewModel.onEvent(
                                    WalletsUiEvent.SaveWallet(
                                        id = editingId,
                                        name = trimmedName,
                                        walletType = walletType,
                                        platformName = platformName,
                                        initialBalancesByCurrency = parsedBalances,
                                        colorHex = colorHex,
                                        iconKey = iconKey,
                                        iconUri = iconUri,
                                        iconHash = iconHash,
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

internal data class PersistedWalletIcon(
    val uri: String,
    val hash: String,
    val extractedColors: List<Long>
)

internal fun persistWalletIconImage(context: Context, sourceUri: Uri): PersistedWalletIcon? {
    return runCatching {
        val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: return@runCatching null
        if (bytes.isEmpty()) return@runCatching null
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hash = digest.joinToString("") { "%02x".format(it) }
        val dir = File(context.filesDir, "wallet_icons").apply { mkdirs() }
        val targetFile = File(dir, "wallet_icon_${hash.take(24)}.img")
        if (!targetFile.exists()) {
            targetFile.writeBytes(bytes)
        }
        val extracted = WalletImageColorExtractor.extractPaletteHexColors(bytes, maxColors = 5)
        PersistedWalletIcon(
            uri = Uri.fromFile(targetFile).toString(),
            hash = hash,
            extractedColors = extracted
        )
    }.getOrNull()
}
