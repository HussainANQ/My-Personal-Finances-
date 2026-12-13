package com.example.core.i18n

import com.example.core.data.local.entity.AppLanguage
import com.example.core.data.local.entity.DigitStyle
import com.example.core.data.local.entity.FirstDayOfWeek
import com.example.core.data.local.entity.HorizontalPlacement
import com.example.core.data.local.entity.TimePeriodFilter
import com.example.core.data.preferences.UserPreferences
import com.example.core.money.Money
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

private const val LRI = "\u2066"
private const val PDI = "\u2069"

/**
 * Locale-aware currency, percentage, date, time, editable amount, and period-range formatting engine.
 *
 * Numeric display settings ([DigitStyle], decimal places, grouping separator, currency symbol
 * left/right placement, and sign left/right placement) are applied strictly from user preferences
 * and remain intact regardless of whether [AppLanguage] is Arabic or English.
 */
object LocaleNumberFormatter {

    /** Most fractional digits an exchange-rate field accepts. */
    private const val MAX_RATE_DECIMALS = 12

    /** Rates below this are formatted by significant digits instead of a fixed 6 decimals. */
    private const val TINY_RATE_THRESHOLD = 0.001

    private val latinSymbols = DecimalFormatSymbols(Locale.US).apply {
        decimalSeparator = '.'
        groupingSeparator = ','
    }

