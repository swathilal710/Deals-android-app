package com.scampy_hippos.deals.viewmodel

import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.ListenerRegistration
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.repository.SocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import com.scampy_hippos.deals.data.model.ContactStatus

// UI state tracker for finding/adding a user
sealed class SocialUiState {
    object Idle : SocialUiState()
    object Loading : SocialUiState()
    data class UserFound(val uid: String, val username: String) : SocialUiState()
    data class Success(val message: String) : SocialUiState()
    data class Error(val errorMessage: String) : SocialUiState()
}

@HiltViewModel
class SocialViewModel @Inject constructor(
    private val repository: SocialRepository
) : ViewModel() {

    // Tracks search and button states
    private val _uiState = MutableStateFlow<SocialUiState>(SocialUiState.Idle)
    val uiState: StateFlow<SocialUiState> = _uiState.asStateFlow()

    // Real-time stream of contacts (friends + pending requests)
    private val _contacts = MutableStateFlow<List<ContactItem>>(emptyList())
    val contacts: StateFlow<List<ContactItem>> = _contacts.asStateFlow()

    // False until the first contacts snapshot arrives, so screens can tell "loading" from "no contacts"
    private val _contactsLoaded = MutableStateFlow(false)
    val contactsLoaded: StateFlow<Boolean> = _contactsLoaded.asStateFlow()

    private var contactsRegistration: ListenerRegistration? = null
    private var contactsUid: String? = null

    // Real-time stream of incoming request user UIDs
    private val _incomingRequests = MutableStateFlow<List<String>>(emptyList())
    val incomingRequests: StateFlow<List<String>> = _incomingRequests.asStateFlow()

    // Tracks the private note input state, loading states, and error handling
    private val _noteUiState = MutableStateFlow(FriendNoteUiState())
    val noteUiState: StateFlow<FriendNoteUiState> = _noteUiState.asStateFlow()

    /**
     * Start listening for real-time contacts (friends & requests).
     */
    fun startListeningForContacts(currentUserId: String? = Firebase.auth.currentUser?.uid) {
        val uid = currentUserId ?: Firebase.auth.currentUser?.uid ?: return

        // Already live for this user - the snapshot listener keeps contacts up to date on its own
        if (uid == contactsUid) return

        contactsRegistration?.remove()
        contactsUid = uid
        contactsRegistration = repository.listenToContacts(uid) { updatedContacts ->
            _contacts.value = updatedContacts
            _contactsLoaded.value = true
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

    /* =====================================================================================
     * Private Friend Notes Operations
     * ===================================================================================== */

    /**
     * Call this when navigating into a specific friend's details/profile view.
     */
    fun loadNoteForFriend(friendId: String, currentUserId: String? = Firebase.auth.currentUser?.uid) {
        val uid = currentUserId ?: Firebase.auth.currentUser?.uid ?: ""
        if (uid.isBlank() || friendId.isBlank()) {
            _noteUiState.update { it.copy(errorMessage = "Invalid user session or friend profile reference.") }
            return
        }

        _noteUiState.update { it.copy(isLoading = true, errorMessage = null, isSaveSuccess = false) }

        repository.getNoteForFriend(uid, friendId) { success, content, error ->
            if (success) {
                _noteUiState.update {
                    it.copy(
                        noteText = content ?: "",
                        isLoading = false
                    )
                }
            } else {
                _noteUiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error ?: "Failed to retrieve saved notes."
                    )
                }
            }
        }
    }

    /**
     * Updates the local notes input string representation as the user types text.
     */
    fun onNoteTextChanged(newText: String) {
        _noteUiState.update {
            it.copy(
                noteText = newText,
                isSaveSuccess = false
            )
        }
    }

    /**
     * Commits the current state notes string to Firestore. Automatically converts completely
     * blank notes into a safe document deletion invocation for clean database upkeep.
     */
    fun saveNote(friendId: String, currentUserId: String? = Firebase.auth.currentUser?.uid) {
        val uid = currentUserId ?: Firebase.auth.currentUser?.uid ?: ""
        if (uid.isBlank() || friendId.isBlank()) {
            _noteUiState.update { it.copy(errorMessage = "Failed to save. Verification error.") }
            return
        }

        val currentText = _noteUiState.value.noteText.trim()
        _noteUiState.update { it.copy(isSaving = true, errorMessage = null) }

        if (currentText.isEmpty()) {
            repository.deleteNoteForFriend(uid, friendId) { success, error ->
                handleNoteSaveResult(success, error, "")
            }
        } else {
            repository.saveNoteForFriend(uid, friendId, currentText) { success, error ->
                handleNoteSaveResult(success, error, currentText)
            }
        }
    }

    private fun handleNoteSaveResult(success: Boolean, error: String?, updatedText: String) {
        if (success) {
            _noteUiState.update {
                it.copy(
                    noteText = updatedText,
                    isSaving = false,
                    isSaveSuccess = true
                )
            }
        } else {
            _noteUiState.update {
                it.copy(
                    isSaving = false,
                    errorMessage = error ?: "An error occurred while saving your note change."
                )
            }
        }
    }

    /**
     * Dismisses active error tags from the Note layout interface.
     */
    fun clearNoteError() {
        _noteUiState.update { it.copy(errorMessage = null) }
    }
    private val _isSafeToStay = MutableStateFlow(true)
    val isSafeToStay: StateFlow<Boolean> = _isSafeToStay.asStateFlow()

    /**
     * Toggles the "safe to stay" status and pushes the update to a specific friend.
     */
    fun toggleMySafeStatus(currentUserId: String? = Firebase.auth.currentUser?.uid) {
        val uid = currentUserId ?: Firebase.auth.currentUser?.uid ?: ""
        if (uid.isBlank()) {
            _uiState.value = SocialUiState.Error("Must be logged in to modify safety status.")
            return
        }

        // 1. Gather all currently active trusted friend IDs from your existing contact stream
        val activeFriendIds = _contacts.value
            .filter { it.status == ContactStatus.TRUSTED }
            .map { it.id }

        // 2. Look at the current state of a friend to determine the opposite switch target (simulate toggle action)
        // If your own status is tracked elsewhere, replace this with your preference source.
        // For now, we will look at whether any active friend is currently displaying true/false to reverse it.
        val currentStatusValue = _contacts.value.firstOrNull { it.isTrusted }?.isSafeToStay ?: true
        val targetSafeState = !currentStatusValue

        _uiState.value = SocialUiState.Loading

        // 3. Fire the bulk repository command
        repository.updateMySafeStatusForFriends(uid, activeFriendIds, targetSafeState) { success, error ->
            if (success) {
                _uiState.value = SocialUiState.Success("Safety status updated successfully.")
                // Refresh contacts list to synchronize local view changes immediately
                startListeningForContacts(uid)
            } else {
                _uiState.value = SocialUiState.Error(error ?: "Failed to sync safety toggle across contacts.")
            }
        }
    }

    override fun onCleared() {
        contactsRegistration?.remove()
        super.onCleared()
    }
}
