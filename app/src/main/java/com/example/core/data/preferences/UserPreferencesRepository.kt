package com.example.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.core.data.local.entity.AppLanguage
import com.example.core.data.local.entity.DigitStyle
import com.example.core.data.local.entity.FirstDayOfWeek
import com.example.core.data.local.entity.HorizontalPlacement
import com.example.core.data.local.entity.ThemePreference
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * Immutable snapshot of user localization, theme, currency, calendar, and numeric display preferences.
 *
 * Never assumes default primary or secondary currencies — starts unconfigured (`primaryCurrencyIso = ""`,
 * `secondaryCurrencyIsos = emptyList()`) until the user explicitly chooses them in onboarding or Settings.
 * Number display preferences (`digitStyle`, `decimalPlaces`, `groupingEnabled`,
 * `currencySymbolPosition`, `signPosition`) persist independently of [language].
 */
data class UserPreferences(
    val language: AppLanguage = AppLanguage.ARABIC,
    val digitStyle: DigitStyle = DigitStyle.LATIN,
    val decimalPlaces: Int = 0,
    val groupingEnabled: Boolean = true,
    val currencySymbolPosition: HorizontalPlacement = HorizontalPlacement.LEFT,
    val signPosition: HorizontalPlacement = HorizontalPlacement.LEFT,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val primaryCurrencyIso: String = "",
    val secondaryCurrencyIsos: List<String> = emptyList(),
    val firstDayOfWeek: FirstDayOfWeek = FirstDayOfWeek.SATURDAY,
    val isOnboardingCompleted: Boolean = false,
    val isLoaded: Boolean = false
) {
    val isCurrencyConfigured: Boolean
        get() = primaryCurrencyIso.isNotBlank()

    /** Ordered list of user-chosen active currencies: Primary first, followed by Secondary currencies. */
    val activeCurrencyIsos: List<String>
        get() = (listOfNotNull(primaryCurrencyIso.takeIf { it.isNotBlank() }) + secondaryCurrencyIsos).distinct()
}

/**
 * Offline-first preferences repository backed by Jetpack DataStore.
 */
