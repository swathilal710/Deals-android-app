package com.scampy_hippos.deals.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.scampy_hippos.deals.data.network.LocationPayload
import kotlin.coroutines.resume
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine

class LocationRepository(context: Context) {

    // Initialize API clients for hardware and cloud
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    private val firestore: FirebaseFirestore = Firebase.firestore("scampiehipposdeals")

    /**
     * Captures the precise coordinates directly from device hardware.
     * Suspends execution cleanly until GPS hardware resolves or fails.
     */
    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentHardwareLocation(): Location? = suspendCancellableCoroutine { continuation ->
        val locationRequest = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .build()

        fusedLocationClient.getCurrentLocation(locationRequest, null)
            .addOnSuccessListener { location: Location? ->
                continuation.resume(location)
            }
            .addOnFailureListener {
                continuation.resume(null)
            }
    }

    /**
     * Packs coordinate properties into a payload object and updates Firestore.
     * Places the payload into a document matching the user's authentic Firebase UID.
     */
    fun sendLocationToFirestore(userId: String, latitude: Double, longitude: Double) {
        val payload = LocationPayload(
            userId = userId,
            latitude = latitude,
            longitude = longitude,
            timestamp = System.currentTimeMillis()
        )

        // Maps to the path: active_locations / {userId}
        firestore.collection("active_locations")
            .document(userId)
            .set(payload)
            .addOnSuccessListener {
                println("FIRESTORE SUCCESS: Synced coordinates for user: $userId")
            }
            .addOnFailureListener { e ->
                println("FIRESTORE ERROR: Failed to upload packet -> ${e.message}")
            }
    }

    /**
     * MOCK GENERATOR: For background engine testing when coordinates are unavailable.
     * Simulates continuous physical movement near the Toronto/Canada area.
     */
    fun generateMockCoordinates(): Pair<Double, Double> {
        val baseLat = 43.6532
        val baseLng = -79.3832
        val randomLat = baseLat + (Math.random() - 0.5) * 0.02
        val randomLng = baseLng + (Math.random() - 0.5) * 0.02
        return Pair(randomLat, randomLng)
    }

    /**
     * NEW - BACKEND DATA LISTENER ARCHITECTURE:
     * Creates a live, real-time pipeline listening to a specific user's location document.
     * Emits a new LocationPayload every single time that user updates their location.
     */
    fun listenToUserLocation(targetUserId: String): Flow<LocationPayload?> = callbackFlow {
        // Reference to the target user's location document in Firestore
        val docRef = firestore.collection("active_locations").document(targetUserId)

        // Attach the real-time snapshot listener
        val registration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                // If there's a security rule or network error, close the stream
                close(error)
                return@addSnapshotListener
            }

            if (snapshot != null && snapshot.exists()) {
                // Automatically convert the Firestore document into our Kotlin Data object
                val payload = snapshot.toObject(LocationPayload::class.java)
                trySend(payload) // Push the fresh coordinates into the data stream
            } else {
                trySend(null)
            }
        }

        // CRITICAL FOR MEMORY MANAGEMENT:
        // When the user stops tracking, this detaches the listener automatically to save data/battery
        awaitClose {
            println("BACKEND: Closing location data stream listener for $targetUserId.")
            registration.remove()
        }
    }
}

