package com.example

import com.example.core.i18n.InputLimits
import com.example.core.money.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {

    @Test
    fun parseRoundsHalfUpToFourDecimalPlaces() {
        assertEquals(123_457L, Money.parse("12.34567"))
        assertEquals(123_400L, Money.parse("12.34"))
        assertEquals(0L, Money.parse("0."))
        assertEquals(5_000_000L, Money.parse("500"))
    }

    @Test
    fun parseRejectsBlankInvalidAndOutOfRangeText() {
        assertNull(Money.parse(""))
        assertNull(Money.parse("   "))
        assertNull(Money.parse("abc"))
        assertNull(Money.parse("100000000001"))
        assertNull(Money.parse("999999999999999999999"))
        assertEquals(Money.MAX_ENTRY_E4, Money.parse("100000000000"))
    }

    @Test
    fun parseOrZeroStripsGroupingCommasAndTreatsInvalidAsZero() {
        assertEquals(12_345_670L, Money.parseOrZero("1,234.567"))
        assertEquals(0L, Money.parseOrZero("not a number"))
        assertEquals(0L, Money.parseOrZero(""))
    }

    @Test
    fun sumsAreExactWhereDoubleDrifts() {
        val doubleSum = (1..10).sumOf { 0.1 }
        assertNotEquals(1.0, doubleSum, 0.0)

        val tenth = Money.parse("0.1")!!
        val exactSum = (1..10).sumOf { tenth }
        assertEquals(Money.parse("1")!!, exactSum)
        assertEquals(Money.parse("0.3")!!, Money.parse("0.1")!! + Money.parse("0.2")!!)
    }

    @Test
    fun plainStringRoundsHalfUpToRequestedPlaces() {
        assertEquals("12.34", Money.toPlainString(123_400L, 2))
        assertEquals("12.35", Money.toPlainString(123_456L, 2))
        assertEquals("12", Money.toPlainString(123_456L, 0))
        assertEquals("12.3456", Money.toPlainString(123_456L, 9))
    }

    @Test
    fun exactPlainStringNeverRoundsAndTrimsTrailingZeros() {
        assertEquals("12.5", Money.toExactPlainString(125_000L))
        assertEquals("100", Money.toExactPlainString(1_000_000L))
        assertEquals("12.3456", Money.toExactPlainString(123_456L))
        assertEquals("0", Money.toExactPlainString(0L))
        // Re-saving the prefilled text must reproduce the stored value exactly.
        listOf(125_000L, 1L, 123_456L, 1_000_000L, Money.MAX_ENTRY_E4).forEach { stored ->
            assertEquals(stored, Money.parse(Money.toExactPlainString(stored)))
        }
    }

    @Test
    fun editingWithZeroDisplayDecimalsDoesNotCorruptTheAmount() {
        val stored = Money.parse("12.50")!!
        assertEquals("13", Money.toPlainString(stored, 0)) // display rounding is fine for labels
        val prefill = Money.toExactPlainString(stored)
        assertEquals("12.5", prefill)
        assertEquals(stored, Money.parseOrZero(prefill))
    }

    @Test
    fun plainStringDownNeverExceedsTheValue() {
        assertEquals("12", Money.toPlainStringDown(125_000L, 0))
        assertEquals("12.5", Money.toPlainStringDown(125_000L, 1))
        assertEquals("1.24", Money.toPlainStringDown(12_499L, 2))
        assertEquals("1", Money.toPlainStringDown(12_500L, 0))
    }

    @Test
    fun convertMultipliesByRateExactlyAndRoundsHalfUp() {
        assertEquals(Money.parse("375")!!, Money.convert(Money.parse("100")!!, 3.75))
        assertEquals(Money.parse("92")!!, Money.convert(Money.parse("100")!!, 0.92))
        assertNull(Money.convert(100L, Double.NaN))
        assertNull(Money.convert(Money.MAX_ENTRY_E4, 1_000.0))
    }

    @Test
    fun ratioHandlesZeroDenominator() {
        assertEquals(3.75, Money.ratio(Money.parse("375")!!, Money.parse("100")!!), 1e-9)
        assertEquals(0.0, Money.ratio(1L, 0L), 0.0)
    }

    @Test
    fun amountInputIsClampedToGlobalCeilingAndExplicitMax() {
        assertEquals(
            "100000000000",
            InputLimits.sanitizeClampedAmountInput("999999999999999", decimalPlaces = 0)
        )
        assertEquals(
            "100000000000",
            InputLimits.sanitizeClampedAmountInput("100000000001", decimalPlaces = 0)
        )
        assertEquals(
            "250.00",
            InputLimits.sanitizeClampedAmountInput("500.75", decimalPlaces = 2, maxAmountE4 = Money.parse("250")!!)
        )
        assertEquals("", InputLimits.sanitizeClampedAmountInput("5", decimalPlaces = 2, maxAmountE4 = 0L))
        // A clamp must round down: with 0 decimals a 12.50 maximum becomes "12", never "13".
        val clamped = InputLimits.sanitizeClampedAmountInput(
            "99", decimalPlaces = 0, maxAmountE4 = Money.parse("12.50")!!
        )
        assertEquals("12", clamped)
        assertEquals(true, Money.parseOrZero(clamped) <= Money.parse("12.50")!!)
    }
}
