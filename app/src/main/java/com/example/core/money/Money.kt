package com.example.core.money

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Exact money arithmetic helpers.
 *
 * Every monetary amount in the app is stored and summed as a [Long] count of 1/10,000ths of the
 * currency unit (a fixed internal scale, written `E4` in property names such as `amountE4`).
 * For example 12.34 SAR is stored as `123_400L`. A single fixed scale is used (instead of the
 * currency's own minor unit) because the user-facing decimal places are a display preference
 * (0-4) and must never change what is stored. Integer addition and subtraction are exact, so
 * totals never drift the way binary floating point (`Double`) does.
 *
 * 1. Input Data: decimal text typed by the user, or an exchange-rate multiplication.
 * 2. Processing & Transformation: parsed with [BigDecimal] and rounded HALF_UP to 4 places once,
 *    at the boundary. All later sums, differences and comparisons are plain `Long` arithmetic.
 * 3. Output & Flow Destination: Room stores the `Long`; formatters convert back through
 *    [toBigDecimal] for display.
 * 4. End-to-End Data Flow: text field -> [parse] -> entity `amountE4` -> Room INTEGER column ->
 *    repository sums -> formatter -> text.
 */
object Money {

    /** Number of decimal places kept internally. */
    const val SCALE_DIGITS: Int = 4

    /** 1 currency unit expressed in internal units. */
    const val SCALE: Long = 10_000L

    /**
     * Largest single entry accepted, in internal units: 100 billion currency units. Keeping each
     * entry this far below [Long.MAX_VALUE] leaves room for thousands of entries to be summed
     * without overflow.
     */
    const val MAX_ENTRY_E4: Long = 100_000_000_000L * SCALE

    /**
     * Parses plain decimal text (ASCII digits with an optional single `.`) into internal units.
     * Returns null for blank/invalid text or a value beyond [MAX_ENTRY_E4].
     */
    fun parse(text: String): Long? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val decimal = try {
            BigDecimal(trimmed)
        } catch (_: NumberFormatException) {
            return null
        }
        return fromBigDecimal(decimal)
    }

    /**
     * Parses user-entered text that may contain grouping commas. Blank, invalid or out-of-range
     * text yields 0, which callers treat as "no amount entered".
     */
    fun parseOrZero(text: String): Long = parse(text.replace(",", "")) ?: 0L

    /** Rounds HALF_UP to [SCALE_DIGITS] and converts; null if outside [-MAX_ENTRY_E4, MAX_ENTRY_E4]. */
    fun fromBigDecimal(value: BigDecimal): Long? {
        val scaled = value.setScale(SCALE_DIGITS, RoundingMode.HALF_UP).unscaledValue()
        if (scaled.bitLength() > 63) return null
        val result = scaled.toLong()
        return if (result > MAX_ENTRY_E4 || result < -MAX_ENTRY_E4) null else result
    }

    /** Whole currency units to internal units (e.g. for tests and defaults). */
    fun ofWholeUnits(units: Long): Long = Math.multiplyExact(units, SCALE)

    /** Exact decimal value of [amountE4]. */
    fun toBigDecimal(amountE4: Long): BigDecimal = BigDecimal.valueOf(amountE4, SCALE_DIGITS)

    /**
     * Plain, editable text for a text field (ASCII digits, `.` separator, no grouping), rounded
     * HALF_UP to [decimalPlaces] (clamped to 0..[SCALE_DIGITS]).
     */
    fun toPlainString(amountE4: Long, decimalPlaces: Int): String =
        toBigDecimal(amountE4)
            .setScale(decimalPlaces.coerceIn(0, SCALE_DIGITS), RoundingMode.HALF_UP)
            .toPlainString()

    /**
     * Like [toPlainString] but rounds toward zero, so the text never exceeds [amountE4]. Use it
     * when the text is a limit (e.g. a maximum the user may type), never for prefilling a stored
     * value.
     */
    fun toPlainStringDown(amountE4: Long, decimalPlaces: Int): String =
        toBigDecimal(amountE4)
            .setScale(decimalPlaces.coerceIn(0, SCALE_DIGITS), RoundingMode.DOWN)
            .toPlainString()

    /**
     * The stored value written out exactly (up to [SCALE_DIGITS] decimals, trailing zeros
     * trimmed), independent of the display-decimals preference. Use it to prefill an edit field
     * so that re-saving an entry without touching the amount can never change it.
     */
    fun toExactPlainString(amountE4: Long): String =
        toBigDecimal(amountE4).stripTrailingZeros().toPlainString()

    /**
     * Multiplies an amount by an exchange [rate] (a ratio, not money, so it stays a Double) and
     * rounds HALF_UP back to internal units. Returns null for a non-finite rate or overflow.
     */
    fun convert(amountE4: Long, rate: Double): Long? {
        if (!rate.isFinite()) return null
        val product = BigDecimal.valueOf(amountE4).multiply(BigDecimal.valueOf(rate))
        return fromBigDecimal(product.movePointLeft(SCALE_DIGITS))
    }

    /** Ratio of two amounts (e.g. an implied exchange rate); 0.0 when [denominatorE4] is 0. */
    fun ratio(numeratorE4: Long, denominatorE4: Long): Double =
        if (denominatorE4 == 0L) 0.0 else numeratorE4.toDouble() / denominatorE4.toDouble()
}
