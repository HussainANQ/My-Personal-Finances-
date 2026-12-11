package com.example.core.i18n

/**
 * Centralized character and numeric input bounds enforced consistently across UI fields and ViewModels.
 */
object InputLimits {
    const val MAX_TITLE_OR_NAME_LENGTH = 99
    const val MAX_NOTES_LENGTH = 999
    const val MAX_AMOUNT_CHARS = 15

    /**
     * Clamps numeric amount text so entered value never exceeds [maxAmount] (when provided)
     * and stays within [MAX_AMOUNT_CHARS].
     */
    fun sanitizeClampedAmountInput(
        rawInput: String,
        decimalPlaces: Int,
        maxAmount: Double? = null
    ): String {
        val sanitized = LocaleNumberFormatter.sanitizeAmountInput(rawInput, decimalPlaces)
            .take(MAX_AMOUNT_CHARS)
        if (maxAmount == null) return sanitized
        if (maxAmount <= 0.0) return ""
        if (sanitized.isEmpty()) return ""
        val parsed = sanitized.toDoubleOrNull() ?: return ""
        return if (parsed > maxAmount + 1e-6) {
            LocaleNumberFormatter.formatRawEditableAmount(maxAmount, decimalPlaces)
        } else {
            sanitized
        }
    }
}
