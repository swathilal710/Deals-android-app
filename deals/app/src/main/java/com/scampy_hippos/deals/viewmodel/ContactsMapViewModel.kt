package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.network.LocationPayload
import com.scampy_hippos.deals.data.repository.LocationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Live locations of every contact who is sharing with me, for the Safety Net map.
 *
 * Each contact has its own listener. Firestore refuses (PERMISSION_DENIED) contacts who haven't
 * ticked me in their Safety Net, which simply leaves them off the map; those are retried every
 * [RETRY_DELAY_MILLIS] so someone who ticks me while the map is open still appears.
 */
@HiltViewModel
class ContactsMapViewModel @Inject constructor(
    locationRepository: LocationRepository
) : ViewModel() {

    // Swappable in tests
    internal var listenToLocation: (String) -> Flow<LocationPayload?> = locationRepository::listenToUserLocation

    // Contact id -> where they are. Contacts not sharing with me aren't in the map.
    private val _contactLocations = MutableStateFlow<Map<String, LocationPayload>>(emptyMap())
    val contactLocations: StateFlow<Map<String, LocationPayload>> = _contactLocations.asStateFlow()

    private val listeners = mutableMapOf<String, Job>()

    /**
     * Follows exactly [contactIds]: starts listeners for new contacts and stops (and removes from
     * the map) any that are no longer in the list. Safe to call whenever the contacts change.
     */
    fun trackContacts(contactIds: Set<String>) {
        (listeners.keys - contactIds).forEach { stopListening(it) }
        (contactIds - listeners.keys).filter { it.isNotBlank() }.forEach { id ->
            listeners[id] = viewModelScope.launch { followContact(id) }
        }
    }

    /** Stops every listener, e.g. when the map closes. */
    fun stopTracking() {
        listeners.keys.toList().forEach { stopListening(it) }
    }

    private suspend fun followContact(contactId: String) {
        while (true) {
            try {
                listenToLocation(contactId).collect { payload -> setLocation(contactId, payload) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Not sharing with me (or offline) - leave them off the map
            }
            setLocation(contactId, null)
            delay(RETRY_DELAY_MILLIS)
        }
    }

    private fun setLocation(contactId: String, payload: LocationPayload?) {
        _contactLocations.update { current ->
            if (payload == null) current - contactId else current + (contactId to payload)
        }
    }

    private fun stopListening(contactId: String) {
        listeners.remove(contactId)?.cancel()
        setLocation(contactId, null)
    }

    override fun onCleared() {
        stopTracking()
        super.onCleared()
    }

    companion object {
        const val RETRY_DELAY_MILLIS = 60_000L
    }
}
