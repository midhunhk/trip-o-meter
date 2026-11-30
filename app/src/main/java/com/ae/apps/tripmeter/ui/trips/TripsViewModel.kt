package com.ae.apps.tripmeter.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ae.apps.tripmeter.data.TripRepository
import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.models.Trip
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The trips list and the add and edit trip dialogs, which share this ViewModel with the list.
 */
class TripsViewModel(
    private val repository: TripRepository,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _trips = MutableStateFlow<List<Trip>?>(null)

    /** All trips, or null until they are loaded. */
    val trips: StateFlow<List<Trip>?> = _trips.asStateFlow()

    private val _newTripMembers = MutableStateFlow<List<Member>>(emptyList())

    /** Members added so far in the add trip dialog. */
    val newTripMembers: StateFlow<List<Member>> = _newTripMembers.asStateFlow()

    /** Loads the trips. */
    fun load() {
        viewModelScope.launch { _trips.value = repository.getTrips() }
    }

    fun startNewTrip() {
        _newTripMembers.value = emptyList()
    }

    /**
     * Adds a member called [name] in the add trip dialog.
     *
     * @return false if [name] is blank or already a member
     */
    fun addNewTripMember(name: String): Boolean {
        val member = Member(name = name.trim())
        if (member.name.isEmpty() || hasNewTripMember(member)) return false
        _newTripMembers.update { it + member }
        return true
    }

    /** Adds the contact at [contactUri], returned by the system contact picker. */
    fun addNewTripMemberFromContact(contactUri: String) {
        viewModelScope.launch {
            val member = repository.memberFromContact(contactUri) ?: return@launch
            _newTripMembers.update { members ->
                if (members.any { hasSameIdentity(it, member) }) members else members + member
            }
        }
    }

    fun removeNewTripMember(member: Member) {
        _newTripMembers.update { it - member }
    }

    private fun hasNewTripMember(member: Member) = _newTripMembers.value.any {
        hasSameIdentity(it, member)
    }

    private fun hasSameIdentity(a: Member, b: Member) = if (a.contactId != null &&
        b.contactId != null
    ) {
        a.contactId == b.contactId
    } else {
        a.name.equals(b.name, ignoreCase = true)
    }

    /** Adds a trip with [name] and the members picked so far. */
    fun addTrip(name: String): AddTripResult {
        if (name.isBlank()) return AddTripResult.NAME_MISSING
        val members = _newTripMembers.value
        if (members.isEmpty()) return AddTripResult.MEMBERS_MISSING

        val trip = Trip(name = name.trim(), startDate = clock(), members = members)
        viewModelScope.launch {
            val added = repository.addTrip(trip)
            _trips.update { it.orEmpty() + added }
        }
        return AddTripResult.ADDED
    }

    fun findTrip(tripId: Long): Trip? = _trips.value?.firstOrNull { it.id == tripId }

    /** @return false if [name] is blank */
    fun renameTrip(tripId: Long, name: String): Boolean {
        if (name.isBlank()) return false
        viewModelScope.launch {
            repository.renameTrip(tripId, name.trim())
            _trips.update { trips ->
                trips?.map { if (it.id == tripId) it.copy(name = name.trim()) else it }
            }
        }
        return true
    }

    fun deleteTrip(tripId: Long) {
        viewModelScope.launch {
            repository.deleteTrip(tripId)
            _trips.update { trips -> trips?.filterNot { it.id == tripId } }
        }
    }

    enum class AddTripResult { ADDED, NAME_MISSING, MEMBERS_MISSING }
}
