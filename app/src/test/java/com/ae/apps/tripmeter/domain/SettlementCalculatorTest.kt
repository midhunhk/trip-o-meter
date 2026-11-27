package com.ae.apps.tripmeter.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettlementCalculatorTest {

    @Test
    fun settle_oneCreditor_everyonePaysThem() {
        val transfers = SettlementCalculator.settle(
            mapOf(
                "A" to -20000L,
                "B" to 13000L,
                "C" to 7000L
            )
        )

        assertEquals(listOf(Transfer("B", "A", 13000), Transfer("C", "A", 7000)), transfers)
    }

    @Test
    fun settle_largestDebtPaysLargestCreditFirst() {
        val transfers = SettlementCalculator.settle(
            mapOf("A" to -5000L, "B" to -3000L, "C" to 6000L, "D" to 2000L)
        )

        // C pays A first; then D's 2000 is the largest debt left, ahead of C's remaining 1000
        assertEquals(
            listOf(Transfer("C", "A", 5000), Transfer("D", "B", 2000), Transfer("C", "B", 1000)),
            transfers
        )
    }

    @Test
    fun settle_settlesEveryBalanceInAtMostNMinusOneTransfers() {
        val balances = mapOf("A" to -1234L, "B" to 500L, "C" to -766L, "D" to 1000L, "E" to 500L)

        val transfers = SettlementCalculator.settle(balances)

        assertTrue(transfers.size <= balances.size - 1)
        val after = balances.toMutableMap()
        for (t in transfers) {
            after[t.from] = after.getValue(t.from) - t.amount
            after[t.to] = after.getValue(t.to) + t.amount
        }
        assertTrue(after.values.all { it == 0L })
    }

    @Test
    fun settle_nothingOwed_noTransfers() {
        assertTrue(SettlementCalculator.settle(emptyMap()).isEmpty())
        assertTrue(SettlementCalculator.settle(mapOf("A" to 0L, "B" to 0L)).isEmpty())
    }
}
