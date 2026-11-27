package com.ae.apps.tripmeter.models

import android.graphics.Bitmap

/** A trip. Members are contact ids until members get their own table (4.0 plan, Phase 4). */
data class Trip(
    val id: Long = 0,
    val name: String,
    val memberIds: List<String>,
    val startDate: Long,
    val settled: Boolean = false
)

/** An expense of a trip. [amount] is in minor units (see [com.ae.apps.tripmeter.domain.Money]). */
data class TripExpense(
    val id: Long = 0,
    val tripId: Long,
    val amount: Long,
    val paidById: String,
    val memberIds: List<String>,
    val category: String = "",
    val note: String = ""
)

/** A trip member, read from the contacts. [name] is null if the contact no longer exists. */
data class Member(val id: String, val name: String?, val photo: Bitmap? = null)

/** What a member owes (positive) or is owed (negative) for a whole trip, in minor units. */
data class MemberBalance(val member: Member, val balance: Long)