    private fun toArabicIndicDigits(input: String): String {
        val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val builder = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                builder.append(arabicDigits[ch - '0'])
            } else {
                builder.append(ch)
            }
        }
        return builder.toString()
    }

    fun toAsciiDigits(input: String): String {
        val builder = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> builder.append(('0'.code + (ch - '٠')).toChar())
                in '۰'..'۹' -> builder.append(('0'.code + (ch - '۰')).toChar())
                else -> builder.append(ch)
            }
        }
        return builder.toString()
    }

    /**
     * Normalizes user-typed numeric text into canonical ASCII decimal form (`"1234.56"`) clamped to
     * [decimalPlaces] fractional digits. If [decimalPlaces] == 0, decimal points are disallowed.
     */
    fun sanitizeAmountInput(input: String, decimalPlaces: Int): String {
        val clampedDecimals = decimalPlaces.coerceIn(0, 4)
        val normalized = toAsciiDigits(input)
        val out = StringBuilder()
        var hasDot = false
        var fractionCount = 0

        for (ch in normalized) {
            when {
                ch in '0'..'9' -> {
                    if (hasDot) {
                        if (fractionCount < clampedDecimals) {
                            out.append(ch)
                            fractionCount++
                        }
                    } else {
                        out.append(ch)
                    }
                }
                (ch == '.' || ch == '٫') && !hasDot -> {
                    hasDot = true
                    if (clampedDecimals > 0) {
                        if (out.isEmpty()) out.append('0')
                        out.append('.')
                    }
                }
            }
        }
        return out.toString()
    }

    /**
     * Converts a money amount ([amountE4], internal units) into an editable raw ASCII decimal
     * string matched to [decimalPlaces].
     */
    fun formatRawEditableAmount(amountE4: Long, decimalPlaces: Int): String =
        Money.toPlainString(amountE4, decimalPlaces)

    /**
     * Editable text for a value that is already stored (edit forms, quick-pay presets): the exact
     * amount, never rounded to the display decimals, so saving without changes keeps it intact.
     */
    fun formatExactEditableAmount(amountE4: Long): String =
        Money.toExactPlainString(amountE4)

    /**
     * Sanitizes user-typed exchange rate strings allowing up to [maxDecimals] fractional digits
     * even when the display currency decimal preference is set to 0.
     */
    fun sanitizeExchangeRateInput(input: String, maxDecimals: Int = MAX_RATE_DECIMALS): String {
        val clampedDecimals = maxDecimals.coerceIn(1, MAX_RATE_DECIMALS)
        val normalized = toAsciiDigits(input)
        val out = StringBuilder()
        var hasDot = false
        var fractionCount = 0

        for (ch in normalized) {
            when {
                ch in '0'..'9' -> {
                    if (hasDot) {
                        if (fractionCount < clampedDecimals) {
                            out.append(ch)
                            fractionCount++
                        }
                    } else {
                        out.append(ch)
                    }
                }
                (ch == '.' || ch == '٫') && !hasDot -> {
                    hasDot = true
                    if (out.isEmpty()) out.append('0')
                    out.append('.')
                }
            }
        }
        return out.toString().take(15)
    }

    /**
     * Formats an exchange rate into an editable ASCII string trimming trailing unnecessary zeros.
     */
    fun formatExchangeRateEditable(rate: Double): String {
        if (rate <= 0.0 || !rate.isFinite()) return ""
        if (rate < TINY_RATE_THRESHOLD) {
            // A fixed 6 decimals would collapse very small rates (e.g. 1 IRR in USD) to zero, so keep
            // 6 significant digits, limited to what the input field accepts.
            val significant = BigDecimal(rate).round(MathContext(6, RoundingMode.HALF_UP))
            val capped = if (significant.scale() > MAX_RATE_DECIMALS) {
                significant.setScale(MAX_RATE_DECIMALS, RoundingMode.HALF_UP)
            } else {
                significant
            }
            return if (capped.signum() == 0) "" else capped.stripTrailingZeros().toPlainString()
        }
        val formatted = String.format(Locale.US, "%.6f", rate)
        return formatted.trimEnd('0').trimEnd('.')
    }

    fun applyDigitStyle(
        input: String,
        digitStyle: DigitStyle
    ): String {
        return if (digitStyle == DigitStyle.LOCALE_ARABIC) {
            toArabicIndicDigits(input)
        } else {
            input
        }
    }

    fun applyDigitStyle(
        input: String,
        @Suppress("UNUSED_PARAMETER") language: AppLanguage,
        digitStyle: DigitStyle
    ): String = applyDigitStyle(input, digitStyle)

    /**
     * Formats a plain (non-money) number such as a percentage. Money must go through
     * [formatMoneyDecimal] / [formatCurrency] so it is never converted to floating point.
     */
    fun formatDecimal(
        amount: Double,
        @Suppress("UNUSED_PARAMETER") language: AppLanguage = AppLanguage.ENGLISH,
        digitStyle: DigitStyle = DigitStyle.LATIN,
        pattern: String? = null,
        decimalPlaces: Int = 2,
        groupingEnabled: Boolean = true
    ): String {
        val resolvedPattern = pattern ?: run {
            val places = decimalPlaces.coerceIn(0, 4)
            val prefix = if (groupingEnabled) "#,##0" else "##0"
            if (places == 0) prefix else "$prefix." + "0".repeat(places)
        }
        val formatter = DecimalFormat(resolvedPattern, latinSymbols)
        return applyDigitStyle(formatter.format(amount), digitStyle)
    }

    /** Formats a money amount ([amountE4], internal units) exactly, rounding HALF_UP for display. */
    fun formatMoneyDecimal(
        amountE4: Long,
        digitStyle: DigitStyle = DigitStyle.LATIN,
        decimalPlaces: Int = 2,
        groupingEnabled: Boolean = true
    ): String {
        val places = decimalPlaces.coerceIn(0, 4)
        val prefix = if (groupingEnabled) "#,##0" else "##0"
        val pattern = if (places == 0) prefix else "$prefix." + "0".repeat(places)
        val formatter = DecimalFormat(pattern, latinSymbols).apply { roundingMode = RoundingMode.HALF_UP }
        return applyDigitStyle(formatter.format(Money.toBigDecimal(amountE4)), digitStyle)
    }

    fun formatCurrency(
        amountE4: Long,
        currencyIso: String,
        preferences: UserPreferences,
        showSign: Boolean = false,
        isolateBidi: Boolean = true
    ): String = formatCurrency(
        amountE4 = amountE4,
        currencyIso = currencyIso,
        language = preferences.language,
        digitStyle = preferences.digitStyle,
        showSign = showSign,
        decimalPlaces = preferences.decimalPlaces,
        groupingEnabled = preferences.groupingEnabled,
        currencySymbolPosition = preferences.currencySymbolPosition,
        signPosition = preferences.signPosition,
        isolateBidi = isolateBidi
    )

    fun formatCurrency(
        amountE4: Long,
        currencyIso: String,
        @Suppress("UNUSED_PARAMETER") language: AppLanguage,
        digitStyle: DigitStyle,
        showSign: Boolean = false,
        decimalPlaces: Int = 2,
        groupingEnabled: Boolean = true,
        currencySymbolPosition: HorizontalPlacement = HorizontalPlacement.LEFT,
        signPosition: HorizontalPlacement = HorizontalPlacement.LEFT,
        isolateBidi: Boolean = true
    ): String {
        val info = CurrencyCatalog.findByIso(currencyIso)
        val absFormatted = formatMoneyDecimal(
            amountE4 = abs(amountE4),
            digitStyle = digitStyle,
            decimalPlaces = decimalPlaces,
            groupingEnabled = groupingEnabled
        )
        val sign = when {
            amountE4 < 0L -> "-"
            showSign && amountE4 > 0L -> "+"
            else -> ""
        }
        val core = if (currencySymbolPosition == HorizontalPlacement.LEFT) {
            "${info.symbol} $absFormatted"
        } else {
            "$absFormatted ${info.symbol}"
        }
        val combined = when {
            sign.isEmpty() -> core
            signPosition == HorizontalPlacement.LEFT -> "$sign$core"
            else -> "$core$sign"
        }
        return if (isolateBidi) "$LRI$combined$PDI" else combined
    }

    fun formatPercent(
        ratio: Double,
        language: AppLanguage,
        digitStyle: DigitStyle,
        groupingEnabled: Boolean = true
    ): String {
        val pct = (ratio * 100.0).coerceIn(0.0, 999.9)
        val pattern = if (groupingEnabled) "#,##0.0" else "##0.0"
        val formatted = formatDecimal(pct, language, digitStyle, pattern = pattern)
        return "$LRI$formatted%$PDI"
    }

    fun formatDate(
        epochMillis: Long,
        language: AppLanguage,
        digitStyle: DigitStyle
    ): String {
        val locale = if (language == AppLanguage.ARABIC) Locale.forLanguageTag("ar") else Locale.US
        val sdf = SimpleDateFormat("dd MMM yyyy", locale)
        return applyDigitStyle(sdf.format(Date(epochMillis)), digitStyle)
    }

    fun formatTime(
        epochMillis: Long,
        language: AppLanguage,
        digitStyle: DigitStyle
    ): String {
        val locale = if (language == AppLanguage.ARABIC) Locale.forLanguageTag("ar") else Locale.US
        val sdf = SimpleDateFormat("hh:mm a", locale)
        return applyDigitStyle(sdf.format(Date(epochMillis)), digitStyle)
    }

    fun formatDateTime(
        epochMillis: Long,
        language: AppLanguage,
        digitStyle: DigitStyle
    ): String = "${formatDate(epochMillis, language, digitStyle)} • ${formatTime(epochMillis, language, digitStyle)}"

    /**
     * Merges a UTC calendar date selection from M3 DatePicker with the existing local hour & minute.
     */
    fun mergeDateWithExistingTime(existingEpochMillis: Long, pickedUtcMidnightMillis: Long): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = pickedUtcMidnightMillis
        }
        val localCal = Calendar.getInstance().apply {
            timeInMillis = existingEpochMillis
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        }
        return localCal.timeInMillis
    }

    /**
     * Updates only the hour and minute of [existingEpochMillis] while preserving its calendar date.
     */
    fun updateTimeKeepingDate(existingEpochMillis: Long, hourOfDay: Int, minute: Int): Long {
        val localCal = Calendar.getInstance().apply {
            timeInMillis = existingEpochMillis
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return localCal.timeInMillis
    }

    fun startOfDayMillis(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /**
     * Calculates inclusive start and end epoch milliseconds for the current week based on [firstDayOfWeek].
     */
    fun currentWeekBoundsMillis(firstDayOfWeek: FirstDayOfWeek): Pair<Long, Long> =
        periodBoundsMillis(
            period = TimePeriodFilter.WEEKLY,
            offset = 0,
            firstDayOfWeek = firstDayOfWeek
        )

    /**
     * Calculates inclusive start and end epoch milliseconds for [period] shifted by [offset]
     * (0 = current, -1 = previous, etc.), honoring [firstDayOfWeek] for weekly views.
     */
    fun periodBoundsMillis(
        period: TimePeriodFilter,
        offset: Int = 0,
        firstDayOfWeek: FirstDayOfWeek = FirstDayOfWeek.SATURDAY
    ): Pair<Long, Long> {
        if (period == TimePeriodFilter.ALL_TIME) {
            return 0L to Long.MAX_VALUE
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return when (period) {
            TimePeriodFilter.WEEKLY -> {
                cal.firstDayOfWeek = firstDayOfWeek.calendarConstant
                while (cal.get(Calendar.DAY_OF_WEEK) != firstDayOfWeek.calendarConstant) {
                    cal.add(Calendar.DAY_OF_MONTH, -1)
                }
                if (offset != 0) cal.add(Calendar.DAY_OF_MONTH, offset * 7)
                val start = cal.timeInMillis
                cal.add(Calendar.DAY_OF_MONTH, 6)
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                start to cal.timeInMillis
            }
            TimePeriodFilter.MONTHLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                if (offset != 0) cal.add(Calendar.MONTH, offset)
                val start = cal.timeInMillis
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                start to cal.timeInMillis
            }
            TimePeriodFilter.YEARLY -> {
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                if (offset != 0) cal.add(Calendar.YEAR, offset)
                val start = cal.timeInMillis
                cal.set(Calendar.MONTH, Calendar.DECEMBER)
                cal.set(Calendar.DAY_OF_MONTH, 31)
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                start to cal.timeInMillis
            }
            TimePeriodFilter.ALL_TIME -> 0L to Long.MAX_VALUE
        }
    }

    fun formatPeriodRangeLabel(
        period: TimePeriodFilter,
        offset: Int,
        firstDayOfWeek: FirstDayOfWeek,
        language: AppLanguage,
        digitStyle: DigitStyle,
        allTimeLabel: String
    ): String {
        if (period == TimePeriodFilter.ALL_TIME) return allTimeLabel
        val (start, end) = periodBoundsMillis(period, offset, firstDayOfWeek)
        val locale = if (language == AppLanguage.ARABIC) Locale.forLanguageTag("ar") else Locale.US
        val raw = when (period) {
            TimePeriodFilter.WEEKLY -> {
                val fmt = SimpleDateFormat("dd MMM", locale)
                "${fmt.format(Date(start))} – ${fmt.format(Date(end))}"
            }
            TimePeriodFilter.MONTHLY -> {
                SimpleDateFormat("MMMM yyyy", locale).format(Date(start))
            }
            TimePeriodFilter.YEARLY -> {
                SimpleDateFormat("yyyy", locale).format(Date(start))
            }
            TimePeriodFilter.ALL_TIME -> allTimeLabel
        }
        return applyDigitStyle(raw, digitStyle)
    }
}
