package com.example.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.data.local.entity.AppLanguage
import com.example.core.data.local.entity.DigitStyle
import com.example.core.data.local.entity.FirstDayOfWeek
import com.example.core.data.local.entity.HorizontalPlacement
import com.example.core.data.local.entity.ThemePreference
import com.example.core.data.local.entity.WalletType
import com.example.core.data.preferences.UserPreferences
import com.example.core.designsystem.CategoryIconRegistry
import com.example.core.designsystem.CompactSegmentedBar
import com.example.core.designsystem.CurrencyDirectoryRow
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.NeumorphicAmountTextField
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicCategoryPill
import com.example.core.designsystem.NeumorphicInsetTextField
import com.example.core.designsystem.NeumorphicReliefButton
import com.example.core.designsystem.RequiredFieldsLegend
import com.example.core.designsystem.RequiredSectionLabel
import com.example.core.designsystem.SegmentedOption
import com.example.core.designsystem.SymbolAwareText
import com.example.core.designsystem.WalletImageColorExtractor
import com.example.core.designsystem.softDropShadow
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter
import com.example.feature.wallets.persistWalletIconImage

@Composable
internal fun OnboardingWelcomeStep(
    preferences: UserPreferences,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        NeumorphicCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_onboarding_welcome_1796812666573),
                contentDescription = strings.appTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = strings.onboarding.welcomeHeadline,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = neuColors.textPrimary
            )
            Text(
                text = strings.onboarding.welcomeSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = neuColors.textSecondary
            )
        }

        NeumorphicCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.onboarding.appearanceTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = neuColors.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.languageLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = neuColors.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeumorphicCategoryPill(
                            label = "العربية",
                            selected = preferences.language == AppLanguage.ARABIC,
                            onClick = { onSelectLanguage(AppLanguage.ARABIC) },
                            testTag = "setup_lang_ar"
                        )
                        NeumorphicCategoryPill(
                            label = "English",
                            selected = preferences.language == AppLanguage.ENGLISH,
                            onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                            testTag = "setup_lang_en"
                        )
                    }
                }

                HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.themeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = neuColors.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NeumorphicCategoryPill(
                            label = strings.themeSystem,
                            selected = preferences.themePreference == ThemePreference.SYSTEM,
                            selectedColor = neuColors.slateAccent,
                            onClick = { onSelectTheme(ThemePreference.SYSTEM) },
                            testTag = "onboarding_theme_system"
                        )
                        NeumorphicCategoryPill(
                            label = strings.themeLight,
                            selected = preferences.themePreference == ThemePreference.LIGHT,
                            selectedColor = neuColors.slateAccent,
                            onClick = { onSelectTheme(ThemePreference.LIGHT) },
                            testTag = "onboarding_theme_light"
                        )
                        NeumorphicCategoryPill(
                            label = strings.themeDark,
                            selected = preferences.themePreference == ThemePreference.DARK,
                            selectedColor = neuColors.slateAccent,
                            onClick = { onSelectTheme(ThemePreference.DARK) },
                            testTag = "onboarding_theme_dark"
                        )
                    }
                }
            }
        }

        NeumorphicCard(
            modifier = Modifier.fillMaxWidth(),
            surfaceColor = neuColors.surfaceRecessed,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OnboardingHighlightRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    tint = neuColors.slateAccent,
                    text = strings.onboarding.featureWallets
                )
                OnboardingHighlightRow(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    tint = neuColors.emerald,
                    text = strings.onboarding.featureLedger
                )
                OnboardingHighlightRow(
                    icon = Icons.Rounded.AccountBalance,
                    tint = neuColors.coral,
                    text = strings.onboarding.featureDebts
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun OnboardingHighlightRow(
    icon: ImageVector,
    tint: Color,
    text: String
) {
    val neuColors = LocalNeumorphicColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = neuColors.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun OnboardingCurrenciesStep(
    preferences: UserPreferences,
    selectedPrimaryIso: String?,
    selectedSecondaryIsos: List<String>,
    selectingSecondaryStep: Boolean,
    searchQuery: String,
    onSelectTab: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectPrimary: (String) -> Unit,
    onToggleSecondary: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val filteredCurrencies = remember(searchQuery) { CurrencyCatalog.search(searchQuery) }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = strings.currencySetupTitle,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = neuColors.textPrimary
            )
            Text(
                text = strings.currencySetupSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = neuColors.textSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val primaryBadge = selectedPrimaryIso?.let {
                val info = CurrencyCatalog.findByIso(it)
                "${info.flag} ${info.iso}"
            } ?: strings.currencyNotSelected
            NeumorphicCategoryPill(
                label = "${strings.currencySetupStepPrimary}: $primaryBadge",
                selected = !selectingSecondaryStep,
                selectedColor = neuColors.emerald,
                onClick = { onSelectTab(false) },
                modifier = Modifier.weight(1f),
                testTag = "setup_tab_primary"
            )
            NeumorphicCategoryPill(
                label = "${strings.currencySetupStepSecondary} (${selectedSecondaryIsos.size})",
                selected = selectingSecondaryStep,
                selectedColor = neuColors.slateAccent,
                onClick = {
                    if (selectedPrimaryIso != null) onSelectTab(true)
                },
                modifier = Modifier.weight(1f),
                testTag = "setup_tab_secondary"
            )
        }

        NeumorphicInsetTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = strings.searchCurrencyPlaceholder,
            leadingIcon = Icons.Rounded.Search,
            imeAction = ImeAction.Search,
            testTag = "setup_currency_search"
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(filteredCurrencies, key = { it.iso }) { currency ->
                val isPrimary = currency.iso == selectedPrimaryIso
                val isSecondary = selectedSecondaryIsos.contains(currency.iso)
                val selected = if (selectingSecondaryStep) isSecondary else isPrimary
                val lockedAsPrimary = selectingSecondaryStep && isPrimary

                CurrencyDirectoryRow(
                    currency = currency,
                    language = preferences.language,
                    selected = selected,
                    isPrimaryLocked = lockedAsPrimary,
                    primaryBadgeText = strings.primaryCurrencyLabel,
                    testTagPrefix = "setup_currency",
                    onClick = {
                        if (selectingSecondaryStep) {
                            if (!isPrimary) onToggleSecondary(currency.iso)
                        } else {
                            onSelectPrimary(currency.iso)
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingFormattingStep(
    preferences: UserPreferences,
    previewCurrencyIso: String,
    onSelectDigitStyle: (DigitStyle) -> Unit,
    onSelectDecimalPlaces: (Int) -> Unit,
    onSetGroupingEnabled: (Boolean) -> Unit,
    onSelectSymbolPosition: (HorizontalPlacement) -> Unit,
    onSelectSignPosition: (HorizontalPlacement) -> Unit,
    onSelectFirstDay: (FirstDayOfWeek) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val resolvedPreviewIso = previewCurrencyIso.ifBlank { "USD" }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = strings.onboarding.formattingTitle,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = neuColors.textPrimary
            )
            Text(
                text = strings.onboarding.formattingSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = neuColors.textSecondary
            )
        }

        // Live preview banner
        NeumorphicCard(
            modifier = Modifier.fillMaxWidth(),
            surfaceColor = neuColors.surfaceRecessed,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.numberPreviewLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = neuColors.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = 12_345_600L,
                            currencyIso = resolvedPreviewIso,
                            preferences = preferences,
                            showSign = true
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.emerald
                    )
                    SymbolAwareText(
                        text = LocaleNumberFormatter.formatCurrency(
                            amountE4 = -12_345_600L,
                            currencyIso = resolvedPreviewIso,
                            preferences = preferences
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.coral
                    )
                }
            }
        }

        NeumorphicCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OnboardingOptionRow(label = strings.digitStyleLabel) {
                    NeumorphicCategoryPill(
                        label = strings.digitStyleLatin,
                        selected = preferences.digitStyle == DigitStyle.LATIN,
                        onClick = { onSelectDigitStyle(DigitStyle.LATIN) }
                    )
                    NeumorphicCategoryPill(
                        label = strings.digitStyleArabic,
                        selected = preferences.digitStyle == DigitStyle.LOCALE_ARABIC,
                        onClick = { onSelectDigitStyle(DigitStyle.LOCALE_ARABIC) }
                    )
                }

                HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

                OnboardingOptionRow(label = strings.decimalPlacesLabel) {
                    listOf(0, 1, 2).forEach { places ->
                        NeumorphicCategoryPill(
                            label = LocaleNumberFormatter.applyDigitStyle(places.toString(), preferences.digitStyle),
                            selected = preferences.decimalPlaces == places,
                            onClick = { onSelectDecimalPlaces(places) }
                        )
                    }
                }

                HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

                OnboardingOptionRow(label = strings.groupingSeparatorLabel) {
                    NeumorphicCategoryPill(
                        label = LocaleNumberFormatter.applyDigitStyle("1,000", preferences.digitStyle),
                        selected = preferences.groupingEnabled,
                        onClick = { onSetGroupingEnabled(true) }
                    )
                    NeumorphicCategoryPill(
                        label = LocaleNumberFormatter.applyDigitStyle("1000", preferences.digitStyle),
                        selected = !preferences.groupingEnabled,
                        onClick = { onSetGroupingEnabled(false) }
                    )
                }

                HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

                OnboardingOptionRow(label = strings.currencySymbolPositionLabel) {
                    NeumorphicCategoryPill(
                        label = strings.placementLeft,
                        selected = preferences.currencySymbolPosition == HorizontalPlacement.LEFT,
                        onClick = { onSelectSymbolPosition(HorizontalPlacement.LEFT) }
                    )
                    NeumorphicCategoryPill(
                        label = strings.placementRight,
                        selected = preferences.currencySymbolPosition == HorizontalPlacement.RIGHT,
                        onClick = { onSelectSymbolPosition(HorizontalPlacement.RIGHT) }
                    )
                }

                HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

                OnboardingOptionRow(label = strings.signPositionLabel) {
                    NeumorphicCategoryPill(
                        label = strings.placementLeft,
                        selected = preferences.signPosition == HorizontalPlacement.LEFT,
                        onClick = { onSelectSignPosition(HorizontalPlacement.LEFT) }
                    )
                    NeumorphicCategoryPill(
                        label = strings.placementRight,
                        selected = preferences.signPosition == HorizontalPlacement.RIGHT,
                        onClick = { onSelectSignPosition(HorizontalPlacement.RIGHT) }
                    )
                }

                HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

                OnboardingOptionRow(label = strings.firstDayOfWeekLabel) {
                    FirstDayOfWeek.entries.forEach { day ->
                        NeumorphicCategoryPill(
                            label = strings.firstDayLabel(day, preferences.language),
                            selected = preferences.firstDayOfWeek == day,
                            selectedColor = neuColors.slateAccent,
                            onClick = { onSelectFirstDay(day) }
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingOptionRow(
    label: String,
    controls: @Composable () -> Unit
) {
    val neuColors = LocalNeumorphicColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = neuColors.textSecondary,
            modifier = Modifier.padding(end = 10.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            controls()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingFirstWalletStep(
    preferences: UserPreferences,
    activeCurrencies: List<String>,
    walletType: WalletType,
    walletName: String,
    platformName: String,
    balanceTextsByCurrency: MutableMap<String, String>,
    colorHex: Long,
    iconUri: String,
    extractedColors: List<Long>,
    onWalletTypeChange: (WalletType) -> Unit,
    onWalletNameChange: (String) -> Unit,
    onPlatformNameChange: (String) -> Unit,
    onImagePicked: (uri: String, hash: String, colors: List<Long>, autoColor: Long) -> Unit,
    onColorSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val context = LocalContext.current
    val walletAccent = Color(colorHex)

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri: Uri? ->
        if (pickedUri != null) {
            val saved = persistWalletIconImage(context, pickedUri)
            if (saved != null) {
                val chosenColor = WalletImageColorExtractor.pickBestUniqueColor(
                    extractedColors = saved.extractedColors,
                    usedColors = emptySet()
                )
                onImagePicked(saved.uri, saved.hash, saved.extractedColors, chosenColor)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NeumorphicCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_onboarding_wallets_1796812667122),
                    contentDescription = strings.onboarding.firstWalletTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.onboarding.firstWalletTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.textPrimary
                    )
                    Text(
                        text = strings.onboarding.firstWalletSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = neuColors.textSecondary
                    )
                }
            }
        }

        RequiredFieldsLegend()

        CompactSegmentedBar(
            options = listOf(
                SegmentedOption(WalletType.CASH, strings.walletTypeCash, neuColors.emerald),
                SegmentedOption(WalletType.BANK_ACCOUNT, strings.walletTypeBank, neuColors.slateAccent),
                SegmentedOption(WalletType.DIGITAL_WALLET, strings.walletTypeDigital, Color(0xFF6366F1))
            ),
            selected = walletType,
            onSelect = onWalletTypeChange
        )

        NeumorphicInsetTextField(
            value = walletName,
            onValueChange = { onWalletNameChange(it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)) },
            label = strings.walletNameLabel,
            placeholder = strings.walletNameLabel,
            required = true,
            maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
            imeAction = ImeAction.Next,
            testTag = "onboarding_wallet_name_input"
        )

        NeumorphicInsetTextField(
            value = platformName,
            onValueChange = { onPlatformNameChange(it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)) },
            label = strings.walletPlatformLabel,
            placeholder = strings.walletPlatformHint,
            maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
            imeAction = ImeAction.Next
        )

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
                            onValueChange = { balanceTextsByCurrency[iso] = it },
                            label = "${info.flag} ${info.iso} (${info.symbol})",
                            preferences = preferences,
                            required = false,
                            imeAction = ImeAction.Next
                        )
                    }
                }
            }
        }

        // Wallet Icon Image + Automatic Color Extraction
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RequiredSectionLabel(label = strings.walletIconImageLabel, required = true)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .softDropShadow(
                            cornerRadius = 32.dp,
                            offset = 4.dp,
                            blurRadius = 8.dp,
                            surfaceColor = neuColors.surfaceElevated
                        )
                        .clip(CircleShape)
                        .border(2.5.dp, walletAccent, CircleShape)
                        .background(walletAccent.copy(alpha = 0.14f))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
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
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                NeumorphicReliefButton(
                    text = if (iconUri.isBlank()) strings.chooseWalletIconImage else strings.changeWalletIconImage,
                    icon = Icons.Rounded.AddPhotoAlternate,
                    accentColor = walletAccent.copy(alpha = 0.16f),
                    contentColor = walletAccent,
                    onClick = {
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "onboarding_pick_wallet_image_button"
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RequiredSectionLabel(label = strings.walletIconColorLabel, required = true)

            AnimatedVisibility(visible = extractedColors.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = walletAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.extractedColorsLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = neuColors.textSecondary
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        extractedColors.forEach { hex ->
                            val selected = colorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .then(
                                        if (selected) Modifier.border(3.dp, neuColors.textPrimary, CircleShape)
                                        else Modifier.border(1.5.dp, neuColors.divider, CircleShape)
                                    )
                                    .clickable { onColorSelected(hex) }
                            )
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CategoryIconRegistry.colorPresets.forEach { hex ->
                    val selected = colorHex == hex
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .then(
                                if (selected) Modifier.border(3.dp, neuColors.textPrimary, CircleShape)
                                else Modifier
                            )
                            .clickable { onColorSelected(hex) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
