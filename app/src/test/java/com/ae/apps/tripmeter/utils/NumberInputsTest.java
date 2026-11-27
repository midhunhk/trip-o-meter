package com.ae.apps.tripmeter.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class NumberInputsTest {

    @Test
    public void parseDecimal_validNumbers() {
        assertEquals(12f, NumberInputs.parseDecimal("12"), 0f);
        assertEquals(12.5f, NumberInputs.parseDecimal("12.5"), 0f);
        assertEquals(0.5f, NumberInputs.parseDecimal(".5"), 0f);
        assertEquals(3f, NumberInputs.parseDecimal("3."), 0f);
        assertEquals(12.5f, NumberInputs.parseDecimal(" 12.5 "), 0f);
        assertEquals(-4f, NumberInputs.parseDecimal("-4"), 0f);
    }

    @Test
    public void parseDecimal_commaAsDecimalSeparator() {
        assertEquals(12.5f, NumberInputs.parseDecimal("12,5"), 0f);
    }

    @Test
    public void parseDecimal_invalidInput_returnsNull() {
        assertNull(NumberInputs.parseDecimal(null));
        assertNull(NumberInputs.parseDecimal(""));
        assertNull(NumberInputs.parseDecimal("   "));
        assertNull(NumberInputs.parseDecimal("."));
        assertNull(NumberInputs.parseDecimal("-"));
        assertNull(NumberInputs.parseDecimal("1.2.3"));
        assertNull(NumberInputs.parseDecimal("abc"));
        assertNull(NumberInputs.parseDecimal("NaN"));
        assertNull(NumberInputs.parseDecimal("Infinity"));
        assertNull(NumberInputs.parseDecimal("1e999"));
    }
}
