package com.ae.apps.tripmeter.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Amounts of money are whole minor units (cents, paise) held in a [Long], so sums and splits are
 * exact. Conversion to and from decimal amounts happens only at the edges (input, display, the
 * version 1 database, which stores decimal amounts).
 */
object Money {

    private const val MINOR_UNITS = 100

    /** Converts a decimal amount, such as 12.5, to minor units (1250), rounding half up. */
    fun toMinor(amount: Double): Long = BigDecimal.valueOf(amount)
        .movePointRight(2)
        .setScale(0, RoundingMode.HALF_UP)
        .toLong()

    /** Converts minor units back to a decimal amount. */
    fun toMajor(minor: Long): Double = minor.toDouble() / MINOR_UNITS

    /** Formats minor units with two decimals for [locale], without a currency symbol. */
    fun format(minor: Long, locale: Locale = Locale.getDefault()): String {
        val format = NumberFormat.getNumberInstance(locale)
        format.minimumFractionDigits = 2
        format.maximumFractionDigits = 2
        return format.format(BigDecimal.valueOf(minor, 2))
    }
}
