package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.scampy_hippos.deals.data.network.MessagePayload
import com.scampy_hippos.deals.data.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChatViewModel : ViewModel() {

    private val chatRepository = ChatRepository()
    private val firebaseAuth = FirebaseAuth.getInstance()

    // Holds the historical thread stream list of messages for the active screen
    private val _messageThread = MutableStateFlow<List<MessagePayload>>(emptyList())
    val messageThread: StateFlow<List<MessagePayload>> = _messageThread.asStateFlow()

    private var currentChatRoomId: String = ""

    /**
     * Initializes the conversation window pipeline by pointing to a specific chat room
     */
    fun loadConversation(friendUserId: String) {
        val myUid = firebaseAuth.currentUser?.uid ?: "mock_user"

        // Generate an un-spoofable unique room key by sorting both UIDs alphabetically
        currentChatRoomId = if (myUid < friendUserId) "${myUid}_$friendUserId" else "${friendUserId}_$myUid"

        viewModelScope.launch {
            chatRepository.listenToChatRoom(currentChatRoomId).collect { incomingList ->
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
}
