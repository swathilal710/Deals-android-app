package com.scampy_hippos.deals.data.repository

import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.scampy_hippos.deals.data.network.LocationPayload
import kotlin.coroutines.resume
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine

class LocationRepository @Inject constructor(@ApplicationContext context: Context) {

    private val appContext = context.applicationContext

    // Initialize API clients for hardware and cloud
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(appContext)
    private val firestore: FirebaseFirestore get() = Firebase.firestore("scampiehipposdeals")

    private fun locationDoc(userId: String) = firestore.collection("active_locations").document(userId)

    // users/{ownerId}/location_viewers/{viewerId}: the contacts the owner lets see their location
    private fun viewersCollection(ownerId: String) =
        firestore.collection("users").document(ownerId).collection("location_viewers")

    /**
     * True if the user has granted precise or approximate location.
     * TODO(location): no screen requests these permissions yet - see the TODOs in LocationViewModel.
     */
    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Captures the precise coordinates directly from device hardware.
     * Suspends until GPS resolves, fails, or the caller is cancelled. Null if unavailable or not permitted.
     */
    @SuppressLint("MissingPermission") // Checked by hasLocationPermission()
    suspend fun fetchCurrentHardwareLocation(): Location? {
        if (!hasLocationPermission()) return null

        return suspendCancellableCoroutine { continuation ->
            val cancellationSource = CancellationTokenSource()
            val locationRequest = CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setDurationMillis(CURRENT_LOCATION_TIMEOUT_MILLIS)
                .build()

            try {
                fusedLocationClient.getCurrentLocation(locationRequest, cancellationSource.token)
                    .addOnSuccessListener { location: Location? -> continuation.resume(location) }
                    .addOnFailureListener { continuation.resume(null) }
            } catch (e: SecurityException) {
                // Permission revoked between the check and the request
                continuation.resume(null)
            }

            // Stop the GPS request if the caller no longer needs it
            continuation.invokeOnCancellation { cancellationSource.cancel() }
        }
    }

    /**
     * Continuous location fixes, roughly every [intervalMillis]. The GPS request stops as soon as
     * the collector is cancelled. Ends immediately if location permission isn't granted.
     */
    @SuppressLint("MissingPermission") // Checked by hasLocationPermission()
    fun locationUpdates(intervalMillis: Long): Flow<Location> = callbackFlow {
        if (!hasLocationPermission()) {
            close(SecurityException("Location permission not granted"))
            return@callbackFlow
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMillis)
            .setMinUpdateIntervalMillis(intervalMillis / 2)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(it) }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
                .addOnFailureListener { e -> close(e) }
        } catch (e: SecurityException) {
            close(e)
        }

        awaitClose { fusedLocationClient.removeLocationUpdates(callback) }
    }

    /**
     * Packs coordinate properties into a payload object and updates Firestore.
     * Places the payload into a document matching the user's authentic Firebase UID.
     * Works offline - the write is queued and synced when the phone reconnects.
     */
    fun sendLocationToFirestore(
        userId: String,
        latitude: Double,
        longitude: Double,
        accuracy: Float = 0f,
        capturedAt: Long = System.currentTimeMillis()
    ) {
        if (userId.isBlank() || !LocationPayload.isValidCoordinate(latitude, longitude)) {
            println("LOCATION ERROR: Refusing to upload invalid location for '$userId'")
            return
        }

        val payload = LocationPayload(
            userId = userId,
            latitude = latitude,
            longitude = longitude,
            accuracy = accuracy.coerceAtLeast(0f),
            timestamp = capturedAt
            // updatedAt is left null so Firestore stamps it with the server time
        )

        // Maps to the path: active_locations / {userId}
        locationDoc(userId)
            .set(payload)
            .addOnFailureListener { e ->
                println("FIRESTORE ERROR: Failed to upload location -> ${e.message}")
            }
    }

    /**
     * Removes the user's shared location so contacts no longer see where they last were.
     * Call when the user turns sharing off.
     */
    fun clearLocationFromFirestore(userId: String, onComplete: (Boolean) -> Unit = {}) {
        if (userId.isBlank()) {
            onComplete(false)
            return
        }
        locationDoc(userId).delete()
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { e ->
                println("FIRESTORE ERROR: Failed to clear location -> ${e.message}")
                onComplete(false)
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
     * Creates a live, real-time pipeline listening to a specific user's location document.
     * Emits a new LocationPayload every time that user updates their location, or null if they
     * aren't sharing. Fails with the Firestore error (e.g. PERMISSION_DENIED when the target
     * hasn't added you as a trusted contact) so the caller can show it.
     */
    fun listenToUserLocation(targetUserId: String): Flow<LocationPayload?> = callbackFlow {
        val registration = locationDoc(targetUserId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                println("LOCATION ERROR: Listener failed -> ${error.message}")
                close(error)
                return@addSnapshotListener
            }

            val payload = if (snapshot != null && snapshot.exists()) {
                try {
                    snapshot.toObject(LocationPayload::class.java)
                } catch (e: RuntimeException) {
                    // Malformed document - treat as no location rather than crashing
                    println("LOCATION ERROR: Bad location document -> ${e.message}")
                    null
                }
            } else {
                null
            }
            trySend(payload)
        }

        // Detaches the listener when the collector stops, to save data/battery
        awaitClose { registration.remove() }
    }

    /**
     * Ids of the contacts [ownerId] has chosen to share their location with. Updates live,
     * including straight after [setLocationViewer] (Firestore applies local writes immediately).
     */
    fun listenToLocationViewers(ownerId: String): Flow<Set<String>> = callbackFlow {
        if (ownerId.isBlank()) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        val registration = viewersCollection(ownerId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                println("LOCATION ERROR: Viewer listener failed -> ${error.message}")
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents?.map { it.id }?.toSet() ?: emptySet())
        }
        awaitClose { registration.remove() }
    }

    /**
     * Lets [viewerId] see [ownerId]'s location, or takes that away. The viewer must also be in the
     * owner's contacts - the active_locations rule checks both.
     */
    fun setLocationViewer(
        ownerId: String,
        viewerId: String,
        canView: Boolean,
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (ownerId.isBlank() || viewerId.isBlank()) {
            onComplete(false)
            return
        }
        val viewerDoc = viewersCollection(ownerId).document(viewerId)
        val write = if (canView) viewerDoc.set(mapOf("grantedAt" to FieldValue.serverTimestamp())) else viewerDoc.delete()
        write
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { e ->
                println("FIRESTORE ERROR: Failed to update location access -> ${e.message}")
                onComplete(false)
            }
    }

    companion object {
        private const val CURRENT_LOCATION_TIMEOUT_MILLIS = 30_000L
    }
}
