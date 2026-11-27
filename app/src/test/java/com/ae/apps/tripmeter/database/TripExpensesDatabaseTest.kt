package com.ae.apps.tripmeter.database

import android.content.ContentValues
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.models.TripExpense
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Runs [TripExpensesDatabase] against a real SQLite database (Robolectric). */
@RunWith(RobolectricTestRunner::class)
class TripExpensesDatabaseTest {

    private lateinit var database: TripExpensesDatabase

    @Before
    fun setUp() {
        database = TripExpensesDatabase(RuntimeEnvironment.getApplication())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createTrip_andReadItBack() {
        val id = database.createTrip(trip("Goa", listOf("1", "2", "3")))

        assertEquals(Trip(id, "Goa", listOf("1", "2", "3"), START_DATE), database.getTrip(id))
        assertEquals(listOf(id), database.getAllTrips().map { it.id })
        assertNull(database.getTrip(id + 100))
    }

    @Test
    fun renameTrip_changesOnlyTheName() {
        val id = database.createTrip(trip("Goa"))

        database.renameTrip(id, "Goa 2026")

        assertEquals(trip("Goa 2026").copy(id = id), database.getTrip(id))
    }

    @Test
    fun addExpense_amountRoundTripsInMinorUnits() {
        val tripId = database.createTrip(trip("Goa"))
        val id = database.addExpense(expense(tripId, 333_33))

        val read = database.getExpensesForTrip(tripId).single()

        assertEquals(expense(tripId, 333_33).copy(id = id), read)
    }

    @Test
    fun getExpensesForTrip_readsAmountsWrittenByVersion3() {
        // Version 3 wrote amounts as floats, so 100 / 3 was stored as 33.33333206176758
        val tripId = database.createTrip(trip("Goa"))
        database.writableDatabase.insert(
            DatabaseConstants.TRIP_EXPENSE_TABLE,
            null,
            ContentValues().apply {
                put(DatabaseConstants.TRIP_EXPENSE_TRIP_ID, tripId.toString())
                put(DatabaseConstants.TRIP_EXPENSE_AMOUNT, 100f / 3)
                put(DatabaseConstants.TRIP_EXPENSE_PAID_BY, "1")
                put(DatabaseConstants.TRIP_EXPENSE_MEMBERS, "1,2,3")
            }
        )

        val read = database.getExpensesForTrip(tripId).single()

        assertEquals(33_33L, read.amount)
        assertEquals(listOf("1", "2", "3"), read.memberIds)
        assertEquals("", read.note)
    }

    @Test
    fun removeTrip_removesOnlyThatTripsExpenses() {
        val tripA = database.createTrip(trip("A"))
        val tripB = database.createTrip(trip("B"))
        // Trip B's expense is created first, so its row id equals trip A's id (bug B1)
        val expenseB = database.addExpense(expense(tripB, 50_00))
        assertEquals(tripA, expenseB)
        database.addExpense(expense(tripA, 90_00))

        database.removeTrip(tripA)

        assertNull(database.getTrip(tripA))
        assertTrue(database.getExpensesForTrip(tripA).isEmpty())
        assertEquals(listOf(expenseB), database.getExpensesForTrip(tripB).map { it.id })
    }

    private fun trip(name: String, members: List<String> = listOf("1", "2")) =
        Trip(name = name, memberIds = members, startDate = START_DATE)

    private fun expense(tripId: Long, amount: Long) = TripExpense(
        tripId = tripId,
        amount = amount,
        paidById = "1",
        memberIds = listOf("1", "2"),
        category = "Food",
        note = "Lunch"
    )

    private companion object {
        const val START_DATE = 1_700_000_000_000L
    }
}
