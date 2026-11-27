package com.ae.apps.tripmeter.domain

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {

    @Test
    fun toMinor_roundsHalfUp() {
        assertEquals(1250L, Money.toMinor(12.5))
        assertEquals(1L, Money.toMinor(0.005))
        assertEquals(0L, Money.toMinor(0.004))
        assertEquals(10L, Money.toMinor(0.1))
    }

    @Test
    fun toMinor_floatStoredByVersion1Database() {
        // 100 / 3 as a float was stored as 33.33333206176758
        assertEquals(3333L, Money.toMinor(33.333332f.toDouble()))
        assertEquals(12000L, Money.toMinor(120.0f.toDouble()))
    }

    @Test
    fun toMajor_isTheInverse() {
        assertEquals(12.5, Money.toMajor(1250), 0.0)
        assertEquals(-3.33, Money.toMajor(-333), 0.0)
    }

    @Test
    fun format_twoDecimalsForLocale() {
        assertEquals("1,250.50", Money.format(125050, Locale.US))
        assertEquals("-3.33", Money.format(-333, Locale.US))
        assertEquals("0.00", Money.format(0, Locale.US))
        assertEquals("1.250,50", Money.format(125050, Locale.GERMANY))
    }
}
