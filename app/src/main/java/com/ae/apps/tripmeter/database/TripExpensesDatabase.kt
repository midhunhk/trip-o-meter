package com.ae.apps.tripmeter.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import com.ae.apps.lib.db.DataBaseHelper
import com.ae.apps.tripmeter.database.DatabaseConstants.EXPENSE_SHARE_TABLE
import com.ae.apps.tripmeter.database.DatabaseConstants.EXPENSE_SHARE_TRIP_ID
import com.ae.apps.tripmeter.database.DatabaseConstants.MEMBER_ID_SEPARATOR
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIPS_MASTER_EXPENSES_SETTLED
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIPS_MASTER_ID
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIPS_MASTER_MEMBER_IDS
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIPS_MASTER_TABLE
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIPS_MASTER_TRIP_NAME
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIPS_MASTER_TRIP_START_DATE
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIPS_MASTER_TRIP_TOTAL_EXPENSES
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIP_EXPENSE_AMOUNT
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIP_EXPENSE_CATEGORY
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIP_EXPENSE_ID
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIP_EXPENSE_MEMBERS
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIP_EXPENSE_NOTE
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIP_EXPENSE_PAID_BY
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIP_EXPENSE_TABLE
import com.ae.apps.tripmeter.database.DatabaseConstants.TRIP_EXPENSE_TRIP_ID
import com.ae.apps.tripmeter.domain.Money
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.models.TripExpense

/**
 * The version 1 trip expenses database. Opening it does disk I/O, so create and use it off the
 * main thread.
 */
// DataBaseHelper is deprecated in lib-aeapps 5 and removed in 6; this class is replaced by Room
// in Phase 4 of the 4.0 plan
@Suppress("DEPRECATION")
class TripExpensesDatabase(context: Context) :
    DataBaseHelper(
        context,
        DatabaseConstants.DATABASE_NAME,
        null,
        DatabaseConstants.DATABASE_VERSION,
        DatabaseConstants.CREATE_TABLES_SQL
    ) {

    /** @return the new trip's id */
    fun createTrip(trip: Trip): Long = insert(
        TRIPS_MASTER_TABLE,
        ContentValues().apply {
            put(TRIPS_MASTER_TRIP_NAME, trip.name)
            put(TRIPS_MASTER_MEMBER_IDS, trip.memberIds.joinToString(MEMBER_ID_SEPARATOR))
            put(TRIPS_MASTER_TRIP_START_DATE, trip.startDate)
            put(TRIPS_MASTER_TRIP_TOTAL_EXPENSES, 0)
            put(TRIPS_MASTER_EXPENSES_SETTLED, trip.settled)
        }
    )

    fun renameTrip(tripId: Long, name: String) {
        update(
            TRIPS_MASTER_TABLE,
            ContentValues().apply { put(TRIPS_MASTER_TRIP_NAME, name) },
            "$TRIPS_MASTER_ID = ?",
            arrayOf(tripId.toString())
        )
    }

    fun getTrip(tripId: Long): Trip? = query(
        TRIPS_MASTER_TABLE,
        DatabaseConstants.TRIPS_MASTER_COLUMNS,
        "$TRIPS_MASTER_ID = ?",
        arrayOf(tripId.toString())
    ).use { cursor -> if (cursor.moveToFirst()) cursor.toTrip() else null }

    fun getAllTrips(): List<Trip> = query(
        TRIPS_MASTER_TABLE,
        DatabaseConstants.TRIPS_MASTER_COLUMNS,
        null,
        null
    ).use { cursor -> cursor.mapRows { it.toTrip() } }

    /** Removes a trip with its expenses and their stored shares. */
    fun removeTrip(tripId: Long) {
        val args = arrayOf(tripId.toString())
        delete(EXPENSE_SHARE_TABLE, "$EXPENSE_SHARE_TRIP_ID = ?", args)
        delete(TRIP_EXPENSE_TABLE, "$TRIP_EXPENSE_TRIP_ID = ?", args)
        delete(TRIPS_MASTER_TABLE, "$TRIPS_MASTER_ID = ?", args)
    }

    /** @return the new expense's id */
    fun addExpense(expense: TripExpense): Long = insert(
        TRIP_EXPENSE_TABLE,
        ContentValues().apply {
            put(TRIP_EXPENSE_TRIP_ID, expense.tripId.toString())
            put(TRIP_EXPENSE_AMOUNT, Money.toMajor(expense.amount))
            put(TRIP_EXPENSE_PAID_BY, expense.paidById)
            put(TRIP_EXPENSE_MEMBERS, expense.memberIds.joinToString(MEMBER_ID_SEPARATOR))
            put(TRIP_EXPENSE_CATEGORY, expense.category)
            put(TRIP_EXPENSE_NOTE, expense.note)
        }
    )

    fun getExpensesForTrip(tripId: Long): List<TripExpense> = query(
        TRIP_EXPENSE_TABLE,
        DatabaseConstants.TRIP_EXPENSE_COLUMNS,
        "$TRIP_EXPENSE_TRIP_ID = ?",
        arrayOf(tripId.toString())
    ).use { cursor -> cursor.mapRows { it.toTripExpense() } }

    private fun Cursor.toTrip() = Trip(
        id = getLong(getColumnIndexOrThrow(TRIPS_MASTER_ID)),
        name = getString(getColumnIndexOrThrow(TRIPS_MASTER_TRIP_NAME)).orEmpty(),
        memberIds = splitIds(getString(getColumnIndexOrThrow(TRIPS_MASTER_MEMBER_IDS))),
        startDate = getLong(getColumnIndexOrThrow(TRIPS_MASTER_TRIP_START_DATE)),
        settled = getInt(getColumnIndexOrThrow(TRIPS_MASTER_EXPENSES_SETTLED)) != 0
    )

    private fun Cursor.toTripExpense() = TripExpense(
        id = getLong(getColumnIndexOrThrow(TRIP_EXPENSE_ID)),
        tripId = getLong(getColumnIndexOrThrow(TRIP_EXPENSE_TRIP_ID)),
        amount = Money.toMinor(getDouble(getColumnIndexOrThrow(TRIP_EXPENSE_AMOUNT))),
        paidById = getString(getColumnIndexOrThrow(TRIP_EXPENSE_PAID_BY)).orEmpty(),
        memberIds = splitIds(getString(getColumnIndexOrThrow(TRIP_EXPENSE_MEMBERS))),
        category = getString(getColumnIndexOrThrow(TRIP_EXPENSE_CATEGORY)).orEmpty(),
        note = getString(getColumnIndexOrThrow(TRIP_EXPENSE_NOTE)).orEmpty()
    )

    private fun splitIds(ids: String?): List<String> =
        ids.orEmpty().split(MEMBER_ID_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }

    private inline fun <T> Cursor.mapRows(transform: (Cursor) -> T): List<T> {
        val items = ArrayList<T>(count)
        while (moveToNext()) items += transform(this)
        return items
    }
}
