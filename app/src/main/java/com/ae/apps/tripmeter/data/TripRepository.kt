package com.ae.apps.tripmeter.data

import com.ae.apps.tripmeter.database.TripExpensesDatabase
import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.models.TripExpense
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Trips, their expenses and their members. Every call does its I/O off the main thread. */
interface TripRepository {
    suspend fun getTrips(): List<Trip>
    suspend fun getTrip(tripId: Long): Trip?

    /** @return the trip with its new id */
    suspend fun addTrip(trip: Trip): Trip
    suspend fun renameTrip(tripId: Long, name: String)
    suspend fun deleteTrip(tripId: Long)

    suspend fun getExpenses(tripId: Long): List<TripExpense>

    /** @return the expense with its new id */
    suspend fun addExpense(expense: TripExpense): TripExpense

    suspend fun getMembers(memberIds: List<String>): List<Member>
}

class DefaultTripRepository(
    databaseFactory: () -> TripExpensesDatabase,
    private val contacts: ContactsSource,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : TripRepository {

    // Opening the database does disk I/O; the first call that needs it does so on ioDispatcher
    private val database by lazy(databaseFactory)

    override suspend fun getTrips() = io { database.getAllTrips() }

    override suspend fun getTrip(tripId: Long) = io { database.getTrip(tripId) }

    override suspend fun addTrip(trip: Trip) = io { trip.copy(id = database.createTrip(trip)) }

    override suspend fun renameTrip(tripId: Long, name: String) =
        io { database.renameTrip(tripId, name) }

    override suspend fun deleteTrip(tripId: Long) = io { database.removeTrip(tripId) }

    override suspend fun getExpenses(tripId: Long) = io { database.getExpensesForTrip(tripId) }

    override suspend fun addExpense(expense: TripExpense) =
        io { expense.copy(id = database.addExpense(expense)) }

    override suspend fun getMembers(memberIds: List<String>) = io { contacts.getMembers(memberIds) }

    private suspend fun <T> io(block: () -> T): T = withContext(ioDispatcher) { block() }
}
