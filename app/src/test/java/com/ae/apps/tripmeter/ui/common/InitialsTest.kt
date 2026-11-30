package com.ae.apps.tripmeter.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class InitialsTest {

    @Test
    fun firstLettersOfFirstAndLastWords() {
        assertEquals("AB", Initials.of("Aarav Burns"))
        assertEquals("AL", Initials.of("ana maria lopez"))
        assertEquals("P", Initials.of("Priya"))
        assertEquals("AB", Initials.of("  Aarav   Burns  "))
    }

    @Test
    fun fallbackMemberNamesStayDistinct() {
        assertEquals("M1", Initials.of("Member 1"))
        assertEquals("M2", Initials.of("Member 2"))
    }

    @Test
    fun lettersOutsideTheBasicPlaneAreKeptWhole() {
        assertEquals("𝐀B", Initials.of("𝐀lpha Beta"))
    }

    @Test
    fun blankName_isAQuestionMark() {
        assertEquals("?", Initials.of("   "))
    }
}
