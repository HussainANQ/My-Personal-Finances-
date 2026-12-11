package com.example.core.data.local.entity

import java.util.Calendar

/**
 * Enumerates supported financial domain classifications and user preference options.
 *
 * 1. Input Data: Raw enum names persisted as Room TEXT columns or DataStore strings.
 * 2. Processing & Transformation: Mapped to/from strongly typed Kotlin enums via Room
 *    [FinanceTypeConverters] and [UserPreferencesRepository].
 * 3. Output & Flow Destination: Consumed by Room Entities, Repositories, ViewModels, and Compose UI.
 * 4. End-to-End Data Flow: UI Selection -> ViewModel Event -> Repository -> Room/DataStore -> UI State.
 */
enum class IncomeFrequency {
    ONE_TIME,
    WEEKLY,
    MONTHLY,
    YEARLY
}

enum class DebtType {
    /** Money the user owes to another person or institution. */
    DEBT_OWED,
    /** Money owed to the user by another person (receivable). */
    LOAN_RECEIVABLE
}

enum class AppLanguage(val tag: String) {
    ENGLISH("en"),
    ARABIC("ar")
}

enum class DigitStyle {
    /** Standard 0-9 Western/Latin digits with '.' decimal point and ',' thousands separator. */
    LATIN,
    /** Arabic-Indic digits (٠-٩) when Arabic language is active. */
    LOCALE_ARABIC
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}

enum class FirstDayOfWeek(val calendarConstant: Int) {
    SATURDAY(Calendar.SATURDAY),
    SUNDAY(Calendar.SUNDAY),
    MONDAY(Calendar.MONDAY)
}

enum class TimePeriodFilter {
    WEEKLY,
    MONTHLY,
    YEARLY,
    ALL_TIME
}

enum class HorizontalPlacement {
    LEFT,
    RIGHT
}

enum class CategoryType {
    EXPENSE,
    INCOME
}

enum class WalletType {
    CASH,
    BANK_ACCOUNT,
    DIGITAL_WALLET
}

enum class WalletMovementType {
    RECEIVE,
    SEND,
    TRANSFER,
    EXCHANGE
}
