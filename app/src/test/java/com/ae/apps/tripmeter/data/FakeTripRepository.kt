package com.ae.apps.tripmeter.data

import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.models.TripExpense

/** An in-memory [TripRepository] for ViewModel tests. */
class FakeTripRepository(
    trips: List<Trip> = emptyList(),
    expenses: List<TripExpense> = emptyList(),
    /** Contacts the picker can return, by picker URI. */
    private val pickable: Map<String, Member> = emptyMap()
) : TripRepository {

    val trips = trips.toMutableList()
    val expenses = expenses.toMutableList()
    private var nextId = 100L

    /** Ids of the members [withPhotos] was asked about. */
    val photoRequests = mutableListOf<Long>()

    override suspend fun getTrips() = trips.toList()

    override suspend fun getTrip(tripId: Long) = trips.firstOrNull { it.id == tripId }

    override suspend fun addTrip(trip: Trip): Trip {
        val added = trip.copy(id = nextId++, members = trip.members.map { it.copy(id = nextId++) })
        trips += added
        return added
    }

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

    override suspend fun memberFromContact(contactUri: String) = pickable[contactUri]

    override suspend fun withPhotos(members: List<Member>): List<Member> {
        photoRequests += members.map { it.id }
        return members
    }
}
