package com.example.core.i18n

import com.example.core.money.Money

/**
 * Centralized character and numeric input bounds enforced consistently across UI fields and ViewModels.
 */
object InputLimits {
    const val MAX_TITLE_OR_NAME_LENGTH = 99
    const val MAX_NOTES_LENGTH = 999
    const val MAX_AMOUNT_CHARS = 15

    /**
     * Clamps numeric amount text so the entered value never exceeds [maxAmountE4] (internal units,
     * when provided) or the global per-entry ceiling [Money.MAX_ENTRY_E4], and stays within
     * [MAX_AMOUNT_CHARS].
     */
    fun sanitizeClampedAmountInput(
        rawInput: String,
        decimalPlaces: Int,
        maxAmountE4: Long? = null
    ): String {
        val sanitized = LocaleNumberFormatter.sanitizeAmountInput(rawInput, decimalPlaces)
            .take(MAX_AMOUNT_CHARS)
        val limitE4 = minOf(maxAmountE4 ?: Money.MAX_ENTRY_E4, Money.MAX_ENTRY_E4)
        if (limitE4 <= 0L) return ""
        if (sanitized.isEmpty()) return ""
        val parsedE4 = Money.parse(sanitized)
        return if (parsedE4 == null || parsedE4 > limitE4) {
            LocaleNumberFormatter.formatRawEditableAmount(limitE4, decimalPlaces)
        } else {
            sanitized
        }
    }
}
