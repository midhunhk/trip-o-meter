package com.ae.apps.tripmeter.ui.trips

import com.ae.apps.tripmeter.MainDispatcherRule
import com.ae.apps.tripmeter.data.FakeTripRepository
import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.ui.trips.TripsViewModel.AddTripResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TripsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val goa =
        Trip(
            id = 1,
            name = "Goa",
            startDate = 0,
            members = listOf(Member(1, "Asha"), Member(2, "Ben"))
        )
    private val repository = FakeTripRepository(
        trips = listOf(goa),
        pickable = mapOf(
            "content://contacts/7" to Member(name = "Chen", contactId = "7"),
            "content://contacts/8" to Member(name = "Dev", contactId = "8")
        )
    )
    private val viewModel = TripsViewModel(repository, clock = { 42L })

    @Test
    fun trips_nullUntilLoaded() {
        assertNull(viewModel.trips.value)

        viewModel.load()

        assertEquals(listOf(goa), viewModel.trips.value)
    }

    @Test
    fun addTrip_withTypedAndPickedMembers() {
        viewModel.load()
        viewModel.startNewTrip()
        assertTrue(viewModel.addNewTripMember("  Asha "))
        viewModel.addNewTripMemberFromContact("content://contacts/7")
        viewModel.addNewTripMemberFromContact("content://contacts/7")

        assertEquals(
            listOf(Member(name = "Asha"), Member(name = "Chen", contactId = "7")),
            viewModel.newTripMembers.value
        )
        assertEquals(AddTripResult.ADDED, viewModel.addTrip("  Ooty "))

        val added = repository.trips.last()
        assertEquals("Ooty", added.name)
        assertEquals(42L, added.startDate)
        assertEquals(listOf("Asha", "Chen"), added.members.map { it.name })
        assertEquals(listOf(goa, added), viewModel.trips.value)
    }

    @Test
    fun addNewTripMember_blankOrRepeatedName_isRejected() {
        assertFalse(viewModel.addNewTripMember(" "))
        assertTrue(viewModel.addNewTripMember("Asha"))
        assertFalse(viewModel.addNewTripMember("asha"))

        assertEquals(listOf(Member(name = "Asha")), viewModel.newTripMembers.value)
    }

    @Test
    fun addNewTripMember_typedNameOfAPickedContact_isRejected() {
        viewModel.addNewTripMemberFromContact("content://contacts/8")

        assertFalse(viewModel.addNewTripMember("Dev"))
    }

    @Test
    fun addNewTripMemberFromContact_unreadableContact_isIgnored() {
        viewModel.addNewTripMemberFromContact("content://contacts/99")

        assertEquals(emptyList<Member>(), viewModel.newTripMembers.value)
    }

    @Test
    fun removeNewTripMember() {
        viewModel.addNewTripMember("Asha")
        viewModel.addNewTripMember("Ben")

        viewModel.removeNewTripMember(Member(name = "Asha"))

        assertEquals(listOf(Member(name = "Ben")), viewModel.newTripMembers.value)
    }

    @Test
    fun startNewTrip_clearsMembers() {
        viewModel.addNewTripMember("Asha")

        viewModel.startNewTrip()

        assertEquals(emptyList<Member>(), viewModel.newTripMembers.value)
    }

    @Test
    fun addTrip_validation() {
        assertEquals(AddTripResult.NAME_MISSING, viewModel.addTrip(" "))
        assertEquals(AddTripResult.MEMBERS_MISSING, viewModel.addTrip("Ooty"))
        assertEquals(listOf(goa), repository.trips)
    }

    @Test
    fun renameTrip() {
        viewModel.load()

        assertEquals(false, viewModel.renameTrip(1, "  "))
        assertEquals(true, viewModel.renameTrip(1, "Goa 2026"))

        assertEquals("Goa 2026", viewModel.findTrip(1)?.name)
        assertEquals("Goa 2026", repository.trips.single().name)
    }

    @Test
    fun deleteTrip() {
        viewModel.load()

        viewModel.deleteTrip(1)

        assertEquals(emptyList<Trip>(), viewModel.trips.value)
        assertEquals(emptyList<Trip>(), repository.trips)
    }
}
