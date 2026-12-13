package com.example.feature.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.entity.AppLanguage
import com.example.core.data.local.entity.CategoryEntity
import com.example.core.data.local.entity.CategoryType
import com.example.core.data.local.entity.CategoryWithSubcategories
import com.example.core.data.local.entity.DigitStyle
import com.example.core.data.local.entity.FirstDayOfWeek
import com.example.core.data.local.entity.HorizontalPlacement
import com.example.core.data.local.entity.ThemePreference
import com.example.core.data.preferences.UserPreferences
import com.example.core.designsystem.CategoryIconRegistry
import com.example.core.designsystem.CompactSegmentedBar
import com.example.core.designsystem.FormScreenTopAppBar
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicCategoryPill
import com.example.core.designsystem.NeumorphicIconButton
import com.example.core.designsystem.NeumorphicOverflowMenuButton
import com.example.core.designsystem.NeumorphicReliefButton
import com.example.core.designsystem.OverflowMenuAction
import com.example.core.designsystem.SegmentedOption
import com.example.core.designsystem.SymbolAwareText
import com.example.core.designsystem.WindowWidthBucket
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter
import com.example.feature.transactions.TrashRecoverySheet

/**
 * Dedicated Settings hub with consistent inline label-and-control rows for Language (RTL/LTR),
 * Number Digits, Appearance, First Day of Week, Primary & Secondary Currencies, Income & Expense
 * Categories with Subcategories, and Trash Recovery.
 */
