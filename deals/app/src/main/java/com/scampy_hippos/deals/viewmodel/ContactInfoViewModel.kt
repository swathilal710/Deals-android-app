package com.scampy_hippos.deals.viewmodel

import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import com.scampy_hippos.deals.data.model.SafeToStay
import androidx.lifecycle.viewModelScope
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.scampy_hippos.deals.data.model.ContactInfo
import com.scampy_hippos.deals.data.repository.SocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ContactInfoUiState(
    val contactId: String = "",
    val saved: ContactInfo = ContactInfo(),   // What's in Firestore
    val draft: ContactInfo = ContactInfo(),   // What's in the text fields while editing
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val safeToStay: SafeToStay = SafeToStay()   // The contact's own status, updated live
) {
    val hasChanges: Boolean get() = draft != saved
}

@HiltViewModel
class ContactInfoViewModel @Inject constructor(
    private val repository: SocialRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactInfoUiState())
    val uiState: StateFlow<ContactInfoUiState> = _uiState.asStateFlow()

    private var safeToStayJob: Job? = null

    /**
     * Call when the contact info screen opens. Resets any state left over from another contact.
     */
    fun load(contactId: String, currentUserId: String? = Firebase.auth.currentUser?.uid) {
        val uid = currentUserId ?: ""
        if (uid.isBlank() || contactId.isBlank()) {
            _uiState.value = ContactInfoUiState(errorMessage = "Invalid user session or contact.")
            return
        }

        _uiState.value = ContactInfoUiState(contactId = contactId, isLoading = true)

        // Follow the contact's "safe to stay" status live while this screen shows them
        safeToStayJob?.cancel()
        safeToStayJob = viewModelScope.launch {
            repository.listenToSafeToStay(contactId).collect { safeToStay ->
                _uiState.update { if (it.contactId == contactId) it.copy(safeToStay = safeToStay) else it }
            }
        }

        repository.getContactInfo(uid, contactId) { success, info, error ->
            // Ignore late results if the user already moved on to another contact
            if (_uiState.value.contactId != contactId) return@getContactInfo

            _uiState.update {
                if (success && info != null) {
                    it.copy(saved = info, draft = info, isLoading = false)
                } else {
                    it.copy(isLoading = false, errorMessage = error ?: "Failed to load contact info.")
                }
            }
        }
    }

    fun startEditing() {
        _uiState.update { it.copy(isEditing = true, draft = it.saved) }
    }

    fun cancelEditing() {
        _uiState.update { it.copy(isEditing = false, draft = it.saved) }
    }

    fun onNameChanged(name: String) {
        if (name.length > MAX_NAME_LENGTH) return
        _uiState.update { it.copy(draft = it.draft.copy(name = name)) }
    }

    fun onPhoneChanged(phone: String) {
        // Digits plus the usual phone punctuation only
        if (phone.length > MAX_PHONE_LENGTH || !phone.all { it.isDigit() || it in PHONE_SYMBOLS }) return
        _uiState.update { it.copy(draft = it.draft.copy(phone = phone)) }
    }

    fun onNotesChanged(notes: String) {
        if (notes.length > MAX_NOTES_LENGTH) return
        _uiState.update { it.copy(draft = it.draft.copy(notes = notes)) }
    }

    fun save(currentUserId: String? = Firebase.auth.currentUser?.uid) {
        val state = _uiState.value
        val uid = currentUserId ?: ""
        if (uid.isBlank() || state.contactId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Failed to save. Verification error.") }
            return
        }
        val previous = state.saved
        val trimmed = ContactInfo(
            name = state.draft.name.trim(),
            phone = state.draft.phone.trim(),
            notes = state.draft.notes.trim()
        )

        // Show the change straight away. Firestore only confirms once the server has it, which
        // never happens while offline - the write is queued locally and syncs when back online.
        _uiState.update {
            it.copy(saved = trimmed, draft = trimmed, isEditing = false, isSaving = true, errorMessage = null)
        }

        repository.saveContactInfo(uid, state.contactId, trimmed) { success, error ->
            if (_uiState.value.contactId != state.contactId) return@saveContactInfo

            _uiState.update {
                if (success) {
                    it.copy(isSaving = false)
                } else {
                    // Rejected (e.g. permissions) - put the old values back
                    it.copy(
                        saved = previous,
                        draft = previous,
                        isSaving = false,
                        errorMessage = error ?: "Failed to save contact info."
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    companion object {
        const val MAX_NAME_LENGTH = 50
        const val MAX_PHONE_LENGTH = 20
        const val MAX_NOTES_LENGTH = 1000
        private const val PHONE_SYMBOLS = "+-() "
    }
}
