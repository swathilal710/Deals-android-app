package com.scampy_hippos.deals.viewmodel

import com.scampy_hippos.deals.data.network.ConnectivityObserver
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.scampy_hippos.deals.data.model.ActiveConversation
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.model.ConversationPreview
import com.scampy_hippos.deals.data.network.MessagePayload
import com.scampy_hippos.deals.data.repository.ChatRepository
import com.scampy_hippos.deals.data.repository.SocialRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Shown under your own messages that haven't reached the server yet. Sent messages have no status.
enum class MessageDeliveryStatus {
    SENDING,              // online, Firestore is still confirming it
    WAITING_FOR_NETWORK   // offline - saved on the phone, sends automatically on reconnect
}

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val socialRepository: SocialRepository,
    connectivityObserver: ConnectivityObserver
) : ViewModel() {

    private val firebaseAuth = FirebaseAuth.getInstance()

    // Holds the historical thread stream list of messages for the active screen
    private val _messageThread = MutableStateFlow<List<MessagePayload>>(emptyList())
    val messageThread: StateFlow<List<MessagePayload>> = _messageThread.asStateFlow()

    private val _pendingMessageIds = MutableStateFlow<Set<String>>(emptySet())

    // messageId -> status, only for messages not yet confirmed by the server
    val pendingMessageStatus: StateFlow<Map<String, MessageDeliveryStatus>> =
        combine(_pendingMessageIds, connectivityObserver.isOnline) { pendingIds, isOnline ->
            val status = if (isOnline) MessageDeliveryStatus.SENDING else MessageDeliveryStatus.WAITING_FOR_NETWORK
            pendingIds.associateWith { status }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // null = not loaded yet. Contacts come from SocialViewModel, previews are loaded here in parallel.
    private val _contacts = MutableStateFlow<List<ContactItem>?>(null)
    private val _previews = MutableStateFlow<Map<String, ConversationPreview>?>(null)

    // Holds only active conversation rooms that contain actual message history
    val activeConversations: StateFlow<List<ActiveConversation>> =
        combine(_contacts, _previews) { contacts, previews ->
            if (contacts == null || previews == null) return@combine emptyList()
            contacts.mapNotNull { contact ->
                previews[contact.id]?.let {
                    ActiveConversation(contact, it.lastMessage, it.lastTimestamp)
                }
            }.sortedByDescending { it.lastTimestamp }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // False until we know whether there are conversations to show, so the UI can show a spinner
    val activeConversationsLoaded: StateFlow<Boolean> =
        combine(_contacts, _previews) { contacts, previews ->
            previews != null && (previews.isEmpty() || contacts != null)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private var previewsJob: Job? = null
    private var previewsUid: String? = null
    private var messageThreadJob: Job? = null

    private var currentChatRoomId: String = ""

    /**
     * Starts listening real-time for chat rooms that have actual message history.
     * Safe to call on every screen visit - it only starts once per user.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun startListeningForActiveConversations(currentUserId: String? = firebaseAuth.currentUser?.uid) {
        val myUid = currentUserId ?: firebaseAuth.currentUser?.uid ?: ""
        if (myUid.isBlank() || myUid == previewsUid) return

        previewsUid = myUid
        previewsJob?.cancel()
        _previews.value = null

        previewsJob = viewModelScope.launch {
            // Follows contact IDs directly instead of waiting for SocialViewModel's full profiles
            socialRepository.listenToContactIds(myUid)
                .distinctUntilChanged()
                .flatMapLatest { ids -> chatRepository.listenToConversationPreviews(myUid, ids) }
                .catch { e -> println("ACTIVE CONVERSATIONS ERROR: ${e.message}") }
                .collect { previews ->
                    _previews.value = previews
                }
        }
    }

    /**
     * Supplies contact profiles (names, initials) to pair with the conversation previews.
     */
    fun updateContacts(contacts: List<ContactItem>) {
        _contacts.value = contacts
    }

    /**
     * Initializes the conversation window pipeline by pointing to a specific chat room
     */
    fun loadConversation(friendUserId: String) {
        val myUid = firebaseAuth.currentUser?.uid ?: "mock_user"

        // Generate an un-spoofable unique room key by sorting both UIDs alphabetically
        currentChatRoomId = if (myUid < friendUserId) "${myUid}_$friendUserId" else "${friendUserId}_$myUid"

        // Stop the previous room's listener so they don't pile up, and don't flash the old thread
        messageThreadJob?.cancel()
        _messageThread.value = emptyList()
        _pendingMessageIds.value = emptySet()

        messageThreadJob = viewModelScope.launch {
            chatRepository.listenToChatRoom(currentChatRoomId)
                .catch { e -> println("CHAT ERROR: ${e.message}") }
                .collect { thread ->
                    _messageThread.value = thread.messages
                    _pendingMessageIds.value = thread.pendingMessageIds
                }
        }
    }

    /**
     * Interface trigger to submit a text block string message
     */
    fun sendTextMessage(text: String) {
        val myUid = firebaseAuth.currentUser?.uid ?: "mock_user"
        if (text.isBlank() || currentChatRoomId.isEmpty()) return

        chatRepository.sendMessage(
            chatRoomId = currentChatRoomId,
            senderId = myUid,
            messageText = text.trim()
        )
    }
    fun sendLocationMessage(latitude: Double, longitude: Double) {
        val myUid = firebaseAuth.currentUser?.uid ?: "mock_user"
        if (currentChatRoomId.isEmpty()) return

        // Constructs the string text using your protocol schema structure
        val locationString = "${MessagePayload.LOCATION_PREFIX} ($latitude, $longitude)"

        chatRepository.sendMessage(
            chatRoomId = currentChatRoomId,
            senderId = myUid,
            messageText = locationString
        )
    }
}