@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val DIGIT_STYLE = stringPreferencesKey("digit_style")
        val DECIMAL_PLACES = intPreferencesKey("decimal_places")
        val GROUPING_ENABLED = booleanPreferencesKey("grouping_enabled")
        val CURRENCY_SYMBOL_POSITION = stringPreferencesKey("currency_symbol_position")
        val SIGN_POSITION = stringPreferencesKey("sign_position")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val PRIMARY_CURRENCY_ISO = stringPreferencesKey("primary_currency_iso")
        val SECONDARY_CURRENCY_ISOS = stringPreferencesKey("secondary_currency_isos")
        val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val primary = prefs[Keys.PRIMARY_CURRENCY_ISO]
                ?.trim()
                ?.uppercase()
                ?.takeIf { it.isNotBlank() }
                ?: ""
            val secondary = prefs[Keys.SECONDARY_CURRENCY_ISOS]
                ?.split(",")
                ?.map { it.trim().uppercase() }
                ?.filter { it.isNotBlank() && it != primary }
                ?.distinct()
                ?: emptyList()
            val rawDecimals = prefs[Keys.DECIMAL_PLACES] ?: 0
            val decimalPlaces = if (rawDecimals in listOf(0, 1, 2)) rawDecimals else 0

            UserPreferences(
                language = prefs[Keys.LANGUAGE]
                    ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                    ?: AppLanguage.ARABIC,
                digitStyle = prefs[Keys.DIGIT_STYLE]
                    ?.let { runCatching { DigitStyle.valueOf(it) }.getOrNull() }
                    ?: DigitStyle.LATIN,
                decimalPlaces = decimalPlaces,
                groupingEnabled = prefs[Keys.GROUPING_ENABLED] ?: true,
                currencySymbolPosition = prefs[Keys.CURRENCY_SYMBOL_POSITION]
                    ?.let { runCatching { HorizontalPlacement.valueOf(it) }.getOrNull() }
                    ?: HorizontalPlacement.LEFT,
                signPosition = prefs[Keys.SIGN_POSITION]
                    ?.let { runCatching { HorizontalPlacement.valueOf(it) }.getOrNull() }
                    ?: HorizontalPlacement.LEFT,
                themePreference = prefs[Keys.THEME_PREFERENCE]
                    ?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                    ?: ThemePreference.SYSTEM,
                primaryCurrencyIso = primary,
                secondaryCurrencyIsos = secondary,
                firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK]
                    ?.let { runCatching { FirstDayOfWeek.valueOf(it) }.getOrNull() }
                    ?: FirstDayOfWeek.SATURDAY,
                isOnboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: primary.isNotBlank(),
                isLoaded = true
            )
        }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setDigitStyle(digitStyle: DigitStyle) {
        dataStore.edit { it[Keys.DIGIT_STYLE] = digitStyle.name }
    }

    suspend fun setDecimalPlaces(places: Int) {
        val clamped = if (places in listOf(0, 1, 2)) places else 0
        dataStore.edit { it[Keys.DECIMAL_PLACES] = clamped }
    }

    suspend fun setGroupingEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.GROUPING_ENABLED] = enabled }
    }

    suspend fun setCurrencySymbolPosition(position: HorizontalPlacement) {
        dataStore.edit { it[Keys.CURRENCY_SYMBOL_POSITION] = position.name }
    }

    suspend fun setSignPosition(position: HorizontalPlacement) {
        dataStore.edit { it[Keys.SIGN_POSITION] = position.name }
    }

    suspend fun setThemePreference(themePreference: ThemePreference) {
        dataStore.edit { it[Keys.THEME_PREFERENCE] = themePreference.name }
    }

    suspend fun completeCurrencySetup(primaryIso: String, secondaryIsos: List<String>) {
        completeOnboarding(primaryIso = primaryIso, secondaryIsos = secondaryIsos)
    }

    suspend fun completeOnboarding(primaryIso: String, secondaryIsos: List<String>) {
        val cleanPrimary = primaryIso.trim().uppercase()
        if (cleanPrimary.isBlank()) return
        val cleanSecondary = secondaryIsos
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() && it != cleanPrimary }
            .distinct()
        dataStore.edit { prefs ->
            prefs[Keys.PRIMARY_CURRENCY_ISO] = cleanPrimary
            prefs[Keys.SECONDARY_CURRENCY_ISOS] = cleanSecondary.joinToString(",")
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun setPrimaryCurrency(iso: String) {
        val cleanIso = iso.trim().uppercase()
        if (cleanIso.isBlank()) return
        dataStore.edit { prefs ->
            prefs[Keys.PRIMARY_CURRENCY_ISO] = cleanIso
            val existingSecondary = prefs[Keys.SECONDARY_CURRENCY_ISOS]
                ?.split(",")
                ?.map { it.trim().uppercase() }
                ?.filter { it.isNotBlank() && it != cleanIso }
                ?.distinct()
                ?: emptyList()
            prefs[Keys.SECONDARY_CURRENCY_ISOS] = existingSecondary.joinToString(",")
        }
    }

    suspend fun toggleSecondaryCurrency(iso: String) {
        val cleanIso = iso.trim().uppercase()
        if (cleanIso.isBlank()) return
        dataStore.edit { prefs ->
            val primary = prefs[Keys.PRIMARY_CURRENCY_ISO]?.trim()?.uppercase().orEmpty()
            if (cleanIso == primary) return@edit
            val current = prefs[Keys.SECONDARY_CURRENCY_ISOS]
                ?.split(",")
                ?.map { it.trim().uppercase() }
                ?.filter { it.isNotBlank() && it != primary }
                ?.toMutableList()
                ?: mutableListOf()
            if (current.contains(cleanIso)) {
                current.remove(cleanIso)
            } else {
                current.add(cleanIso)
            }
            prefs[Keys.SECONDARY_CURRENCY_ISOS] = current.distinct().joinToString(",")
        }
    }

    suspend fun setFirstDayOfWeek(firstDay: FirstDayOfWeek) {
        dataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = firstDay.name }
    }
}
