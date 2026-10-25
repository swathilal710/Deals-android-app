package com.scampy_hippos.deals.viewmodel

import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.SupportConversation
import com.scampy_hippos.deals.data.model.SupportConversationStatus
import com.scampy_hippos.deals.data.network.MessagePayload
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.data.repository.SupportChatRepository
import com.scampy_hippos.deals.data.repository.UserRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SupportChatUiState(
    val role: UserRole? = null,
    val isLoading: Boolean = false,
    // False until the first conversation list arrives, so the UI doesn't show a misleading empty state
    val conversationsLoaded: Boolean = false,
    // Requester: their own conversations. Support staff: conversations delegated to them.
    val conversations: List<SupportConversation> = emptyList(),
    // Support staff only: conversations nobody was available to take
    val unassignedQueue: List<SupportConversation> = emptyList(),
    val activeConversationId: String? = null,
    val messages: List<MessagePayload> = emptyList(),
    val isStaffAvailable: Boolean = false,
    val errorMessage: String? = null
) {
    val isSupportStaff: Boolean get() = role == UserRole.SUPPORT
    val canAskQuestions: Boolean get() = role == UserRole.USER || role == UserRole.TRUSTED_USER

    val activeConversation: SupportConversation?
        get() = (conversations + unassignedQueue).find { it.id == activeConversationId }
}

