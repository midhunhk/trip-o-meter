package com.ae.apps.tripmeter.data

import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.models.TripExpense

/** An in-memory [TripRepository] for ViewModel tests. */
class FakeTripRepository(
    trips: List<Trip> = emptyList(),
    expenses: List<TripExpense> = emptyList(),
    /** Contacts by id; ids not here are unknown contacts. */
    private val contacts: Map<String, String> = emptyMap()
) : TripRepository {

    val trips = trips.toMutableList()
    val expenses = expenses.toMutableList()
    private var nextId = 100L

    override suspend fun getTrips() = trips.toList()

    override suspend fun getTrip(tripId: Long) = trips.firstOrNull { it.id == tripId }

    override suspend fun addTrip(trip: Trip) = trip.copy(id = nextId++).also { trips += it }

    override suspend fun renameTrip(tripId: Long, name: String) {
        trips.replaceAll { if (it.id == tripId) it.copy(name = name) else it }
    }

    override suspend fun deleteTrip(tripId: Long) {
        trips.removeAll { it.id == tripId }
        expenses.removeAll { it.tripId == tripId }
    }

    override suspend fun getExpenses(tripId: Long) = expenses.filter { it.tripId == tripId }

    override suspend fun addExpense(expense: TripExpense) =
        expense.copy(id = nextId++).also { expenses += it }

    override suspend fun getMembers(memberIds: List<String>) =
        memberIds.map { Member(it, contacts[it]) }
}
