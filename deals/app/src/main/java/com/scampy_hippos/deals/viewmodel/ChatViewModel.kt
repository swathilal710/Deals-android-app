package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.scampy_hippos.deals.data.model.ActiveConversation
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.network.MessagePayload
import com.scampy_hippos.deals.data.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class ChatViewModel : ViewModel() {

    private val chatRepository = ChatRepository()
    private val firebaseAuth = FirebaseAuth.getInstance()

    // Holds the historical thread stream list of messages for the active screen
    private val _messageThread = MutableStateFlow<List<MessagePayload>>(emptyList())
    val messageThread: StateFlow<List<MessagePayload>> = _messageThread.asStateFlow()

    // Holds only active conversation rooms that contain actual message history
    private val _activeConversations = MutableStateFlow<List<ActiveConversation>>(emptyList())
    val activeConversations: StateFlow<List<ActiveConversation>> = _activeConversations.asStateFlow()

    private var currentChatRoomId: String = ""

    /**
     * Starts listening real-time for chat rooms that have actual message history.
     */
    fun startListeningForActiveConversations(
        contacts: List<ContactItem>,
        currentUserId: String? = firebaseAuth.currentUser?.uid
    ) {
        val myUid = currentUserId ?: firebaseAuth.currentUser?.uid ?: ""
        if (myUid.isBlank() || contacts.isEmpty()) {
            _activeConversations.value = emptyList()
            return
        }

        viewModelScope.launch {
            chatRepository.listenToActiveConversations(myUid, contacts)
                .catch { e -> println("ACTIVE CONVERSATIONS ERROR: ${e.message}") }
                .collect { list ->
                    _activeConversations.value = list
                }
        }
    }

    /**
     * Initializes the conversation window pipeline by pointing to a specific chat room
     */
    fun loadConversation(friendUserId: String) {
        val myUid = firebaseAuth.currentUser?.uid ?: "mock_user"

        // Generate an un-spoofable unique room key by sorting both UIDs alphabetically
        currentChatRoomId = if (myUid < friendUserId) "${myUid}_$friendUserId" else "${friendUserId}_$myUid"

        viewModelScope.launch {
            chatRepository.listenToChatRoom(currentChatRoomId)
                .catch { e -> println("CHAT ERROR: ${e.message}") }
                .collect { incomingList ->
                    _messageThread.value = incomingList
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

    private val _supportMessages = MutableStateFlow<List<MessagePayload>>(emptyList())
    val supportMessages: StateFlow<List<MessagePayload>> = _supportMessages.asStateFlow()

    private val _supportSendResult = MutableStateFlow<Pair<Boolean, String?>?>(null)
    val supportSendResult: StateFlow<Pair<Boolean, String?>?> = _supportSendResult.asStateFlow()

    /**
     * Interface trigger for Users and Trusted Users to send an anonymous message to Support Staff.
     */
    fun sendAnonymousSupportMessage(text: String) {
        if (text.isBlank()) return

        chatRepository.sendAnonymousSupportMessage(
            messageText = text.trim()
        ) { success, errorMessage ->
            _supportSendResult.value = Pair(success, errorMessage)
        }
    }

    /**
     * Interface trigger for Support Staff to listen to the support inbox in real time.
     */
    fun listenToSupportInbox() {
        viewModelScope.launch {
            chatRepository.listenToSupportMessages()
                .catch { e -> println("SUPPORT CHAT ERROR: ${e.message}") }
                .collect { incomingList ->
                    _supportMessages.value = incomingList
                }
        }
    }

    fun resetSupportSendResult() {
        _supportSendResult.value = null
    }
}
