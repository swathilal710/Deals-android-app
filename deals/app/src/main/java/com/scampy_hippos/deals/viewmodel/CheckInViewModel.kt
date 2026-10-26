package com.scampy_hippos.deals.ui.checkin

import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.CheckInRequest
import com.scampy_hippos.deals.data.repository.CheckInRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class CheckInViewModel @Inject constructor(
    private val repository: CheckInRepository
) : ViewModel() {

    // Backing property to track UI state (Loading, Success, Error)
    private val _uiState = MutableStateFlow<CheckInUiState>(CheckInUiState.Idle)
    val uiState: StateFlow<CheckInUiState> = _uiState.asStateFlow()

    // Holds the list of live incoming requests for the user to respond to
    private val _incomingRequests = MutableStateFlow<List<CheckInRequest>>(emptyList())
    val incomingRequests: StateFlow<List<CheckInRequest>> = _incomingRequests.asStateFlow()

    /**
     * Call this when a user presses the "Request Check-In" button
     */
    fun sendCheckInRequest(requesterId: String, responderId: String) {
        _uiState.value = CheckInUiState.Loading

        viewModelScope.launch {
            repository.createCheckInRequest(
                requesterId = requesterId,
                responderId = responderId,
                onSuccess = {
                    _uiState.value = CheckInUiState.Success("Check-in request sent successfully!")
                },
                onFailure = { exception ->
                    _uiState.value = CheckInUiState.Error(exception.localizedMessage ?: "An error occurred")
                }
            )
        }
    }

    /**
     * Call this when a user acts on an incoming request (e.g., clicks "I'm Safe" or ignores it)
     */
    fun respondToCheckIn(requestId: String, status: String) { // "completed" or "expired"
        viewModelScope.launch {
            repository.updateCheckInStatus(
                requestId = requestId,
                newStatus = status,
                onSuccess = {
                    // Handled automatically via the real-time listener updating the list
                },
                onFailure = { exception ->
                    _uiState.value = CheckInUiState.Error(exception.localizedMessage ?: "Failed to update status")
                }
            )
        }
    }

    /**
     * Start listening for active requests targeting this user.
     * Call this inside your Activity's onCreate or a Fragment's onViewCreated.
     */
    fun startListeningForRequests(currentUserId: String) {
        repository.listenForIncomingRequests(currentUserId) { requests ->
            _incomingRequests.value = requests
        }
    }
}

/**
 * Sealed interface representing the different states of our Check-In network actions
 */
sealed interface CheckInUiState {
    object Idle : CheckInUiState
    object Loading : CheckInUiState
    data class Success(val message: String) : CheckInUiState
    data class Error(val errorMessage: String) : CheckInUiState
}
