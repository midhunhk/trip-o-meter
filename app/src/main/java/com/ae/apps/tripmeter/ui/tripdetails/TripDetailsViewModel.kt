package com.ae.apps.tripmeter.ui.tripdetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ae.apps.tripmeter.data.TripRepository
import com.ae.apps.tripmeter.domain.Money
import com.ae.apps.tripmeter.domain.SplitCalculator
import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.models.MemberBalance
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.models.TripExpense
import com.ae.apps.tripmeter.utils.NumberInputs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TripDetailsState(
    val trip: Trip,
    val members: List<Member>,
    val expenses: List<TripExpense>,
    /** Sum of the expenses, in minor units. */
    val total: Long,
    val balances: List<MemberBalance>
)

/**
 * One trip with its expenses and balances. Shared by the trip details screen, its two tabs and
 * the add expense dialog. Balances are worked out from each expense's parts and payer.
 */
class TripDetailsViewModel(
    private val repository: TripRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val tripId: Long = checkNotNull(savedStateHandle[KEY_TRIP_ID]) { "Trip id missing" }

    private val _state = MutableStateFlow<TripDetailsState?>(null)

    /** The trip, or null until it is loaded. */
    val state: StateFlow<TripDetailsState?> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val trip = repository.getTrip(tripId) ?: return@launch
            _state.value = stateOf(trip, trip.members, repository.getExpenses(tripId))
            // Photos of members picked from contacts can be slow to read; show them when ready
            val members = repository.withPhotos(trip.members)
            _state.update { latest -> latest?.let { stateOf(it.trip, members, it.expenses) } }
        }
    }

    /**
     * Adds an expense of [amountText] paid by [paidById] and shared by [memberIds].
     *
     * @return null on success, else why the expense was not added
     */
    fun addExpense(
        amountText: CharSequence?,
        paidById: Long?,
        memberIds: List<Long>,
        category: String,
        note: String
    ): AddExpenseError? {
        if (_state.value == null) return AddExpenseError.NOT_LOADED
        if (amountText.isNullOrBlank()) return AddExpenseError.AMOUNT_MISSING
        val amount = NumberInputs.parseDecimal(amountText)?.let(Money::toMinor)
        if (amount == null || amount <= 0) return AddExpenseError.AMOUNT_INVALID
        if (memberIds.isEmpty()) return AddExpenseError.MEMBERS_MISSING
        if (paidById == null) return AddExpenseError.PAYER_MISSING

        val expense = TripExpense(
            tripId = tripId,
            amount = amount,
            paidById = paidById,
            parts = SplitCalculator.parts(amount, memberIds),
            category = category.trim(),
            note = note.trim()
        )
        viewModelScope.launch {
            val added = repository.addExpense(expense)
            _state.update { latest ->
                latest?.let { stateOf(it.trip, it.members, it.expenses + added) }
            }
        }
        return null
    }

    private fun stateOf(trip: Trip, members: List<Member>, expenses: List<TripExpense>) =
        TripDetailsState(
            trip = trip,
            members = members,
            expenses = expenses,
            total = expenses.sumOf { it.amount },
            balances = balancesOf(members, expenses)
        )

    private fun balancesOf(
        members: List<Member>,
        expenses: List<TripExpense>
    ): List<MemberBalance> {
        val balances = SplitCalculator.balances(
            expenses.map { SplitCalculator.shares(it.parts, it.amount, it.paidById) }
        )
        val membersById = members.associateBy { it.id }
        return balances.mapNotNull { (memberId, balance) ->
            membersById[memberId]?.let { MemberBalance(it, balance) }
        }
    }

    enum class AddExpenseError {
        NOT_LOADED,
        AMOUNT_MISSING,
        AMOUNT_INVALID,
        MEMBERS_MISSING,
        PAYER_MISSING
    }

    companion object {
        /** Argument holding the trip id (Long). */
        const val KEY_TRIP_ID = "key_trip_id"
    }
}
