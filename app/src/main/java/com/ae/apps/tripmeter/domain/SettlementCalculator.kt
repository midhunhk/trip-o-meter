package com.ae.apps.tripmeter.domain

/** [from] pays [to] an [amount] in minor units. */
data class Transfer(val from: String, val to: String, val amount: Long)

/**
 * Works out who pays whom to settle a trip.
 *
 * The largest debt is always paid to the largest credit first, which settles n members in at
 * most n - 1 transfers.
 */
object SettlementCalculator {

    /**
     * @param balances each member's balance: positive when they owe, negative when they are
     * owed, as returned by [SplitCalculator.balances]. Should sum to zero; any difference is left
     * unsettled.
     */
    fun settle(balances: Map<String, Long>): List<Transfer> {
        val debtors = balances.filterValues { it > 0 }.map { it.key to it.value }.toMutableList()
        val creditors = balances.filterValues { it < 0 }.map { it.key to -it.value }.toMutableList()
        val transfers = mutableListOf<Transfer>()

        while (debtors.isNotEmpty() && creditors.isNotEmpty()) {
            debtors.sortByDescending { it.second }
            creditors.sortByDescending { it.second }
            val (debtor, owes) = debtors[0]
            val (creditor, owed) = creditors[0]
            val amount = minOf(owes, owed)
            transfers += Transfer(from = debtor, to = creditor, amount = amount)

            if (owes == amount) debtors.removeAt(0) else debtors[0] = debtor to owes - amount
            if (owed == amount) creditors.removeAt(0) else creditors[0] = creditor to owed - amount
        }
        return transfers
    }
}
