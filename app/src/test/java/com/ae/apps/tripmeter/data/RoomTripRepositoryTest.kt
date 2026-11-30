package com.ae.apps.tripmeter.data

import android.graphics.Bitmap
import androidx.room.Room
import com.ae.apps.tripmeter.database.TripMeterDatabase
import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.models.TripExpense
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RoomTripRepositoryTest {

    private val database = Room.inMemoryDatabaseBuilder(
        RuntimeEnvironment.getApplication(),
        TripMeterDatabase::class.java
    ).build()

    private val photo = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    private val contacts = object : ContactsReader {
        override fun readPicked(contactUri: String) =
            if (contactUri == "content://contacts/7") PickedContact("7", "Chen") else null

        override fun photoOf(contactId: String) = if (contactId == "7") photo else null

        override fun namesOf(contactIds: Collection<String>) = emptyMap<String, String>()
    }
    private val repository =
        RoomTripRepository(database.tripDao(), contacts, Dispatchers.Unconfined)

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun addGoa() = repository.addTrip(
        Trip(
            name = "Goa",
            startDate = 1000,
            members = listOf(Member(name = "Asha"), Member(name = "Chen", contactId = "7"))
        )
    )

    @Test
    fun addTrip_storesTheTripWithItsMembers() = runBlocking {
        val goa = addGoa()

        assertEquals("Goa", goa.name)
        assertEquals(
            listOf("Asha" to null, "Chen" to "7"),
            goa.members.map { it.name to it.contactId }
        )
        assertEquals(listOf(goa), repository.getTrips())
        assertEquals(goa, repository.getTrip(goa.id))
    }

    @Test
    fun renameTrip() = runBlocking {
        val goa = addGoa()

        repository.renameTrip(goa.id, "Goa 2026")

        assertEquals("Goa 2026", repository.getTrip(goa.id)?.name)
    }

    @Test
    fun addExpense_storesItsParts() = runBlocking {
        val goa = addGoa()
        val (asha, chen) = goa.members.map { it.id }

        val added = repository.addExpense(
            TripExpense(
                tripId = goa.id,
                amount = 100_01,
                paidById = asha,
                parts = mapOf(asha to 50_01L, chen to 50_00L),
                note = "Lunch"
            )
        )

        assertEquals(listOf(added), repository.getExpenses(goa.id))
        assertEquals(mapOf(asha to 50_01L, chen to 50_00L), added.parts)
    }

    @Test
    fun deleteTrip_removesItsMembersExpensesAndParts() = runBlocking {
        val goa = addGoa()
        val ooty = repository.addTrip(
            Trip(name = "Ooty", startDate = 0, members = listOf(Member(name = "Ben")))
        )
        val asha = goa.members.first().id
        repository.addExpense(
            TripExpense(
                tripId = goa.id,
                amount = 10_00,
                paidById = asha,
                parts = mapOf(asha to 10_00L)
            )
        )

        repository.deleteTrip(goa.id)

        assertNull(repository.getTrip(goa.id))
        assertEquals(listOf(ooty), repository.getTrips())
        assertEquals(1, count("member"))
        assertEquals(0, count("expense"))
        assertEquals(0, count("expense_split"))
    }

    @Test
    fun memberFromContact() = runBlocking {
        assertEquals(
            Member(name = "Chen", contactId = "7"),
            repository.memberFromContact("content://contacts/7")
        )
        assertNull(repository.memberFromContact("content://contacts/8"))
    }

    @Test
    fun withPhotos_addsPhotosOfContacts() = runBlocking {
        val members = repository.withPhotos(addGoa().members)

        assertNull(members[0].photo)
        assertSame(photo, members[1].photo)
    }

    private fun count(table: String): Int =
        database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $table").use {
            it.moveToFirst()
            it.getInt(0)
        }
}
