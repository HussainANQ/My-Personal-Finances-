package com.example.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.local.entity.AppLanguage
import com.example.core.data.local.entity.CategoryEntity
import com.example.core.data.local.entity.CategoryType
import com.example.core.data.local.entity.CategoryWithSubcategories
import com.example.core.data.local.entity.DigitStyle
import com.example.core.data.local.entity.ExpenseEntity
import com.example.core.data.local.entity.FirstDayOfWeek
import com.example.core.data.local.entity.HorizontalPlacement
import com.example.core.data.local.entity.SubcategoryEntity
import com.example.core.data.local.entity.ThemePreference
import com.example.core.data.local.entity.WalletEntity
import com.example.core.data.local.entity.WalletType
import com.example.core.data.preferences.UserPreferences
import com.example.core.data.preferences.UserPreferencesRepository
import com.example.core.data.repository.FinanceRepository
import com.example.core.i18n.InputLimits
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SubcategoryDraft(
    val id: Long = 0L,
    val nameEn: String,
    val nameAr: String
)

data class OnboardingWalletDraft(
    val name: String,
    val walletType: WalletType,
    val platformName: String,
    val initialBalancesE4ByCurrency: Map<String, Long>,
    val colorHex: Long,
    val iconKey: String,
    val iconUri: String,
    val iconHash: String
)

sealed interface SettingsUiEffect {
    data object CategorySaved : SettingsUiEffect
    data object CategoryDeleted : SettingsUiEffect
    data object ValidationRequired : SettingsUiEffect
    data object DuplicateCategoryName : SettingsUiEffect
    data object DuplicateCategoryColor : SettingsUiEffect
    data object DuplicateCategoryIcon : SettingsUiEffect
}

/**
 * Root shell & Settings ViewModel managing localization, digits, theme, primary/secondary
 * currencies, first day of week, unique Income/Expense categories + subcategories CRUD, and Trash recovery.
 */
