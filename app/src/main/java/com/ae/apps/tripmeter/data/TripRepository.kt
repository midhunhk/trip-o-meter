package com.ae.apps.tripmeter.data

import com.ae.apps.tripmeter.database.ExpenseEntity
import com.ae.apps.tripmeter.database.ExpenseSplitEntity
import com.ae.apps.tripmeter.database.ExpenseWithSplits
import com.ae.apps.tripmeter.database.MemberEntity
import com.ae.apps.tripmeter.database.TripDao
import com.ae.apps.tripmeter.database.TripEntity
import com.ae.apps.tripmeter.database.TripWithMembers
import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.models.TripExpense
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Trips, their members and expenses. Every call does its I/O off the main thread. */
interface TripRepository {
    suspend fun getTrips(): List<Trip>
    suspend fun getTrip(tripId: Long): Trip?

    /** Adds a trip with its members; ids in [trip] are ignored. @return the stored trip */
    suspend fun addTrip(trip: Trip): Trip
    suspend fun renameTrip(tripId: Long, name: String)

    /** Deletes a trip with its members and expenses. */
    suspend fun deleteTrip(tripId: Long)

    suspend fun getExpenses(tripId: Long): List<TripExpense>

    /** @return the expense with its new id */
    suspend fun addExpense(expense: TripExpense): TripExpense

    /** Reads a contact picked in the system contact picker, as a new member. */
    suspend fun memberFromContact(contactUri: String): Member?

    /** [members] with the photos of those picked from contacts, where they can be read. */
    suspend fun withPhotos(members: List<Member>): List<Member>
}

class RoomTripRepository(
    private val dao: TripDao,
    private val contacts: ContactsReader,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : TripRepository {

    // Room runs the DAO's suspend functions on its own background executor

    override suspend fun getTrips() = dao.getTrips().map { it.toTrip() }

    override suspend fun getTrip(tripId: Long) = dao.getTrip(tripId)?.toTrip()

    override suspend fun addTrip(trip: Trip): Trip {
        val id = dao.addTrip(
            TripEntity(name = trip.name, startDate = trip.startDate, settled = trip.settled),
            trip.members.map { MemberEntity(tripId = 0, name = it.name, contactId = it.contactId) }
        )
        return checkNotNull(getTrip(id))
    }

    override suspend fun renameTrip(tripId: Long, name: String) = dao.renameTrip(tripId, name)

    override suspend fun deleteTrip(tripId: Long) = dao.deleteTrip(tripId)

    override suspend fun getExpenses(tripId: Long) = dao.getExpenses(tripId).map { it.toExpense() }

    override suspend fun addExpense(expense: TripExpense): TripExpense {
        val id = dao.addExpense(
            ExpenseEntity(
                tripId = expense.tripId,
                amount = expense.amount,
                paidBy = expense.paidById,
                category = expense.category,
                note = expense.note
            ),
            expense.parts.map { (memberId, amount) -> ExpenseSplitEntity(0, memberId, amount) }
        )
        return expense.copy(id = id)
    }

    override suspend fun memberFromContact(contactUri: String) = withContext(ioDispatcher) {
        contacts.readPicked(contactUri)?.let { Member(name = it.name, contactId = it.contactId) }
    }

    override suspend fun withPhotos(members: List<Member>) = withContext(ioDispatcher) {
        members.map { member ->
            val photo = member.contactId?.let(contacts::photoOf)
            if (photo == null) member else member.copy(photo = photo)
        }
    }

    private fun TripWithMembers.toTrip() = Trip(
        id = trip.id,
        name = trip.name,
        startDate = trip.startDate,
        settled = trip.settled,
        members = members.sortedBy { it.id }.map { Member(it.id, it.name, it.contactId) }
    )

    private fun ExpenseWithSplits.toExpense() = TripExpense(
        id = expense.id,
        tripId = expense.tripId,
        amount = expense.amount,
        paidById = expense.paidBy,
        parts = splits.sortedBy { it.memberId }.associate { it.memberId to it.amount },
        category = expense.category,
        note = expense.note
    )
}
