package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.model.SharedFile
import com.scampy_hippos.deals.data.model.SharedNote
import com.scampy_hippos.deals.data.model.UploadedFile
import com.scampy_hippos.deals.data.repository.SharedFilesRepository
import com.scampy_hippos.deals.data.repository.SharedNotesRepository
import com.scampy_hippos.deals.data.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Sharing notes, documents and photos with Trusted Users.
 * Owner side: who each item is shared with, and changing that.
 * Recipient side: what a given contact has shared with me, and opening shared files.
 */
@HiltViewModel
class SharingViewModel @Inject constructor(
    private val sharedNotesRepository: SharedNotesRepository,
    private val sharedFilesRepository: SharedFilesRepository,
    private val socialRepository: SocialRepository,
    private val firebaseAuth: FirebaseAuth
) : ViewModel() {

    private val myUid: String get() = firebaseAuth.currentUser?.uid.orEmpty()

    // =============================================================================================
    // Owner side
    // =============================================================================================

    // noteId -> recipient ids
    private val _myShares = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val myShares: StateFlow<Map<String, Set<String>>> = _myShares.asStateFlow()

    // fileId -> recipient ids
    private val _myFileShares = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val myFileShares: StateFlow<Map<String, Set<String>>> = _myFileShares.asStateFlow()

    // Accepted contacts with the TRUSTED_USER role - the only people items can be shared with
    private val _shareTargets = MutableStateFlow<List<ContactItem>>(emptyList())
    val shareTargets: StateFlow<List<ContactItem>> = _shareTargets.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var ownerUid: String? = null
    private var mySharesJob: Job? = null
    private var myFileSharesJob: Job? = null
    private var contactsRegistration: ListenerRegistration? = null

    /** Call when the Notes or Documents screen opens. Safe to call repeatedly. */
    fun startOwnerSide() {
        val uid = myUid
        if (uid.isBlank() || uid == ownerUid) return
        ownerUid = uid

        mySharesJob?.cancel()
        mySharesJob = viewModelScope.launch {
            sharedNotesRepository.listenToMyShares(uid).collect { _myShares.value = it }
        }
        myFileSharesJob?.cancel()
        myFileSharesJob = viewModelScope.launch {
            sharedFilesRepository.listenToMyShares(uid).collect { _myFileShares.value = it }
        }

        contactsRegistration?.remove()
        contactsRegistration = socialRepository.listenToContacts(uid) { contacts ->
            _shareTargets.value = contacts
                .filter { it.isTrusted && it.isTrustedUserAccount }
                .sortedBy { it.name.ifBlank { it.username }.lowercase() }
        }
    }

    /** Makes the note shared with exactly [selectedRecipients]. */
    fun saveSharing(note: UploadedFile, selectedRecipients: Set<String>) {
        if (_isSaving.value) return
        val current = _myShares.value[note.id].orEmpty()
        val toAdd = selectedRecipients - current
        val toRemove = current - selectedRecipients
        if (toAdd.isEmpty() && toRemove.isEmpty()) return

        _isSaving.value = true
        sharedNotesRepository.updateNoteSharing(myUid, note, toAdd, toRemove) { success, error ->
            _isSaving.value = false
            _message.value = if (success) sharingResultText(note.name, selectedRecipients.size)
                else error ?: "Couldn't update sharing. Please try again."
        }
    }

    /** Makes the document/photo shared with exactly [selectedRecipients] (uploads a copy per new person). */
    fun saveFileSharing(file: UploadedFile, selectedRecipients: Set<String>) {
        if (_isSaving.value) return
        val current = _myFileShares.value[file.id].orEmpty()
        val toAdd = selectedRecipients - current
        val toRemove = current - selectedRecipients
        if (toAdd.isEmpty() && toRemove.isEmpty()) return

        _isSaving.value = true
        viewModelScope.launch {
            val result = sharedFilesRepository.updateFileSharing(myUid, file, toAdd, toRemove)
            _isSaving.value = false
            _message.value = result.fold(
                onSuccess = { sharingResultText(file.name, selectedRecipients.size) },
                onFailure = { it.message ?: "Couldn't update sharing. Please try again." }
            )
        }
    }

    private fun sharingResultText(name: String, count: Int) = when (count) {
        0 -> "\"$name\" is no longer shared."
        1 -> "\"$name\" is shared with 1 trusted user."
        else -> "\"$name\" is shared with $count trusted users."
    }

    /** Call when the owner deletes a note, so no shared copies are left behind. */
    fun onNoteDeleted(noteId: String) {
        if (_myShares.value[noteId].isNullOrEmpty()) return
        sharedNotesRepository.unshareNoteEverywhere(myUid, noteId)
    }

    /** Call when the owner deletes a document/photo, so no shared copies are left behind. */
    fun onFileDeleted(fileId: String) {
        if (_myFileShares.value[fileId].isNullOrEmpty()) return
        val uid = myUid
        viewModelScope.launch { sharedFilesRepository.unshareFileEverywhere(uid, fileId) }
    }

    fun clearMessage() {
        _message.value = null
    }

    // =============================================================================================
    // Recipient side
    // =============================================================================================

    private val _sharedWithMe = MutableStateFlow<List<SharedNote>>(emptyList())
    val sharedWithMe: StateFlow<List<SharedNote>> = _sharedWithMe.asStateFlow()

    private val _filesSharedWithMe = MutableStateFlow<List<SharedFile>>(emptyList())
    val filesSharedWithMe: StateFlow<List<SharedFile>> = _filesSharedWithMe.asStateFlow()

    // A shared file that's been downloaded and should be shown in the preview dialog
    private val _openedFile = MutableStateFlow<UploadedFile?>(null)
    val openedFile: StateFlow<UploadedFile?> = _openedFile.asStateFlow()

    // Id of the shared file currently downloading, for a spinner on its row
    private val _downloadingId = MutableStateFlow<String?>(null)
    val downloadingId: StateFlow<String?> = _downloadingId.asStateFlow()

    private var sharedWithMeOwner: String? = null
    private var sharedWithMeJob: Job? = null
    private var filesSharedWithMeJob: Job? = null

    /** Follows the notes and files [ownerId] has shared with me (e.g. while their contact info is open). */
    fun startListeningToItemsFrom(ownerId: String) {
        if (ownerId == sharedWithMeOwner && sharedWithMeJob?.isActive == true) return
        sharedWithMeOwner = ownerId
        _sharedWithMe.value = emptyList()
        _filesSharedWithMe.value = emptyList()
        val uid = myUid

        sharedWithMeJob?.cancel()
        sharedWithMeJob = viewModelScope.launch {
            sharedNotesRepository.listenToNotesSharedWithMe(uid, ownerId).collect { _sharedWithMe.value = it }
        }
        filesSharedWithMeJob?.cancel()
        filesSharedWithMeJob = viewModelScope.launch {
            sharedFilesRepository.listenToFilesSharedWithMe(uid, ownerId).collect { _filesSharedWithMe.value = it }
        }
    }

    /** Downloads (or reuses) a shared file, then shows it via [openedFile]. */
    fun openSharedFile(sharedFile: SharedFile) {
        if (_downloadingId.value != null) return
        _downloadingId.value = sharedFile.id
        viewModelScope.launch {
            sharedFilesRepository.download(sharedFile)
                .onSuccess { _openedFile.value = it }
                .onFailure { _message.value = "Couldn't open \"${sharedFile.name}\": ${it.message}" }
            _downloadingId.value = null
        }
    }

    fun closeOpenedFile() {
        _openedFile.value = null
    }

    override fun onCleared() {
        contactsRegistration?.remove()
        super.onCleared()
    }
}
