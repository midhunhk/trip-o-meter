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

    private val trip = Trip(id = 1, name = "Goa", memberIds = listOf("A", "B", "C"), startDate = 0)

    // Saved by version 3 with A paying for B and C only: version 3 did not credit A (bug B2)
    private val oldExpense = TripExpense(
        id = 10,
        tripId = 1,
        amount = 300_00,
        paidById = "A",
        memberIds = listOf("B", "C")
    )
    private val repository = FakeTripRepository(
        trips = listOf(trip),
        expenses = listOf(oldExpense),
        contacts = mapOf("A" to "Asha", "B" to "Ben")
    )

    private fun viewModel(tripId: Long = 1) = TripDetailsViewModel(
        repository,
        SavedStateHandle(mapOf(TripDetailsViewModel.KEY_TRIP_ID to tripId))
    )

    @Test
    fun state_tripMembersTotalAndBalances() {
        val state = viewModel().state.value!!

        assertEquals(trip, state.trip)
        assertEquals(
            listOf(Member("A", "Asha"), Member("B", "Ben"), Member("C", null)),
            state.members
        )
        assertEquals(300_00L, state.total)
        assertEquals(
            listOf(
                MemberBalance(Member("B", "Ben"), 150_00),
                MemberBalance(Member("C", null), 150_00),
                MemberBalance(Member("A", "Asha"), -300_00)
            ),
            state.balances
        )
    }

    @Test
    fun state_unknownTrip_staysNull() {
        assertNull(viewModel(tripId = 99).state.value)
    }

    @Test
    fun addExpense_updatesTotalAndBalances() {
        val viewModel = viewModel()

        val error = viewModel.addExpense(
            "100",
            paidById = "B",
            memberIds = listOf("A", "B", "C"),
            " Food ",
            " Lunch "
        )

        assertNull(error)
        val state = viewModel.state.value!!
        assertEquals(400_00L, state.total)
        assertEquals(
            // B pays 100 for all three: parts 33.34 (A), 33.33 (B), 33.33 (C)
            mapOf("B" to 150_00 + 33_33 - 100_00L, "C" to 150_00 + 33_33L, "A" to -300_00 + 33_34L),
            state.balances.associate { it.member.id to it.balance }
        )
        assertEquals(0L, state.balances.sumOf { it.balance })
        assertEquals(
            TripExpense(100, 1, 100_00, "B", listOf("A", "B", "C"), "Food", "Lunch"),
            repository.expenses.last()
        )
    }

    @Test
    fun addExpense_validation() {
        val viewModel = viewModel()
        val members = listOf("A")

        assertEquals(
            AddExpenseError.AMOUNT_MISSING,
            viewModel.addExpense(" ", "A", members, "", "")
        )
        assertEquals(
            AddExpenseError.AMOUNT_INVALID,
            viewModel.addExpense(".", "A", members, "", "")
        )
        assertEquals(
            AddExpenseError.AMOUNT_INVALID,
            viewModel.addExpense("0", "A", members, "", "")
        )
        assertEquals(
            AddExpenseError.AMOUNT_INVALID,
            viewModel.addExpense("-5", "A", members, "", "")
        )
        assertEquals(
            AddExpenseError.MEMBERS_MISSING,
            viewModel.addExpense("5", "A", emptyList(), "", "")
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

        assertEquals(
            AddExpenseError.NOT_LOADED,
            viewModel.addExpense("5", "A", listOf("A"), "", "")
        )
    }
}
