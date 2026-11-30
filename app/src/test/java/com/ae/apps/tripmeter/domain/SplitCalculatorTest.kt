package com.ae.apps.tripmeter.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitCalculatorTest {

    @Test
    fun split_payerIsAMember_payerIsOwedTheOthersParts() {
        assertEquals(
            mapOf("A" to -20000L, "B" to 10000L, "C" to 10000L),
            SplitCalculator.split(30000, listOf("A", "B", "C"), "A")
        )
    }

    @Test
    fun split_payerIsNotAMember_payerIsOwedTheWholeAmount() {
        assertEquals(
            mapOf("B" to 15000L, "C" to 15000L, "A" to -30000L),
            SplitCalculator.split(30000, listOf("B", "C"), "A")
        )
    }

    @Test
    fun split_unevenAmount_firstMembersOweTheRemainder() {
        val shares = SplitCalculator.split(10000, listOf("A", "B", "C"), null)

        assertEquals(mapOf("A" to 3334L, "B" to 3333L, "C" to 3333L), shares)
        assertEquals(10000L, shares.values.sum())
    }

    @Test
    fun split_alwaysSumsToZeroWithAPayer() {
        for (amount in listOf(1L, 2L, 7L, 100L, 9999L, 10001L)) {
            for (members in listOf(
                listOf("A"),
                listOf("A", "B"),
                listOf("B", "C", "D"),
                listOf("A", "B", "C", "D", "E", "F", "G")
            )) {
                val shares = SplitCalculator.split(amount, members, "A")
                assertEquals("amount $amount, members $members", 0L, shares.values.sum())
            }
        }
    }

    @Test
    fun split_ignoresRepeatedMembers() {
        assertEquals(
            mapOf("A" to -5000L, "B" to 5000L),
            SplitCalculator.split(10000, listOf("A", "B", "A"), "A")
        )
    }

    @Test
    fun parts_addUpToTheAmountAndDoNotIncludeThePayer() {
        val parts = SplitCalculator.parts(10000L, listOf(1L, 2L, 3L))

        assertEquals(mapOf(1L to 3334L, 2L to 3333L, 3L to 3333L), parts)
        assertEquals(
            mapOf(1L to 3334L, 2L to 3333L, 3L to 3333L, 4L to -10000L),
            SplitCalculator.shares(parts, 10000L, 4L)
        )
    }

    @Test
    fun split_noMembersOrNoAmount_isEmpty() {
        assertTrue(SplitCalculator.split(10000, emptyList(), "A").isEmpty())
        assertTrue(SplitCalculator.split(0, listOf("A", "B"), "A").isEmpty())
        assertTrue(SplitCalculator.split(-100, listOf("A", "B"), "A").isEmpty())
    }

    @Test
    fun balances_addsSharesPerMember() {
        val balances = SplitCalculator.balances(
            listOf(
                SplitCalculator.split(30000, listOf("A", "B", "C"), "A"),
                SplitCalculator.split(6000, listOf("B", "C"), "C")
            )
        )

        assertEquals(mapOf("A" to -20000L, "B" to 13000L, "C" to 7000L), balances)
    }
}
