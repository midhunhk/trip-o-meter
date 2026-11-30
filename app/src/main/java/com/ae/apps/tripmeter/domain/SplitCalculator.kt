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
     * Each member's part of [amount], in minor units. The parts add up to [amount].
     *
     * @param memberIds the members sharing the expense; repeated ids are ignored
     * @return empty if there are no members or [amount] is not above zero
     */
    fun <K : Any> parts(amount: Long, memberIds: List<K>): Map<K, Long> {
        val members = memberIds.distinct()
        if (members.isEmpty() || amount <= 0) return emptyMap()

        val part = amount / members.size
        val remainder = amount % members.size
        val parts = LinkedHashMap<K, Long>()
        members.forEachIndexed { index, member ->
            parts[member] = part + if (index < remainder) 1 else 0
        }
        return parts
    }

    /**
     * What each member owes for one expense: positive when they owe, negative when they are
     * owed. Sums to zero when [payerId] is set.
     *
     * @param parts each member's part, as returned by [parts]
     * @param amount the expense, in minor units
     * @param payerId who paid, or null if unknown
     */
    fun <K : Any> shares(parts: Map<K, Long>, amount: Long, payerId: K?): Map<K, Long> {
        if (parts.isEmpty()) return emptyMap()
        val shares = LinkedHashMap(parts)
        if (payerId != null) shares[payerId] = (shares[payerId] ?: 0) - amount
        return shares
    }

    /** [parts] and [shares] in one step. */
    fun <K : Any> split(amount: Long, memberIds: List<K>, payerId: K?): Map<K, Long> =
        shares(parts(amount, memberIds), amount, payerId)

    /** Adds up the shares of several expenses per member. */
    fun <K : Any> balances(splits: List<Map<K, Long>>): Map<K, Long> {
        val balances = LinkedHashMap<K, Long>()
        for (split in splits) {
            for ((member, share) in split) {
                balances[member] = (balances[member] ?: 0) + share
            }
        }
        return balances
    }
}
