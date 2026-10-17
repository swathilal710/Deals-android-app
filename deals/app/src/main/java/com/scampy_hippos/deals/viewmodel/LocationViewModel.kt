package com.scampy_hippos.deals.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.scampy_hippos.deals.data.network.LocationPayload
import com.scampy_hippos.deals.data.repository.LocationRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LocationViewModel(application: Application) : AndroidViewModel(application) {

    private val locationRepository = LocationRepository(application.applicationContext)
    private val firebaseAuth = FirebaseAuth.getInstance()

    // Data pipeline storage state for tracking an external contact
    private val _trackedUserLocation = MutableStateFlow<LocationPayload?>(null)
    val trackedUserLocation: StateFlow<LocationPayload?> = _trackedUserLocation.asStateFlow()

    // Holds the dynamic tracking time string status (e.g., "Live", "Last seen 3 minutes ago")
    private val _locationTimeStatus = MutableStateFlow("Offline")
    val locationTimeStatus: StateFlow<String> = _locationTimeStatus.asStateFlow()

    init {
        // Starts our clock loop engine automatically when the ViewModel is created
        startTimeTrackerTicker()
    }

    /**
     * TIMER TICKER ENGINE: Runs indefinitely in the background.
     * Forces an update calculation check every 30 seconds to refresh the elapsed minutes string.
     */
    private fun startTimeTrackerTicker() {
        viewModelScope.launch {
            while (true) {
                val payload = _trackedUserLocation.value
                if (payload != null) {
                    _locationTimeStatus.value = payload.getMinutesAgoStatus()
                } else {
                    _locationTimeStatus.value = "Offline"
                }
                delay(30000) // Wakes up every 30 seconds to maintain low battery overhead
            }
        }
    }

    /**
     * Call this function to start a loop that continuously sends
     * mock coordinates to Firestore every 5 seconds.
     */
    fun startTestingFirebaseSync() {
        viewModelScope.launch {
            println("BACKEND: Starting live Firestore testing sequence...")

            // Dynamically grab the real logged-in user's UID to pass security rules.
            // Falls back to a mock string if nobody is signed in yet during testing.
            val currentUserId = firebaseAuth.currentUser?.uid ?: "test_fallback_user"

            // Loop runs in the background simulating live tracking
            while (true) {
                val (mockLat, mockLng) = locationRepository.generateMockCoordinates()

                locationRepository.sendLocationToFirestore(
                    userId = currentUserId,
                    latitude = mockLat,
                    longitude = mockLng
                )

                delay(5000) // Wait 5 seconds before sending the next update
            }
        }
    }

    /**
     * RECIPIENT LISTENER MANAGEMENT:
     * Connects the backend listener loop to track a chosen user (e.g., your trusted contact).
     * Automatically captures the incoming data stream and pushes it into the state pipe.
     */
    fun startTrackingFriend(friendUserId: String) {
        viewModelScope.launch {
            println("BACKEND: Attaching consumer data-stream for user: $friendUserId")

            locationRepository.listenToUserLocation(friendUserId).collect { incomingPayload ->
                println("BACKEND CONSUMER: Received fresh coordinates -> Lat: ${incomingPayload?.latitude}, Lng: ${incomingPayload?.longitude}")

                _trackedUserLocation.value = incomingPayload

                // Instantly update status string the split-second a fresh network packet lands
                _locationTimeStatus.value = incomingPayload?.getMinutesAgoStatus() ?: "Offline"
            }
        }
    }
}