@HiltViewModel
class SupportChatViewModel @Inject constructor(
    private val repository: SupportChatRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SupportChatUiState())
    val uiState: StateFlow<SupportChatUiState> = _uiState.asStateFlow()

    private var messagesJob: Job? = null

    private val myUid: String?
        get() = authRepository.getCurrentUser()?.uid

    /**
     * Call when the support screen opens. Looks up the user's role, then starts the
     * listeners for that side of the feature. Support staff join the delegation pool automatically.
     */
    fun start() {
        val uid = myUid ?: return setError("You must be logged in to use support chat.")
        if (_uiState.value.role != null) return

        _uiState.update { it.copy(isLoading = true) }
        authRepository.getUserRole(uid) { role, error ->
            if (error != null) {
                // Don't guess the role on failure - staff would otherwise land on the requester side
                _uiState.update { it.copy(isLoading = false, errorMessage = error) }
                return@getUserRole
            }

            _uiState.update { it.copy(role = role, isLoading = false) }

            when (role) {
                UserRole.USER, UserRole.TRUSTED_USER -> {
                    viewModelScope.launch {
                        repository.listenToMyConversations(uid)
                            .catch { e -> setError(e.message) }
                            .collect { list ->
                                _uiState.update { it.copy(conversations = list, conversationsLoaded = true) }
                                // Resume the most recent conversation that's still going
                                if (_uiState.value.activeConversationId == null) {
                                    list.firstOrNull { it.status != SupportConversationStatus.CLOSED }
                                        ?.let { openConversation(it.id) }
                                }
                            }
                    }
                }
                UserRole.SUPPORT -> {
                    setAvailability(true)
                    collectInto(repository.listenToAssignedConversations(uid)) {
                        copy(conversations = it, conversationsLoaded = true)
                    }
                    collectInto(repository.listenToUnassignedConversations()) { copy(unassignedQueue = it) }
                }
                UserRole.ADMIN -> setError("Support chat isn't available for admin accounts.")
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Requester actions
    // ---------------------------------------------------------------------------------------------

    /**
     * Opens a new anonymous conversation; it is delegated to support staff automatically.
     */
    fun askQuestion(text: String) {
        val uid = myUid ?: return setError("You must be logged in to contact support.")
        if (!_uiState.value.canAskQuestions) return setError("Only users can ask support questions.")
        if (text.isBlank() || _uiState.value.isLoading) return

        _uiState.update { it.copy(isLoading = true) }
        repository.startConversation(uid, text) { success, conversationId, error ->
            _uiState.update { it.copy(isLoading = false) }
            if (success && conversationId != null) {
                openConversation(conversationId)
            } else {
                setError(error ?: "Couldn't reach support. Please try again.")
            }
        }
    }

    /**
     * Requester send button: continues the open conversation, or starts a new one if there
     * isn't one yet (or the last one was closed by support).
     */
    fun sendOrAsk(text: String) {
        val state = _uiState.value
        val hasOpenConversation = state.activeConversationId != null &&
                state.activeConversation?.status != SupportConversationStatus.CLOSED

        if (hasOpenConversation) sendMessage(text) else askQuestion(text)
    }

    // ---------------------------------------------------------------------------------------------
    // Support staff actions
    // ---------------------------------------------------------------------------------------------

    /**
     * Toggles whether new conversations get delegated to this staff member.
     */
    fun setAvailability(available: Boolean) {
        val uid = myUid ?: return
        if (!_uiState.value.isSupportStaff) return

        repository.setStaffAvailability(uid, available) { success, error ->
            if (success) {
                _uiState.update { it.copy(isStaffAvailable = available) }
            } else {
                setError(error ?: "Couldn't update availability.")
            }
        }
    }

    fun claimConversation(conversationId: String) {
        val uid = myUid ?: return
        if (!_uiState.value.isSupportStaff) return

        repository.claimConversation(conversationId, uid) { claimed, error ->
            if (claimed) openConversation(conversationId) else setError(error)
        }
    }

    fun closeConversation(conversationId: String) {
        if (!_uiState.value.isSupportStaff) return
        repository.closeConversation(conversationId) { success, error ->
            if (!success) setError(error ?: "Couldn't close the conversation.")
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Shared
    // ---------------------------------------------------------------------------------------------

    fun openConversation(conversationId: String) {
        messagesJob?.cancel()
        _uiState.update { it.copy(activeConversationId = conversationId, messages = emptyList()) }
        messagesJob = collectInto(repository.listenToMessages(conversationId)) { copy(messages = it) }
    }

    fun leaveConversation() {
        messagesJob?.cancel()
        messagesJob = null
        _uiState.update { it.copy(activeConversationId = null, messages = emptyList()) }
    }

    /**
     * Sends a message into the open conversation. Requester messages always go out as ANONYMOUS.
     */
    fun sendMessage(text: String) {
        val state = _uiState.value
        val conversationId = state.activeConversationId ?: return
        if (text.isBlank()) return
        if (state.activeConversation?.status == SupportConversationStatus.CLOSED) {
            return setError("This conversation has been closed.")
        }

        val onResult: (Boolean, String?) -> Unit = { success, error ->
            if (!success) setError(error ?: "Message failed to send.")
        }

        when {
            state.canAskQuestions -> repository.sendRequesterMessage(conversationId, text, onResult)
            state.isSupportStaff -> {
                val uid = myUid ?: return
                repository.sendStaffMessage(conversationId, uid, text, onResult)
            }
        }
    }

    /**
     * True if [message] should be drawn on the current user's side of the chat.
     */
    fun isOwnMessage(message: MessagePayload): Boolean =
        if (_uiState.value.isSupportStaff) {
            message.senderId == myUid
        } else {
            message.senderId == SupportChatRepository.ANONYMOUS_SENDER_ID
        }

    /**
     * Display name for a message's sender. Never exposes the requester's identity to staff.
     */
    fun senderLabel(message: MessagePayload): String = when {
        isOwnMessage(message) -> "You"
        message.senderId == SupportChatRepository.ANONYMOUS_SENDER_ID ->
            _uiState.value.activeConversation?.anonymousAlias ?: "Anonymous"
        else -> "Support"
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun setError(message: String?) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    private fun <T> collectInto(
        flow: Flow<T>,
        reduce: SupportChatUiState.(T) -> SupportChatUiState
    ): Job = viewModelScope.launch {
        flow.catch { e -> setError(e.message) }
            .collect { value -> _uiState.update { it.reduce(value) } }
    }

    override fun onCleared() {
        // Take staff out of the delegation pool when they leave the support screen
        if (_uiState.value.isSupportStaff) {
            myUid?.let { repository.setStaffAvailability(it, false) }
        }
        super.onCleared()
    }
}
