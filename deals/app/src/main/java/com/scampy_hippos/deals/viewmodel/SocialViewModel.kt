package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.repository.SocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// UI state tracker for finding/adding a user
sealed class SocialUiState {
    object Idle : SocialUiState()
    object Loading : SocialUiState()
    data class UserFound(val uid: String, val username: String) : SocialUiState()
    data class Success(val message: String) : SocialUiState()
    data class Error(val errorMessage: String) : SocialUiState()
}

class SocialViewModel(
    private val repository: SocialRepository = SocialRepository()
) : ViewModel() {

    // Tracks search and button states
    private val _uiState = MutableStateFlow<SocialUiState>(SocialUiState.Idle)
    val uiState: StateFlow<SocialUiState> = _uiState.asStateFlow()

    // Real-time stream of contacts (friends + pending requests)
    private val _contacts = MutableStateFlow<List<ContactItem>>(emptyList())
    val contacts: StateFlow<List<ContactItem>> = _contacts.asStateFlow()

    // Real-time stream of incoming request user UIDs
    private val _incomingRequests = MutableStateFlow<List<String>>(emptyList())
    val incomingRequests: StateFlow<List<String>> = _incomingRequests.asStateFlow()

    /**
     * Start listening for real-time contacts (friends & requests).
     */
    fun startListeningForContacts(currentUserId: String? = Firebase.auth.currentUser?.uid) {
        val uid = currentUserId ?: Firebase.auth.currentUser?.uid ?: return
        repository.listenToContacts(uid) { updatedContacts ->
            _contacts.value = updatedContacts
        }
    }

    /**
     * Look up a user by username and send a friend request.
     */
    fun addContactByUsername(username: String, currentUserId: String? = Firebase.auth.currentUser?.uid) {
        val uid = currentUserId ?: Firebase.auth.currentUser?.uid ?: ""
        if (uid.isBlank()) {
            _uiState.value = SocialUiState.Error("Must be logged in to add contacts")
            return
        }
        val trimmed = username.trim()
        if (trimmed.isBlank()) {
            _uiState.value = SocialUiState.Error("Username cannot be empty")
            return
        }

        _uiState.value = SocialUiState.Loading
        repository.findUserByUsername(trimmed) { success, data, error ->
            if (success && data != null) {
                val targetUid = data["uid"] as? String ?: ""
                if (targetUid.isBlank()) {
                    _uiState.value = SocialUiState.Error("Target user ID missing")
                } else if (targetUid == uid) {
                    _uiState.value = SocialUiState.Error("You cannot add yourself as a contact")
                } else {
                    sendRequest(uid, targetUid)
                }
            } else {
                _uiState.value = SocialUiState.Error(error ?: "User not found")
            }
        }
    }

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
     * Start listening for real-time incoming requests.
     */
    fun startListeningForRequests(currentUserId: String) {
        repository.listenToIncomingRequests(currentUserId) { uids ->
            _incomingRequests.value = uids
        }
    }

    /**
     * Accept a pending request.
     */
    fun acceptRequest(currentUserId: String? = Firebase.auth.currentUser?.uid, friendId: String) {
        val uid = currentUserId ?: Firebase.auth.currentUser?.uid ?: ""
        if (uid.isBlank()) {
            _uiState.value = SocialUiState.Error("User not logged in")
            return
        }
        _uiState.value = SocialUiState.Loading
        repository.acceptFriendRequest(uid, friendId) { success, error ->
            if (success) {
                _uiState.value = SocialUiState.Success("Accepted friend request!")
                startListeningForContacts(uid)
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
