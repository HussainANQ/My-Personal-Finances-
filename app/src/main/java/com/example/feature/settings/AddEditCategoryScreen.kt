package com.example.feature.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.entity.AppLanguage
import com.example.core.data.local.entity.CategoryType
import com.example.core.designsystem.AdaptiveFormBody
import com.example.core.designsystem.CategoryIconRegistry
import com.example.core.designsystem.CompactSegmentedBar
import com.example.core.designsystem.FormScreenTopAppBar
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicCard
import com.example.core.designsystem.NeumorphicIconButton
import com.example.core.designsystem.NeumorphicInsetTextField
import com.example.core.designsystem.RequiredFieldsLegend
import com.example.core.designsystem.RequiredSectionLabel
import com.example.core.designsystem.SegmentedOption
import com.example.core.designsystem.SheetActionFooter
import com.example.core.designsystem.adaptiveFormMaxWidth
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.designsystem.softDropShadow
import com.example.core.designsystem.softInnerShadow
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings

/**
 * Full-screen adaptive destination for adding or editing an Income/Expense Category and its
 * Subcategories, enforcing strict uniqueness across category names, colors, and icons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditCategoryScreen(
    categoryId: Long?,
    initialType: CategoryType,
    shellViewModel: AppShellViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current
    val preferences by shellViewModel.preferences.collectAsStateWithLifecycle()
    val allCategoriesWithSub by shellViewModel.categoriesWithSubcategories.collectAsStateWithLifecycle()

    val editingEntry = remember(allCategoriesWithSub, categoryId) {
        if (categoryId != null && categoryId != 0L) {
            allCategoriesWithSub.firstOrNull { it.category.id == categoryId }
        } else {
            null
        }
    }
    val editingCategory = editingEntry?.category
    val editingId = editingCategory?.id ?: 0L

    val otherCategories = remember(allCategoriesWithSub, editingId) {
        allCategoriesWithSub.map { it.category }.filter { it.id != editingId }
    }
    val usedIcons = remember(otherCategories) { otherCategories.map { it.iconKey }.toSet() }
    val usedColors = remember(otherCategories) { otherCategories.map { it.colorHex }.toSet() }

    val defaultFreeIcon = remember(usedIcons) {
        CategoryIconRegistry.iconOptions.firstOrNull { it.first !in usedIcons }?.first
            ?: CategoryIconRegistry.iconOptions.first().first
    }
    val defaultFreeColor = remember(usedColors) {
        CategoryIconRegistry.colorPresets.firstOrNull { it !in usedColors }
            ?: CategoryIconRegistry.colorPresets.first()
    }

    var categoryType by remember(editingCategory, initialType) {
        mutableStateOf(editingCategory?.type ?: initialType)
    }
    var nameEn by remember(editingCategory) { mutableStateOf(editingCategory?.nameEn ?: "") }
    var nameAr by remember(editingCategory) { mutableStateOf(editingCategory?.nameAr ?: "") }
    var iconKey by remember(editingCategory, defaultFreeIcon) {
        mutableStateOf(editingCategory?.iconKey ?: defaultFreeIcon)
    }
    var colorHex by remember(editingCategory, defaultFreeColor) {
        mutableLongStateOf(editingCategory?.colorHex ?: defaultFreeColor)
    }

    val subcategoryDrafts = remember(editingEntry) {
        mutableStateListOf<SubcategoryDraft>().apply {
            editingEntry?.subcategories?.forEach { sub ->
                add(SubcategoryDraft(id = sub.id, nameEn = sub.nameEn, nameAr = sub.nameAr))
            }
        }
    }
    val deletedSubcategoryIds = remember(editingEntry) { mutableStateListOf<Long>() }
    var newSubEn by remember { mutableStateOf("") }
    var newSubAr by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onNavigateBack)

    LaunchedEffect(shellViewModel, strings) {
        shellViewModel.effects.collect { effect ->
            when (effect) {
                SettingsUiEffect.CategorySaved -> onNavigateBack()
                SettingsUiEffect.ValidationRequired -> {
                    validationError = strings.validationRequiredError
                }
                SettingsUiEffect.DuplicateCategoryName -> {
                    validationError = strings.duplicateCategoryNameError
                }
                SettingsUiEffect.DuplicateCategoryColor -> {
                    validationError = strings.duplicateCategoryColorError
                }
                SettingsUiEffect.DuplicateCategoryIcon -> {
                    validationError = strings.duplicateCategoryIconError
                }
                SettingsUiEffect.CategoryDeleted -> Unit
            }
        }
    }

    val accentColor = Color(colorHex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(neuColors.background)
            .clearFocusOnTapOutside()
    ) {
        FormScreenTopAppBar(
            title = if (editingCategory == null) strings.addCategory else strings.editCategory,
            icon = CategoryIconRegistry.resolveIcon(iconKey),
            accentColor = accentColor,
            onBack = onNavigateBack,
            backTestTag = "category_form_back"
        )

        AdaptiveFormBody(
            widthBucket = widthBucket,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            topHeader = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RequiredFieldsLegend()
                    if (editingCategory == null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            RequiredSectionLabel(label = strings.categoryTypeLabel, required = true)
                            CompactSegmentedBar(
                                options = listOf(
                                    SegmentedOption(
                                        value = CategoryType.EXPENSE,
                                        label = strings.expenseCategoriesTab,
                                        activeColor = neuColors.coral,
                                        testTag = "category_type_expense"
                                    ),
                                    SegmentedOption(
                                        value = CategoryType.INCOME,
                                        label = strings.incomeCategoriesTab,
                                        activeColor = neuColors.emerald,
                                        testTag = "category_type_income"
                                    )
                                ),
                                selected = categoryType,
                                onSelect = { categoryType = it }
                            )
                        }
                    } else {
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
                                    text = strings.categoryTypeLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = neuColors.textSecondary
                                )
                                Text(
                                    text = if (categoryType == CategoryType.EXPENSE) {
                                        strings.expenseCategoriesTab
                                    } else {
                                        strings.incomeCategoriesTab
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (categoryType == CategoryType.EXPENSE) neuColors.coral else neuColors.emerald
                                )
                            }
                        }
                    }
                }
            },
            leftPane = {
                NeumorphicInsetTextField(
                    value = nameEn,
                    onValueChange = {
                        nameEn = it
                        validationError = null
                    },
                    label = strings.categoryNameEnLabel,
                    required = true,
                    maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                    placeholder = strings.categoryNameEnLabel,
                    imeAction = ImeAction.Next,
                    testTag = "category_name_en_input"
                )

                NeumorphicInsetTextField(
                    value = nameAr,
                    onValueChange = {
                        nameAr = it
                        validationError = null
                    },
                    label = strings.categoryNameArLabel,
                    required = true,
                    maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                    placeholder = strings.categoryNameArLabel,
                    imeAction = ImeAction.Next,
                    testTag = "category_name_ar_input"
                )

                NeumorphicCard(
                    modifier = Modifier.fillMaxWidth(),
                    surfaceColor = neuColors.surfaceRecessed,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Category,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.subcategoriesLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = neuColors.textPrimary
                            )
                        }

                        if (subcategoryDrafts.isEmpty()) {
                            Text(
                                text = strings.noSubcategoriesHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = neuColors.textMuted
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                subcategoryDrafts.forEachIndexed { index, sub ->
                                    val displayName = if (preferences.language == AppLanguage.ARABIC) {
                                        sub.nameAr.ifBlank { sub.nameEn }
                                    } else {
                                        sub.nameEn.ifBlank { sub.nameAr }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .softDropShadow(
                                                cornerRadius = 14.dp,
                                                offset = 2.dp,
                                                blurRadius = 5.dp,
                                                surfaceColor = neuColors.surfaceElevated
                                            )
                                            .clip(RoundedCornerShape(14.dp))
                                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = neuColors.textPrimary
                                        )
                                        IconButton(
                                            onClick = {
                                                val removed = subcategoryDrafts.removeAt(index)
                                                if (removed.id > 0L) {
                                                    deletedSubcategoryIds.add(removed.id)
                                                }
                                            },
                                            modifier = Modifier
                                                .size(28.dp)
                                                .testTag("remove_subcategory_$index")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = strings.delete,
                                                tint = neuColors.coral,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            NeumorphicInsetTextField(
                                value = newSubEn,
                                onValueChange = { newSubEn = it },
                                maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                                showCounter = false,
                                placeholder = strings.subcategoryNameEnLabel,
                                imeAction = ImeAction.Next,
                                modifier = Modifier.weight(1f),
                                testTag = "subcategory_en_input"
                            )
                            NeumorphicInsetTextField(
                                value = newSubAr,
                                onValueChange = { newSubAr = it },
                                maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                                showCounter = false,
                                placeholder = strings.subcategoryNameArLabel,
                                imeAction = ImeAction.Done,
                                modifier = Modifier.weight(1f),
                                testTag = "subcategory_ar_input"
                            )
                            NeumorphicIconButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = strings.addSubcategory,
                                tint = accentColor,
                                size = 48.dp,
                                onClick = {
                                    if (newSubEn.isNotBlank() || newSubAr.isNotBlank()) {
                                        val cleanSubEn = newSubEn.trim().ifBlank { newSubAr.trim() }
                                        val cleanSubAr = newSubAr.trim().ifBlank { newSubEn.trim() }
                                        val alreadyExists = subcategoryDrafts.any {
                                            it.nameEn.equals(cleanSubEn, ignoreCase = true) ||
                                                it.nameAr.equals(cleanArOrEn(cleanSubAr, cleanSubEn), ignoreCase = true)
                                        }
                                        if (!alreadyExists) {
                                            subcategoryDrafts.add(
                                                SubcategoryDraft(
                                                    nameEn = cleanSubEn,
                                                    nameAr = cleanSubAr
                                                )
                                            )
                                        }
                                        newSubEn = ""
                                        newSubAr = ""
                                    }
                                },
                                testTag = "add_subcategory_button"
                            )
                        }
                    }
                }
            },
            rightPane = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RequiredSectionLabel(label = strings.categoryIconLabel, required = true)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryIconRegistry.iconOptions.forEach { (key, icon) ->
                            val selected = iconKey == key
                            val inUseByOther = key in usedIcons
                            val mod = when {
                                selected -> Modifier.softInnerShadow(
                                    cornerRadius = 14.dp,
                                    offset = 3.dp,
                                    blurRadius = 6.dp,
                                    backgroundColor = accentColor.copy(alpha = 0.2f)
                                )
                                inUseByOther -> Modifier.background(
                                    neuColors.surfaceRecessed.copy(alpha = 0.4f),
                                    RoundedCornerShape(14.dp)
                                )
                                else -> Modifier.softDropShadow(
                                    cornerRadius = 14.dp,
                                    offset = 3.dp,
                                    blurRadius = 7.dp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .then(mod)
                                    .clip(RoundedCornerShape(14.dp))
                                    .alpha(if (inUseByOther) 0.35f else 1f)
                                    .clickable(enabled = !inUseByOther) {
                                        iconKey = key
                                        validationError = null
                                    }
                                    .testTag("category_icon_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = if (inUseByOther) "$key (${strings.inUseLabel})" else key,
                                    tint = if (selected) accentColor else neuColors.textSecondary
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RequiredSectionLabel(label = strings.categoryColorLabel, required = true)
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
                                    .clickable(enabled = !inUseByOther) {
                                        colorHex = hex
                                        validationError = null
                                    }
                                    .testTag("category_color_${hex.toString(16)}"),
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
                    accentColor = neuColors.emerald,
                    onCancel = onNavigateBack,
                    modifier = Modifier.widthIn(max = adaptiveFormMaxWidth(widthBucket)),
                    onSave = {
                        val cleanEn = nameEn.trim().ifBlank { nameAr.trim() }.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                        val cleanAr = nameAr.trim().ifBlank { nameEn.trim() }.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                        val nameCollision = otherCategories.any { other ->
                            other.nameEn.equals(cleanEn, ignoreCase = true) ||
                                other.nameAr.equals(cleanAr, ignoreCase = true) ||
                                other.nameEn.equals(cleanAr, ignoreCase = true) ||
                                other.nameAr.equals(cleanEn, ignoreCase = true)
                        }
                        when {
                            nameEn.isBlank() && nameAr.isBlank() -> {
                                validationError = strings.validationRequiredError
                            }
                            nameCollision -> {
                                validationError = strings.duplicateCategoryNameError
                            }
                            iconKey in usedIcons -> {
                                validationError = strings.duplicateCategoryIconError
                            }
                            colorHex in usedColors -> {
                                validationError = strings.duplicateCategoryColorError
                            }
                            else -> {
                                shellViewModel.saveCategory(
                                    id = editingId,
                                    type = categoryType,
                                    nameEn = nameEn,
                                    nameAr = nameAr,
                                    iconKey = iconKey,
                                    colorHex = colorHex,
                                    subcategories = subcategoryDrafts.toList(),
                                    deletedSubcategoryIds = deletedSubcategoryIds.toList()
                                )
                            }
                        }
                    },
                    saveTestTag = "save_category_button"
                )
            }
        }
    }
}

private fun cleanArOrEn(ar: String, en: String): String = ar.ifBlank { en }
