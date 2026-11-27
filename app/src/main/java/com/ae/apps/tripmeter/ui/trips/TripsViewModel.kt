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

    /** Members picked so far in the add trip dialog. */
    val newTripMembers: StateFlow<List<Member>> = _newTripMembers.asStateFlow()

    /** Loads the trips. Call once the contacts permission is granted. */
    fun load() {
        viewModelScope.launch { _trips.value = repository.getTrips() }
    }

    fun startNewTrip() {
        _newTripMembers.value = emptyList()
    }

    /** Adds the contact with [contactId], picked in the add trip dialog. */
    fun addNewTripMember(contactId: String) {
        if (_newTripMembers.value.any { it.id == contactId }) return
        viewModelScope.launch {
            val member = repository.getMembers(listOf(contactId)).firstOrNull()
            if (member?.name != null) {
                _newTripMembers.update { members ->
                    if (members.any { it.id == contactId }) members else members + member
                }
            }
        }
    }

    /** Adds a trip with [name] and the members picked so far. */
    fun addTrip(name: String): AddTripResult {
        if (name.isBlank()) return AddTripResult.NAME_MISSING
        val members = _newTripMembers.value
        if (members.isEmpty()) return AddTripResult.MEMBERS_MISSING

        val trip = Trip(name = name.trim(), memberIds = members.map { it.id }, startDate = clock())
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
