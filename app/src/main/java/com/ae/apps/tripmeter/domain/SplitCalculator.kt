package com.ae.apps.tripmeter.domain

/**
 * Splits one expense between the members who share it.
 *
 * Each member owes an equal part, in minor units. When the amount does not divide evenly, the
 * first members in the list owe one minor unit more, so the parts always add up to the amount.
 * The payer is owed the whole amount, whether or not they are one of the members.
 */
object SplitCalculator {

    /**
     * @param amount the expense, in minor units
     * @param memberIds the members sharing the expense; blank and repeated ids are ignored
     * @param payerId who paid, or null if unknown
     * @return each member's share: positive when they owe, negative when they are owed. The
     * shares sum to zero when [payerId] is set. Empty if there are no members or [amount] is not
     * above zero.
     */
    fun split(amount: Long, memberIds: List<String>, payerId: String?): Map<String, Long> {
        val members = memberIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (members.isEmpty() || amount <= 0) return emptyMap()

        val part = amount / members.size
        val remainder = amount % members.size
        val shares = LinkedHashMap<String, Long>()
        members.forEachIndexed { index, member ->
            shares[member] = part + if (index < remainder) 1 else 0
        }
        if (!payerId.isNullOrBlank()) {
            val payer = payerId.trim()
            shares[payer] = (shares[payer] ?: 0) - amount
        }
        return shares
    }

    /** Adds up the shares of several expenses per member. */
    fun balances(splits: List<Map<String, Long>>): Map<String, Long> {
        val balances = LinkedHashMap<String, Long>()
        for (split in splits) {
            for ((member, share) in split) {
                balances[member] = (balances[member] ?: 0) + share
            }
        }
        return balances
    }
}
