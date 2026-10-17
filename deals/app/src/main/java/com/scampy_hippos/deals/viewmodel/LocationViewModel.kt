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

    // NEW - Data pipeline storage state for tracking an external contact
    private val _trackedUserLocation = MutableStateFlow<LocationPayload?>(null)
    val trackedUserLocation: StateFlow<LocationPayload?> = _trackedUserLocation.asStateFlow()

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
     * NEW - RECIPIENT LISTENER MANAGEMENT:
     * Connects the backend listener loop to track a chosen user (e.g., your trusted contact).
     * Automatically captures the incoming data stream and pushes it into the state pipe.
     */
    fun startTrackingFriend(friendUserId: String) {
        viewModelScope.launch {
            println("BACKEND: Attaching consumer data-stream for user: $friendUserId")

            locationRepository.listenToUserLocation(friendUserId).collect { incomingPayload ->
                // Every time the friend updates their document, this collector triggers
                println("BACKEND CONSUMER: Received fresh coordinates -> Lat: ${incomingPayload?.latitude}, Lng: ${incomingPayload?.longitude}")

                // Exposes the coordinates downstream safely
                _trackedUserLocation.value = incomingPayload
            }
        }
    }
}
