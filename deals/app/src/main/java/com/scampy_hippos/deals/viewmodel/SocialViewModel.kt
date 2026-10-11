package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.repository.SocialRepository // Use your app's actual package name
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// UI state tracker for finding/adding a user
sealed class SocialUiState {
    object Idle : SocialUiState()
    object Loading : SocialUiState()
    data class UserFound(val uid: String, val username: String) : SocialUiState()
    data class Success(val message: String) : SocialUiState()
    data class Error(val errorMessage: String) : SocialUiState()
}

class SocialViewModel(private val repository: SocialRepository) : ViewModel() {

    // Tracks search and button states
    private val _uiState = MutableStateFlow<SocialUiState>(SocialUiState.Idle)
    val uiState: StateFlow<SocialUiState> = _uiState.asStateFlow()

    // Real-time stream of incoming request user UIDs
    private val _incomingRequests = MutableStateFlow<List<String>>(emptyList())
    val incomingRequests: StateFlow<List<String>> = _incomingRequests.asStateFlow()

    /**
     * Look up a user by typing their username.
     */
    fun searchUser(username: String) {
        if (username.isBlank()) {
            _uiState.value = SocialUiState.Error("Username cannot be empty")
            return
        }

        _uiState.value = SocialUiState.Loading
        repository.findUserByUsername(username) { success, data, error ->
            if (success && data != null) {
                val uid = data["uid"] as? String ?: ""
                val foundUsername = data["username"] as? String ?: ""
                _uiState.value = SocialUiState.UserFound(uid, foundUsername)
            } else {
                _uiState.value = SocialUiState.Error(error ?: "User not found")
            }
        }
    }

    /**
     * Send an outbound friend request.
     */
    fun sendRequest(currentUserId: String, targetUserId: String) {
        _uiState.value = SocialUiState.Loading
        repository.sendFriendRequest(currentUserId, targetUserId) { success, error ->
            if (success) {
                _uiState.value = SocialUiState.Success("Friend request sent successfully!")
            } else {
                _uiState.value = SocialUiState.Error(error ?: "Failed to send request")
            }
        }
    }

    /**
     * Start listening for real-time incoming requests (e.g., call this when the screen opens).
     */
    fun startListeningForRequests(currentUserId: String) {
        repository.listenToIncomingRequests(currentUserId) { uids ->
            _incomingRequests.value = uids
        }
    }

    /**
     * Accept a pending request.
     */
    fun acceptRequest(currentUserId: String, friendId: String) {
        _uiState.value = SocialUiState.Loading
        repository.acceptFriendRequest(currentUserId, friendId) { success, error ->
            if (success) {
                _uiState.value = SocialUiState.Success("You are now friends!")
            } else {
                _uiState.value = SocialUiState.Error(error ?: "Failed to accept request")
            }
        }
    }

    /**
     * Clear messages and return to a clean state.
     */
    fun resetUiState() {
        _uiState.value = SocialUiState.Idle
    }
}
