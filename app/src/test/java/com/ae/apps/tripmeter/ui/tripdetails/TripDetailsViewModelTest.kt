package com.ae.apps.tripmeter.ui.tripdetails

import androidx.lifecycle.SavedStateHandle
import com.ae.apps.tripmeter.MainDispatcherRule
import com.ae.apps.tripmeter.data.FakeTripRepository
import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.models.MemberBalance
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.models.TripExpense
import com.ae.apps.tripmeter.ui.tripdetails.TripDetailsViewModel.AddExpenseError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class TripDetailsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val asha = Member(1, "Asha")
    private val ben = Member(2, "Ben")
    private val chen = Member(3, "Chen")
    private val trip = Trip(id = 1, name = "Goa", startDate = 0, members = listOf(asha, ben, chen))

    // Asha paid 300 for Ben and Chen
    private val hotel = TripExpense(
        id = 10,
        tripId = 1,
        amount = 300_00,
        paidById = 1,
        parts = mapOf(2L to 150_00L, 3L to 150_00L)
    )
    private val repository = FakeTripRepository(trips = listOf(trip), expenses = listOf(hotel))

    private fun viewModel(tripId: Long = 1) = TripDetailsViewModel(
        repository,
        SavedStateHandle(mapOf(TripDetailsViewModel.KEY_TRIP_ID to tripId))
    )

    @Test
    fun state_tripMembersTotalAndBalances() {
        val state = viewModel().state.value!!

        assertEquals(trip, state.trip)
        assertEquals(trip.members, state.members)
        assertEquals(listOf(hotel), state.expenses)
        assertEquals(300_00L, state.total)
        assertEquals(
            listOf(
                MemberBalance(ben, 150_00),
                MemberBalance(chen, 150_00),
                MemberBalance(asha, -300_00)
            ),
            state.balances
        )
    }

    @Test
    fun state_readsMemberPhotos() {
        viewModel()

        assertEquals(listOf(1L, 2L, 3L), repository.photoRequests)
    }

    @Test
    fun state_unknownTrip_staysNull() {
        assertNull(viewModel(tripId = 99).state.value)
    }

    @Test
    fun addExpense_splitsAndUpdatesBalances() {
        val viewModel = viewModel()

        val error = viewModel.addExpense(
            "100",
            paidById = 2,
            memberIds = listOf(1, 2, 3),
            " Food ",
            " Lunch "
        )

        assertNull(error)
        assertEquals(
            TripExpense(
                100,
                1,
                100_00,
                2,
                mapOf(1L to 33_34L, 2L to 33_33L, 3L to 33_33L),
                "Food",
                "Lunch"
            ),
            repository.expenses.last()
        )
        val state = viewModel.state.value!!
        assertEquals(400_00L, state.total)
        assertEquals(
            // Ben pays 100 for all three: parts 33.34 (Asha), 33.33 (Ben), 33.33 (Chen)
            mapOf(2L to 150_00 + 33_33 - 100_00L, 3L to 150_00 + 33_33L, 1L to -300_00 + 33_34L),
            state.balances.associate { it.member.id to it.balance }
        )
        assertEquals(0L, state.balances.sumOf { it.balance })
    }

    @Test
    fun addExpense_validation() {
        val viewModel = viewModel()
        val members = listOf(1L)

        assertEquals(AddExpenseError.AMOUNT_MISSING, viewModel.addExpense(" ", 1, members, "", ""))
        assertEquals(AddExpenseError.AMOUNT_INVALID, viewModel.addExpense(".", 1, members, "", ""))
        assertEquals(AddExpenseError.AMOUNT_INVALID, viewModel.addExpense("0", 1, members, "", ""))
        assertEquals(AddExpenseError.AMOUNT_INVALID, viewModel.addExpense("-5", 1, members, "", ""))
        assertEquals(
            AddExpenseError.MEMBERS_MISSING,
            viewModel.addExpense("5", 1, emptyList(), "", "")
        )
        assertEquals(
            AddExpenseError.PAYER_MISSING,
            viewModel.addExpense("5", null, members, "", "")
        )
        assertEquals(1, repository.expenses.size)
    }

    @Test
    fun addExpense_beforeLoad_isRejected() {
        val viewModel = viewModel(tripId = 99)

        assertEquals(AddExpenseError.NOT_LOADED, viewModel.addExpense("5", 1, listOf(1L), "", ""))
    }
}
