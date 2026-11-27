package com.ae.apps.tripmeter.ui.trips

import com.ae.apps.tripmeter.MainDispatcherRule
import com.ae.apps.tripmeter.data.FakeTripRepository
import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.ui.trips.TripsViewModel.AddTripResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class TripsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val goa = Trip(id = 1, name = "Goa", memberIds = listOf("1", "2"), startDate = 0)
    private val repository = FakeTripRepository(
        trips = listOf(goa),
        contacts = mapOf("1" to "Asha", "2" to "Ben", "3" to "Chen")
    )
    private val viewModel = TripsViewModel(repository, clock = { 42L })

    @Test
    fun trips_nullUntilLoaded() {
        assertNull(viewModel.trips.value)

        viewModel.load()

        assertEquals(listOf(goa), viewModel.trips.value)
    }

    @Test
    fun addTrip_withPickedMembers() {
        viewModel.load()
        viewModel.startNewTrip()
        viewModel.addNewTripMember("1")
        viewModel.addNewTripMember("3")
        viewModel.addNewTripMember("1")

        assertEquals(
            listOf(Member("1", "Asha"), Member("3", "Chen")),
            viewModel.newTripMembers.value
        )
        assertEquals(AddTripResult.ADDED, viewModel.addTrip("  Ooty "))

        val added = Trip(id = 100, name = "Ooty", memberIds = listOf("1", "3"), startDate = 42)
        assertEquals(listOf(goa, added), viewModel.trips.value)
        assertEquals(listOf(goa, added), repository.trips)
    }

    @Test
    fun addNewTripMember_unknownContact_isIgnored() {
        viewModel.addNewTripMember("99")

        assertEquals(emptyList<Member>(), viewModel.newTripMembers.value)
    }

    @Test
    fun addTrip_validation() {
        assertEquals(AddTripResult.NAME_MISSING, viewModel.addTrip(" "))
        assertEquals(AddTripResult.MEMBERS_MISSING, viewModel.addTrip("Ooty"))
        assertEquals(listOf(goa), repository.trips)
    }

    @Test
    fun startNewTrip_clearsPickedMembers() {
        viewModel.addNewTripMember("1")

        viewModel.startNewTrip()

        assertEquals(emptyList<Member>(), viewModel.newTripMembers.value)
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
