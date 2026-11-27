package com.ae.apps.tripmeter.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberInputsTest {

    @Test
    fun parseDecimal_validNumbers() {
        assertEquals(12.0, NumberInputs.parseDecimal("12")!!, 0.0)
        assertEquals(12.5, NumberInputs.parseDecimal("12.5")!!, 0.0)
        assertEquals(0.5, NumberInputs.parseDecimal(".5")!!, 0.0)
        assertEquals(3.0, NumberInputs.parseDecimal("3.")!!, 0.0)
        assertEquals(12.5, NumberInputs.parseDecimal(" 12.5 ")!!, 0.0)
        assertEquals(-4.0, NumberInputs.parseDecimal("-4")!!, 0.0)
    }

    @Test
    fun parseDecimal_commaAsDecimalSeparator() {
        assertEquals(12.5, NumberInputs.parseDecimal("12,5")!!, 0.0)
    }

    @Test
    fun parseDecimal_invalidInput_returnsNull() {
        val invalid = listOf(null, "", "   ", ".", "-", "1.2.3", "abc", "NaN", "Infinity", "1e999")
        for (text in invalid) {
            assertNull("'$text'", NumberInputs.parseDecimal(text))
        }
    }
}
