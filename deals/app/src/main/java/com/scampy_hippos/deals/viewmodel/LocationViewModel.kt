package com.scampy_hippos.deals.viewmodel

import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel
import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import com.scampy_hippos.deals.data.network.LocationPayload
import com.scampy_hippos.deals.data.repository.LocationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

// TODO(location): Sharing stops when the app is closed or backgrounded. Android heavily throttles
//  background location, and this loop lives in viewModelScope. Reliable sharing needs a foreground
//  service (type "location"), which must show a persistent notification - decide how that fits the
//  cover app. ACCESS_BACKGROUND_LOCATION / FOREGROUND_SERVICE_LOCATION are declared in the manifest
//  but unused until then.
// TODO(location): Nothing prompts for location permission yet. The screen that starts sharing must
//  request ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION first (see NotificationPermissionHandler for
//  the pattern) - until then startSharingMyLocation() only sets errorMessage.
// Note: logging out intentionally leaves the last shared location in place for trusted contacts.
@HiltViewModel
class LocationViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    private val firebaseAuth: FirebaseAuth
) : ViewModel() {

    // Data pipeline storage state for tracking an external contact
    private val _trackedUserLocation = MutableStateFlow<LocationPayload?>(null)
    val trackedUserLocation: StateFlow<LocationPayload?> = _trackedUserLocation.asStateFlow()

    // Holds the dynamic tracking time string status (e.g., "Live", "Last seen 3 minutes ago")
    private val _locationTimeStatus = MutableStateFlow("Offline")
    val locationTimeStatus: StateFlow<String> = _locationTimeStatus.asStateFlow()

    // Whether this device is currently sharing its own location
    private val _isSharingLocation = MutableStateFlow(false)
    val isSharingLocation: StateFlow<Boolean> = _isSharingLocation.asStateFlow()

    // Latest problem to show the user (permission missing, contact not sharing with you, etc.)
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Contacts the user has chosen to share their location with (see SafetyNetScreen)
    private val _locationViewers = MutableStateFlow<Set<String>>(emptySet())
    val locationViewers: StateFlow<Set<String>> = _locationViewers.asStateFlow()

    private var viewersJob: Job? = null
    private var sharingJob: Job? = null
    private var trackingJob: Job? = null
    private var trackedUserId: String? = null

    // Last location actually written, used to skip writes when nothing has changed
    private var lastSentLocation: Pair<Double, Double>? = null
    private var lastSentAtMillis = 0L

    init {
        // Starts our clock loop engine automatically when the ViewModel is created
        startTimeTrackerTicker()
    }

    /**
     * TIMER TICKER ENGINE: refreshes the "Last seen" text every 30 seconds while the ViewModel lives.
     */
    private fun startTimeTrackerTicker() {
        viewModelScope.launch {
            while (true) {
                refreshTimeStatus()
                delay(30_000) // Wakes up every 30 seconds to maintain low battery overhead
            }
        }
    }

    private fun refreshTimeStatus() {
        _locationTimeStatus.value = _trackedUserLocation.value?.getMinutesAgoStatus() ?: "Offline"
    }

    /* =====================================================================================
     * Sharing my location
     * ===================================================================================== */

    /**
     * Starts sharing this device's location with trusted contacts. Safe to call repeatedly.
     * Only sends while the app is open (see the TODOs at the top of this class).
     *
     * To save battery and Firestore writes, a fix is only uploaded when the user has moved
     * [MIN_DISTANCE_METERS], or [HEARTBEAT_MILLIS] has passed (so contacts still see "Live").
     *
     * @param useMockLocation sends fake coordinates instead of GPS - for emulator testing only.
     */
    fun startSharingMyLocation(
        intervalMillis: Long = DEFAULT_INTERVAL_MILLIS,
        useMockLocation: Boolean = false
    ) {
        if (sharingJob?.isActive == true) return

        val currentUserId = firebaseAuth.currentUser?.uid
        if (currentUserId.isNullOrBlank()) {
            _errorMessage.value = "Must be logged in to share location."
            return
        }
        if (!useMockLocation && !locationRepository.hasLocationPermission()) {
            _errorMessage.value = "Location permission is needed to share your location."
            return
        }

        lastSentLocation = null
        lastSentAtMillis = 0L
        _isSharingLocation.value = true

        sharingJob = viewModelScope.launch {
            try {
                if (useMockLocation) {
                    while (true) {
                        val (mockLat, mockLng) = locationRepository.generateMockCoordinates()
                        locationRepository.sendLocationToFirestore(currentUserId, mockLat, mockLng)
                        delay(intervalMillis)
                    }
                } else {
                    locationRepository.locationUpdates(intervalMillis)
                        .catch { e ->
                            _errorMessage.value = if (e is SecurityException) {
                                "Location permission was turned off."
                            } else {
                                "Couldn't get your location: ${e.message}"
                            }
                        }
                        .collect { location -> maybeSend(currentUserId, location) }
                }
            } finally {
                // Skip if a newer sharing session has already started
                if (sharingJob?.isActive != true) _isSharingLocation.value = false
            }
        }
    }

    private fun maybeSend(userId: String, location: Location) {
        val now = System.currentTimeMillis()
        val last = lastSentLocation

        val movedEnough = last == null || distanceMeters(last, location) >= MIN_DISTANCE_METERS
        val heartbeatDue = now - lastSentAtMillis >= HEARTBEAT_MILLIS
        if (!movedEnough && !heartbeatDue) return

        locationRepository.sendLocationToFirestore(
            userId = userId,
            latitude = location.latitude,
            longitude = location.longitude,
            accuracy = location.accuracy,
            capturedAt = location.time
        )
        lastSentLocation = Pair(location.latitude, location.longitude)
        lastSentAtMillis = now
    }

    private fun distanceMeters(from: Pair<Double, Double>, to: Location): Float {
        val result = FloatArray(1)
        Location.distanceBetween(from.first, from.second, to.latitude, to.longitude, result)
        return result[0]
    }

    /**
     * Stops sharing. By default also deletes the shared location so contacts no longer see
     * where the user last was.
     */
    fun stopSharingMyLocation(clearSharedLocation: Boolean = true) {
        sharingJob?.cancel()
        sharingJob = null
        _isSharingLocation.value = false

        if (clearSharedLocation) {
            firebaseAuth.currentUser?.uid?.let { uid ->
                locationRepository.clearLocationFromFirestore(uid)
            }
        }
    }

    /**
     * Call this function to start a loop that continuously sends
     * mock coordinates to Firestore every 5 seconds. Testing only.
     */
    fun startTestingFirebaseSync() {
        println("BACKEND: Starting live Firestore testing sequence...")
        startSharingMyLocation(intervalMillis = 5_000, useMockLocation = true)
    }

    /* =====================================================================================
     * Who can see my location
     * ===================================================================================== */

    /** Keeps [locationViewers] up to date for the signed-in user. Safe to call repeatedly. */
    fun startListeningForLocationViewers() {
        if (viewersJob?.isActive == true) return
        val currentUserId = firebaseAuth.currentUser?.uid ?: return

        viewersJob = viewModelScope.launch {
            locationRepository.listenToLocationViewers(currentUserId)
                .catch { _errorMessage.value = "Couldn't load who can see your location." }
                .collect { _locationViewers.value = it }
        }
    }

    fun stopListeningForLocationViewers() {
        viewersJob?.cancel()
        viewersJob = null
    }

    /** Lets a contact see my location (when I'm sharing it), or takes that away. */
    fun setContactCanSeeLocation(contactId: String, canSee: Boolean) {
        val currentUserId = firebaseAuth.currentUser?.uid
        if (currentUserId.isNullOrBlank()) {
            _errorMessage.value = "Must be logged in to change who can see your location."
            return
        }
        locationRepository.setLocationViewer(currentUserId, contactId, canSee) { success ->
            if (!success) _errorMessage.value = "Couldn't update who can see your location. Please try again."
        }
    }

    /* =====================================================================================
     * Tracking a trusted contact
     * ===================================================================================== */

    /**
     * Connects the listener to track a chosen user (e.g., your trusted contact).
     * Switching to another contact stops the previous listener. Only works if that contact
     * has you in their trusted contacts - otherwise Firestore denies it and errorMessage is set.
     */
    fun startTrackingFriend(friendUserId: String) {
        if (friendUserId.isBlank()) return
        if (friendUserId == trackedUserId && trackingJob?.isActive == true) return

        trackingJob?.cancel()
        trackedUserId = friendUserId
        _trackedUserLocation.value = null
        refreshTimeStatus()

        trackingJob = viewModelScope.launch {
            locationRepository.listenToUserLocation(friendUserId)
                .catch { e ->
                    _trackedUserLocation.value = null
                    _errorMessage.value =
                        if ((e as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                            "This contact isn't sharing their location with you."
                        } else {
                            "Couldn't load location: ${e.message}"
                        }
                }
                .collect { incomingPayload ->
                    _trackedUserLocation.value = incomingPayload
                    // Instantly update status string the split-second a fresh network packet lands
                    refreshTimeStatus()
                }
        }
    }

    fun stopTrackingFriend() {
        trackingJob?.cancel()
        trackingJob = null
        trackedUserId = null
        _trackedUserLocation.value = null
        refreshTimeStatus()
    }

    fun clearError() {
        _errorMessage.value = null
    }

    companion object {
        const val DEFAULT_INTERVAL_MILLIS = 30_000L
        const val MIN_DISTANCE_METERS = 25f
        // Must stay under LocationPayload.LIVE_WINDOW_MILLIS so a still user keeps showing "Live"
        const val HEARTBEAT_MILLIS = 2 * 60_000L
    }
}
