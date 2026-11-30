package com.ae.apps.tripmeter.models

import android.graphics.Bitmap

/** A trip and its members. */
data class Trip(
    val id: Long = 0,
    val name: String,
    val startDate: Long,
    val settled: Boolean = false,
    val members: List<Member> = emptyList()
)

/**
 * A member of a trip. Members are stored with the trip; [contactId] links a member picked from
 * the phone's contacts, for showing their photo.
 */
data class Member(
    val id: Long = 0,
    val name: String,
    val contactId: String? = null,
    val photo: Bitmap? = null
)

/**
 * An expense of a trip, paid by [paidById] and shared by the members in [parts]. Amounts are in
 * minor units (see [com.ae.apps.tripmeter.domain.Money]); the parts add up to [amount].
 */
data class TripExpense(
    val id: Long = 0,
    val tripId: Long,
    val amount: Long,
    val paidById: Long,
    val parts: Map<Long, Long>,
    val category: String = "",
    val note: String = ""
)

/** What a member owes (positive) or is owed (negative) for a whole trip, in minor units. */
data class MemberBalance(val member: Member, val balance: Long)