@HiltViewModel
class AppShellViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val financeRepository: FinanceRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val categoriesWithSubcategories: StateFlow<List<CategoryWithSubcategories>> =
        financeRepository.observeCategoriesWithSubcategories()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    val categories: StateFlow<List<CategoryEntity>> = categoriesWithSubcategories
        .map { list -> list.map { it.category } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val trashedExpenses: StateFlow<List<ExpenseEntity>> = financeRepository.observeTrashedExpenses()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _effects = MutableSharedFlow<SettingsUiEffect>()
    val effects: SharedFlow<SettingsUiEffect> = _effects.asSharedFlow()

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesRepository.setLanguage(language) }
    }

    fun setDigitStyle(digitStyle: DigitStyle) {
        viewModelScope.launch { preferencesRepository.setDigitStyle(digitStyle) }
    }

    fun setDecimalPlaces(places: Int) {
        viewModelScope.launch { preferencesRepository.setDecimalPlaces(places) }
    }

    fun setGroupingEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGroupingEnabled(enabled) }
    }

    fun setCurrencySymbolPosition(position: HorizontalPlacement) {
        viewModelScope.launch { preferencesRepository.setCurrencySymbolPosition(position) }
    }

    fun setSignPosition(position: HorizontalPlacement) {
        viewModelScope.launch { preferencesRepository.setSignPosition(position) }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { preferencesRepository.setThemePreference(theme) }
    }

    fun completeCurrencySetup(primaryIso: String, secondaryIsos: List<String>) {
        viewModelScope.launch {
            preferencesRepository.completeOnboarding(primaryIso, secondaryIsos)
        }
    }

    fun completeOnboardingWithOptionalWallet(
        primaryIso: String,
        secondaryIsos: List<String>,
        walletDraft: OnboardingWalletDraft? = null
    ) {
        viewModelScope.launch {
            if (walletDraft != null) {
                val safeBalances = walletDraft.initialBalancesE4ByCurrency.entries
                    .mapNotNull { (iso, amountE4) ->
                        val cleanIso = iso.trim().uppercase()
                        if (cleanIso.isBlank()) null else cleanIso to amountE4.coerceAtLeast(0L)
                    }
                    .toMap()
                financeRepository.saveWallet(
                    wallet = WalletEntity(
                        name = walletDraft.name.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH),
                        walletType = walletDraft.walletType,
                        platformName = walletDraft.platformName.trim().take(InputLimits.MAX_TITLE_OR_NAME_LENGTH),
                        colorHex = walletDraft.colorHex,
                        iconKey = walletDraft.iconKey,
                        iconUri = walletDraft.iconUri,
                        iconHash = walletDraft.iconHash,
                        notes = ""
                    ),
                    initialBalancesE4ByCurrency = safeBalances
                )
            }
            preferencesRepository.completeOnboarding(primaryIso, secondaryIsos)
        }
    }

    fun setPrimaryCurrency(iso: String) {
        viewModelScope.launch { preferencesRepository.setPrimaryCurrency(iso) }
    }

    fun toggleSecondaryCurrency(iso: String) {
        viewModelScope.launch { preferencesRepository.toggleSecondaryCurrency(iso) }
    }

    fun setFirstDayOfWeek(day: FirstDayOfWeek) {
        viewModelScope.launch { preferencesRepository.setFirstDayOfWeek(day) }
    }

    fun saveCategory(
        id: Long = 0L,
        type: CategoryType = CategoryType.EXPENSE,
        nameEn: String,
        nameAr: String,
        iconKey: String,
        colorHex: Long,
        subcategories: List<SubcategoryDraft> = emptyList(),
        deletedSubcategoryIds: List<Long> = emptyList()
    ) {
        viewModelScope.launch {
            if (nameEn.isBlank() && nameAr.isBlank()) {
                _effects.emit(SettingsUiEffect.ValidationRequired)
                return@launch
            }
            val cleanEn = nameEn.trim().ifBlank { nameAr.trim() }.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
            val cleanAr = nameAr.trim().ifBlank { nameEn.trim() }.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)

            val others = categoriesWithSubcategories.value
                .map { it.category }
                .filter { it.id != id }

            val nameCollision = others.any { other ->
                other.nameEn.equals(cleanEn, ignoreCase = true) ||
                    other.nameAr.equals(cleanAr, ignoreCase = true) ||
                    other.nameEn.equals(cleanAr, ignoreCase = true) ||
                    other.nameAr.equals(cleanEn, ignoreCase = true)
            }
            if (nameCollision) {
                _effects.emit(SettingsUiEffect.DuplicateCategoryName)
                return@launch
            }

            if (others.any { it.iconKey == iconKey }) {
                _effects.emit(SettingsUiEffect.DuplicateCategoryIcon)
                return@launch
            }

            if (others.any { it.colorHex == colorHex }) {
                _effects.emit(SettingsUiEffect.DuplicateCategoryColor)
                return@launch
            }

            val existing = categoriesWithSubcategories.value
                .firstOrNull { it.category.id == id }
                ?.category

            val savedCategoryId = financeRepository.saveCategory(
                CategoryEntity(
                    id = id,
                    nameEn = cleanEn,
                    nameAr = cleanAr,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    type = existing?.type ?: type,
                    isDefault = existing?.isDefault ?: false,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                )
            )
            val resolvedCategoryId = if (id != 0L) id else savedCategoryId

            deletedSubcategoryIds.forEach { subId ->
                if (subId > 0L) {
                    financeRepository.deleteSubcategory(subId)
                }
            }

            subcategories.forEach { sub ->
                if (sub.nameEn.isNotBlank() || sub.nameAr.isNotBlank()) {
                    val subEn = sub.nameEn.trim().ifBlank { sub.nameAr.trim() }.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                    val subAr = sub.nameAr.trim().ifBlank { sub.nameEn.trim() }.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH)
                    financeRepository.saveSubcategory(
                        SubcategoryEntity(
                            id = sub.id,
                            categoryId = resolvedCategoryId,
                            nameEn = subEn,
                            nameAr = subAr
                        )
                    )
                }
            }

            _effects.emit(SettingsUiEffect.CategorySaved)
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            financeRepository.deleteCategory(categoryId)
            _effects.emit(SettingsUiEffect.CategoryDeleted)
        }
    }

    fun restoreExpense(expenseId: Long) {
        viewModelScope.launch { financeRepository.restoreExpense(expenseId) }
    }

    fun hardDeleteExpense(expenseId: Long) {
        viewModelScope.launch { financeRepository.hardDeleteExpense(expenseId) }
    }

    fun purgeTrash() {
        viewModelScope.launch { financeRepository.purgeTrash() }
    }
}