@Composable
fun SettingsScreen(
    shellViewModel: AppShellViewModel,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onAddCategory: (CategoryType) -> Unit,
    onEditCategory: (CategoryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val preferences by shellViewModel.preferences.collectAsStateWithLifecycle()
    val categoriesWithSub by shellViewModel.categoriesWithSubcategories.collectAsStateWithLifecycle()
    val trashedExpenses by shellViewModel.trashedExpenses.collectAsStateWithLifecycle()

    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current

    BackHandler(onBack = onNavigateBack)

    var currencyPickerMode by remember { mutableStateOf<CurrencyPickerMode?>(null) }
    var showTrashSheet by remember { mutableStateOf(false) }

    LaunchedEffect(shellViewModel, strings) {
        shellViewModel.effects.collect { effect ->
            when (effect) {
                SettingsUiEffect.CategorySaved -> {
                    snackbarHostState.showSnackbar(strings.categorySavedMessage)
                }
                SettingsUiEffect.CategoryDeleted -> {
                    snackbarHostState.showSnackbar(strings.categoryDeletedMessage)
                }
                SettingsUiEffect.ValidationRequired -> {
                    snackbarHostState.showSnackbar(strings.validationRequiredError)
                }
                SettingsUiEffect.DuplicateCategoryName -> {
                    snackbarHostState.showSnackbar(strings.duplicateCategoryNameError)
                }
                SettingsUiEffect.DuplicateCategoryColor -> {
                    snackbarHostState.showSnackbar(strings.duplicateCategoryColorError)
                }
                SettingsUiEffect.DuplicateCategoryIcon -> {
                    snackbarHostState.showSnackbar(strings.duplicateCategoryIconError)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(neuColors.background)
            .clearFocusOnTapOutside()
    ) {
        FormScreenTopAppBar(
            title = strings.settingsTitle,
            icon = Icons.Rounded.Settings,
            accentColor = neuColors.slateAccent,
            onBack = onNavigateBack,
            backTestTag = "settings_back_button"
        )

        if (widthBucket == WindowWidthBucket.EXPANDED) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text(
                            text = strings.settingsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = neuColors.textSecondary
                        )
                    }
                    item {
                        GeneralPreferencesCard(
                            preferences = preferences,
                            onSelectLanguage = shellViewModel::setLanguage,
                            onSelectTheme = shellViewModel::setThemePreference,
                            onSelectFirstDay = shellViewModel::setFirstDayOfWeek
                        )
                    }
                    item {
                        NumberDisplayCard(
                            preferences = preferences,
                            onSelectDigitStyle = shellViewModel::setDigitStyle,
                            onSelectDecimalPlaces = shellViewModel::setDecimalPlaces,
                            onSetGroupingEnabled = shellViewModel::setGroupingEnabled,
                            onSelectSymbolPosition = shellViewModel::setCurrencySymbolPosition,
                            onSelectSignPosition = shellViewModel::setSignPosition
                        )
                    }
                    item {
                        TrashRecoverySectionCard(
                            trashedCount = trashedExpenses.size,
                            onOpenTrash = { showTrashSheet = true }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(32.dp)) }
                }

                LazyColumn(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        CurrenciesSectionCard(
                            preferences = preferences,
                            onPickPrimary = { currencyPickerMode = CurrencyPickerMode.PRIMARY },
                            onManageSecondary = { currencyPickerMode = CurrencyPickerMode.SECONDARY }
                        )
                    }
                    item {
                        CategoriesSectionCard(
                            categoriesWithSub = categoriesWithSub,
                            language = preferences.language,
                            onAddCategory = onAddCategory,
                            onEditCategory = onEditCategory,
                            onDeleteCategory = { shellViewModel.deleteCategory(it.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(32.dp)) }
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
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        Text(
                            text = strings.settingsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = neuColors.textSecondary
                        )
                    }
                    item {
                        GeneralPreferencesCard(
                            preferences = preferences,
                            onSelectLanguage = shellViewModel::setLanguage,
                            onSelectTheme = shellViewModel::setThemePreference,
                            onSelectFirstDay = shellViewModel::setFirstDayOfWeek
                        )
                    }
                    item {
                        NumberDisplayCard(
                            preferences = preferences,
                            onSelectDigitStyle = shellViewModel::setDigitStyle,
                            onSelectDecimalPlaces = shellViewModel::setDecimalPlaces,
                            onSetGroupingEnabled = shellViewModel::setGroupingEnabled,
                            onSelectSymbolPosition = shellViewModel::setCurrencySymbolPosition,
                            onSelectSignPosition = shellViewModel::setSignPosition
                        )
                    }
                    item {
                        CurrenciesSectionCard(
                            preferences = preferences,
                            onPickPrimary = { currencyPickerMode = CurrencyPickerMode.PRIMARY },
                            onManageSecondary = { currencyPickerMode = CurrencyPickerMode.SECONDARY }
                        )
                    }
                    item {
                        CategoriesSectionCard(
                            categoriesWithSub = categoriesWithSub,
                            language = preferences.language,
                            onAddCategory = onAddCategory,
                            onEditCategory = onEditCategory,
                            onDeleteCategory = { shellViewModel.deleteCategory(it.id) }
                        )
                    }
                    item {
                        TrashRecoverySectionCard(
                            trashedCount = trashedExpenses.size,
                            onOpenTrash = { showTrashSheet = true }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    currencyPickerMode?.let { mode ->
        CurrencyPickerSheet(
            language = preferences.language,
            primaryIso = preferences.primaryCurrencyIso,
            secondaryIsos = preferences.secondaryCurrencyIsos,
            isMultiSelect = mode == CurrencyPickerMode.SECONDARY,
            onSelectPrimary = shellViewModel::setPrimaryCurrency,
            onToggleSecondary = shellViewModel::toggleSecondaryCurrency,
            onDismiss = { currencyPickerMode = null }
        )
    }

    if (showTrashSheet) {
        TrashRecoverySheet(
            trashedExpenses = trashedExpenses,
            preferences = preferences,
            onDismiss = { showTrashSheet = false },
            onRestore = shellViewModel::restoreExpense,
            onHardDelete = shellViewModel::hardDeleteExpense,
            onPurgeAll = shellViewModel::purgeTrash
        )
    }
}

private enum class CurrencyPickerMode {
    PRIMARY,
    SECONDARY
}

/**
 * Consistent inline row placing the option label on the start and its control pills on the end
 * of the same horizontal row.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InlineSettingRow(
    label: String,
    leadingIcon: ImageVector? = null,
    controls: @Composable () -> Unit
) {
    val neuColors = LocalNeumorphicColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .widthIn(max = 175.dp)
                .padding(end = 10.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = neuColors.slateAccent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = neuColors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            controls()
        }
    }
}

@Composable
private fun GeneralPreferencesCard(
    preferences: UserPreferences,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectFirstDay: (FirstDayOfWeek) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = neuColors.emerald
                )
                Text(
                    text = strings.generalSection,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = neuColors.textPrimary
                )
            }

            // Language (text + buttons on same row)
            InlineSettingRow(label = strings.languageLabel) {
                NeumorphicCategoryPill(
                    label = "العربية",
                    selected = preferences.language == AppLanguage.ARABIC,
                    onClick = { onSelectLanguage(AppLanguage.ARABIC) },
                    testTag = "settings_lang_ar"
                )
                NeumorphicCategoryPill(
                    label = "English",
                    selected = preferences.language == AppLanguage.ENGLISH,
                    onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                    testTag = "settings_lang_en"
                )
            }

            HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

            // Theme / Appearance (text + buttons on same row)
            InlineSettingRow(label = strings.themeLabel) {
                NeumorphicCategoryPill(
                    label = strings.themeSystem,
                    selected = preferences.themePreference == ThemePreference.SYSTEM,
                    onClick = { onSelectTheme(ThemePreference.SYSTEM) },
                    testTag = "settings_theme_system"
                )
                NeumorphicCategoryPill(
                    label = strings.themeLight,
                    selected = preferences.themePreference == ThemePreference.LIGHT,
                    onClick = { onSelectTheme(ThemePreference.LIGHT) },
                    testTag = "settings_theme_light"
                )
                NeumorphicCategoryPill(
                    label = strings.themeDark,
                    selected = preferences.themePreference == ThemePreference.DARK,
                    onClick = { onSelectTheme(ThemePreference.DARK) },
                    testTag = "settings_theme_dark"
                )
            }

            HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

            // First Day of the Week (text + buttons on same row)
            InlineSettingRow(
                label = strings.firstDayOfWeekLabel,
                leadingIcon = Icons.Rounded.CalendarToday
            ) {
                FirstDayOfWeek.entries.forEach { day ->
                    NeumorphicCategoryPill(
                        label = strings.firstDayLabel(day, preferences.language),
                        selected = preferences.firstDayOfWeek == day,
                        selectedColor = neuColors.slateAccent,
                        onClick = { onSelectFirstDay(day) },
                        testTag = "settings_first_day_${day.name.lowercase()}"
                    )
                }
            }
        }
    }
}

@Composable
private fun NumberDisplayCard(
    preferences: UserPreferences,
    onSelectDigitStyle: (DigitStyle) -> Unit,
    onSelectDecimalPlaces: (Int) -> Unit,
    onSetGroupingEnabled: (Boolean) -> Unit,
    onSelectSymbolPosition: (HorizontalPlacement) -> Unit,
    onSelectSignPosition: (HorizontalPlacement) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val previewIso = preferences.primaryCurrencyIso.ifBlank { "USD" }

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pin,
                    contentDescription = null,
                    tint = neuColors.emerald
                )
                Text(
                    text = strings.numberDisplaySection,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = neuColors.textPrimary
                )
            }

            // Live formatting preview showing positive & negative numbers updating in real time
            NeumorphicCard(
                modifier = Modifier.fillMaxWidth(),
                surfaceColor = neuColors.surfaceRecessed,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.numberPreviewLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = neuColors.textSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SymbolAwareText(
                            text = LocaleNumberFormatter.formatCurrency(
                                amountE4 = 12_345_600L,
                                currencyIso = previewIso,
                                preferences = preferences,
                                showSign = true
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = neuColors.emerald,
                            testTag = "number_preview_positive"
                        )
                        SymbolAwareText(
                            text = LocaleNumberFormatter.formatCurrency(
                                amountE4 = -12_345_600L,
                                currencyIso = previewIso,
                                preferences = preferences
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = neuColors.coral,
                            testTag = "number_preview_negative"
                        )
                    }
                }
            }

            // Number Digits
            InlineSettingRow(label = strings.digitStyleLabel) {
                NeumorphicCategoryPill(
                    label = strings.digitStyleLatin,
                    selected = preferences.digitStyle == DigitStyle.LATIN,
                    onClick = { onSelectDigitStyle(DigitStyle.LATIN) },
                    testTag = "settings_digits_latin"
                )
                NeumorphicCategoryPill(
                    label = strings.digitStyleArabic,
                    selected = preferences.digitStyle == DigitStyle.LOCALE_ARABIC,
                    onClick = { onSelectDigitStyle(DigitStyle.LOCALE_ARABIC) },
                    testTag = "settings_digits_arabic"
                )
            }

            HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

            // Decimal places
            InlineSettingRow(label = strings.decimalPlacesLabel) {
                listOf(0, 1, 2).forEach { places ->
                    val labelText = LocaleNumberFormatter.applyDigitStyle(
                        places.toString(),
                        preferences.digitStyle
                    )
                    NeumorphicCategoryPill(
                        label = labelText,
                        selected = preferences.decimalPlaces == places,
                        onClick = { onSelectDecimalPlaces(places) },
                        testTag = "settings_decimals_$places"
                    )
                }
            }

            HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

            // Thousands separator
            InlineSettingRow(label = strings.groupingSeparatorLabel) {
                NeumorphicCategoryPill(
                    label = LocaleNumberFormatter.applyDigitStyle("1,000", preferences.digitStyle),
                    selected = preferences.groupingEnabled,
                    onClick = { onSetGroupingEnabled(true) },
                    testTag = "settings_grouping_on"
                )
                NeumorphicCategoryPill(
                    label = LocaleNumberFormatter.applyDigitStyle("1000", preferences.digitStyle),
                    selected = !preferences.groupingEnabled,
                    onClick = { onSetGroupingEnabled(false) },
                    testTag = "settings_grouping_off"
                )
            }

            HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

            // Currency symbol position (Left / Right)
            InlineSettingRow(label = strings.currencySymbolPositionLabel) {
                NeumorphicCategoryPill(
                    label = strings.placementLeft,
                    selected = preferences.currencySymbolPosition == HorizontalPlacement.LEFT,
                    onClick = { onSelectSymbolPosition(HorizontalPlacement.LEFT) },
                    testTag = "settings_symbol_left"
                )
                NeumorphicCategoryPill(
                    label = strings.placementRight,
                    selected = preferences.currencySymbolPosition == HorizontalPlacement.RIGHT,
                    onClick = { onSelectSymbolPosition(HorizontalPlacement.RIGHT) },
                    testTag = "settings_symbol_right"
                )
            }

            HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

            // Sign (+/-) position (Left / Right)
            InlineSettingRow(label = strings.signPositionLabel) {
                NeumorphicCategoryPill(
                    label = strings.placementLeft,
                    selected = preferences.signPosition == HorizontalPlacement.LEFT,
                    onClick = { onSelectSignPosition(HorizontalPlacement.LEFT) },
                    testTag = "settings_sign_left"
                )
                NeumorphicCategoryPill(
                    label = strings.placementRight,
                    selected = preferences.signPosition == HorizontalPlacement.RIGHT,
                    onClick = { onSelectSignPosition(HorizontalPlacement.RIGHT) },
                    testTag = "settings_sign_right"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrenciesSectionCard(
    preferences: UserPreferences,
    onPickPrimary: () -> Unit,
    onManageSecondary: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val primaryInfo = CurrencyCatalog.findByIso(preferences.primaryCurrencyIso)

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CurrencyExchange,
                    contentDescription = null,
                    tint = neuColors.emerald
                )
                Text(
                    text = strings.currenciesSection,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = neuColors.textPrimary
                )
            }

            // Primary Currency label & selector on the same row
            InlineSettingRow(label = strings.primaryCurrencyLabel) {
                NeumorphicCategoryPill(
                    label = if (preferences.isCurrencyConfigured) {
                        "${primaryInfo.flag} ${primaryInfo.iso} (${primaryInfo.symbol})"
                    } else {
                        strings.currencyNotSelected
                    },
                    selected = true,
                    selectedColor = neuColors.emerald,
                    onClick = onPickPrimary,
                    testTag = "settings_primary_currency_button"
                )
            }

            HorizontalDivider(color = neuColors.darkShadow.copy(alpha = 0.14f))

            // Secondary Currencies label & manage button on the same row
            InlineSettingRow(label = strings.secondaryCurrenciesLabel) {
                NeumorphicCategoryPill(
                    label = strings.chooseSecondaryCurrencies,
                    icon = Icons.Rounded.Add,
                    selected = false,
                    onClick = onManageSecondary,
                    testTag = "settings_secondary_currencies_button"
                )
            }

            if (preferences.secondaryCurrencyIsos.isEmpty()) {
                Text(
                    text = strings.noSecondaryCurrenciesSelected,
                    style = MaterialTheme.typography.bodyMedium,
                    color = neuColors.textMuted
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    preferences.secondaryCurrencyIsos.forEach { iso ->
                        val info = CurrencyCatalog.findByIso(iso)
                        NeumorphicCategoryPill(
                            label = "${info.flag} ${info.iso} (${info.symbol})",
                            selected = true,
                            selectedColor = neuColors.slateAccent,
                            onClick = onManageSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoriesSectionCard(
    categoriesWithSub: List<CategoryWithSubcategories>,
    language: AppLanguage,
    onAddCategory: (CategoryType) -> Unit,
    onEditCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    var selectedType by remember { mutableStateOf(CategoryType.EXPENSE) }
    val filtered = remember(categoriesWithSub, selectedType) {
        categoriesWithSub.filter { it.category.type == selectedType }
    }

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.categoriesSection,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = neuColors.textPrimary
                    )
                    Text(
                        text = strings.manageCategoriesSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neuColors.textSecondary
                    )
                }
                NeumorphicIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = strings.addCategory,
                    tint = neuColors.emerald,
                    onClick = { onAddCategory(selectedType) },
                    testTag = "settings_add_category_button"
                )
            }

            CompactSegmentedBar(
                options = listOf(
                    SegmentedOption(
                        value = CategoryType.EXPENSE,
                        label = strings.expenseCategoriesTab,
                        activeColor = neuColors.coral,
                        testTag = "settings_categories_expense_tab"
                    ),
                    SegmentedOption(
                        value = CategoryType.INCOME,
                        label = strings.incomeCategoriesTab,
                        activeColor = neuColors.emerald,
                        testTag = "settings_categories_income_tab"
                    )
                ),
                selected = selectedType,
                onSelect = { selectedType = it }
            )

            filtered.forEach { item ->
                val category = item.category
                val accent = Color(category.colorHex)
                val subSummary = item.subcategories
                    .joinToString(" · ") { it.localizedName(language) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(neuColors.surfaceRecessed.copy(alpha = 0.5f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = CategoryIconRegistry.resolveIcon(category.iconKey),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = category.localizedName(language),
                            style = MaterialTheme.typography.titleMedium,
                            color = neuColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val altName = if (language == AppLanguage.ARABIC) category.nameEn else category.nameAr
                        if (altName.isNotBlank() && altName != category.localizedName(language)) {
                            Text(
                                text = altName,
                                style = MaterialTheme.typography.bodySmall,
                                color = neuColors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (subSummary.isNotBlank()) {
                            Text(
                                text = subSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    NeumorphicOverflowMenuButton(
                        contentDescription = strings.moreActionsDesc,
                        useNeumorphicSurface = true,
                        testTag = "category_menu_${category.id}",
                        actions = listOf(
                            OverflowMenuAction(
                                label = strings.edit,
                                icon = Icons.Rounded.Edit,
                                testTag = "edit_category_${category.id}",
                                onClick = { onEditCategory(category) }
                            ),
                            OverflowMenuAction(
                                label = strings.delete,
                                icon = Icons.Rounded.DeleteOutline,
                                isDestructive = true,
                                enabled = filtered.size > 1,
                                testTag = "delete_category_${category.id}",
                                onClick = { onDeleteCategory(category) }
                            )
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun TrashRecoverySectionCard(
    trashedCount: Int,
    onOpenTrash: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current

    NeumorphicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = strings.trashSection,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = neuColors.textPrimary
            )
            NeumorphicReliefButton(
                text = "${strings.trashTitle} ($trashedCount)",
                icon = Icons.Rounded.DeleteSweep,
                accentColor = neuColors.coralContainer,
                contentColor = neuColors.coral,
                onClick = onOpenTrash,
                modifier = Modifier.fillMaxWidth(),
                testTag = "settings_open_trash_button"
            )
        }
    }
}
