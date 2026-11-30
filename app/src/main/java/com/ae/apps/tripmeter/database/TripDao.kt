package com.ae.apps.tripmeter.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class TripDao {

    @Transaction
    @Query("SELECT * FROM trip ORDER BY id")
    abstract suspend fun getTrips(): List<TripWithMembers>

    @Transaction
    @Query("SELECT * FROM trip WHERE id = :tripId")
    abstract suspend fun getTrip(tripId: Long): TripWithMembers?

    /** Adds a trip with its members; the ids in [trip] and [members] are ignored. */
    @Transaction
    open suspend fun addTrip(trip: TripEntity, members: List<MemberEntity>): Long {
        val tripId = insertTrip(trip.copy(id = 0))
        insertMembers(members.map { it.copy(id = 0, tripId = tripId) })
        return tripId
    }

    @Query("UPDATE trip SET name = :name WHERE id = :tripId")
    abstract suspend fun renameTrip(tripId: Long, name: String)

    /** Deletes a trip with its members, expenses and splits. */
    @Query("DELETE FROM trip WHERE id = :tripId")
    abstract suspend fun deleteTrip(tripId: Long)

    @Transaction
    @Query("SELECT * FROM expense WHERE trip_id = :tripId ORDER BY id")
    abstract suspend fun getExpenses(tripId: Long): List<ExpenseWithSplits>

    /** Adds an expense with its parts; the expense ids in [splits] are ignored. */
    @Transaction
    open suspend fun addExpense(expense: ExpenseEntity, splits: List<ExpenseSplitEntity>): Long {
        val expenseId = insertExpense(expense.copy(id = 0))
        insertSplits(splits.map { it.copy(expenseId = expenseId) })
        return expenseId
    }

    @Insert
    protected abstract suspend fun insertTrip(trip: TripEntity): Long

    @Insert
    protected abstract suspend fun insertMembers(members: List<MemberEntity>): List<Long>

    @Insert
    protected abstract suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert
    protected abstract suspend fun insertSplits(splits: List<ExpenseSplitEntity>)
}
