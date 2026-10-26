package com.scampy_hippos.deals.data.repository

import com.google.firebase.firestore.MetadataChanges
import javax.inject.Inject
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.scampy_hippos.deals.data.model.ConversationPreview
import com.scampy_hippos.deals.data.network.MessagePayload
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

// One snapshot of a chat room. [pendingMessageIds] are messages saved on this phone
// that Firestore hasn't confirmed on the server yet (offline, or still uploading).
data class ChatThread(
    val messages: List<MessagePayload>,
    val pendingMessageIds: Set<String>
)

class ChatRepository @Inject constructor() {

    private val firestore: FirebaseFirestore get() = try {
        Firebase.firestore("scampiehipposdeals")
    } catch (_: Exception) {
        FirebaseFirestore.getInstance()
    }

    /**
     * Pushes a text payload up to Firestore inside a specific room sub-collection.
     * Optionally takes a [recipientId] and [senderUsername] to trigger an in-app/push notification entry.
     */
    fun sendMessage(
        chatRoomId: String,
        senderId: String,
        messageText: String,
        recipientId: String? = null,
        senderUsername: String? = null
    ) {
        val payload = MessagePayload(
            senderId = senderId,
            text = messageText,
            timestamp = System.currentTimeMillis()
        )

        // Offline, the success listener only fires once the message reaches the server after reconnecting
        firestore.collection("chat_rooms")
            .document(chatRoomId)
            .collection("messages")
            .document(payload.messageId)
            .set(payload)
            .addOnSuccessListener {
                if (!recipientId.isNullOrBlank()) {
                    sendNotificationRecord(
                        recipientId = recipientId,
                        title = senderUsername ?: "New Message",
                        body = messageText,
                        chatRoomId = chatRoomId,
                        senderId = senderId
                    )
                }
            }
            .addOnFailureListener { e ->
                println("CHAT ERROR: Message failed to send -> ${e.message}")
            }
    }

    private fun sendNotificationRecord(
        recipientId: String,
        title: String,
        body: String,
        chatRoomId: String,
        senderId: String
    ) {
        val notificationData = mapOf(
            "title" to title,
            "body" to body,
            "chatRoomId" to chatRoomId,
            "senderId" to senderId,
            "type" to "chat_message",
            "timestamp" to FieldValue.serverTimestamp(),
            "read" to false
        )

        firestore.collection("users")
            .document(recipientId)
            .collection("notifications")
            .add(notificationData)
            .addOnFailureListener { e ->
                println("CHAT NOTIFICATION ERROR: Failed to log notification record -> ${e.message}")
            }
    }

    /**
     * Listens real-time to unread notifications for [currentUserId] (In-App notification fallback).
     */
    fun listenToNotifications(
        currentUserId: String,
        onNewNotification: (title: String, body: String) -> Unit
    ) {
        if (currentUserId.isBlank()) return

        firestore.collection("users").document(currentUserId)
            .collection("notifications")
            .whereEqualTo("read", false)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener

                for (docChange in snapshot.documentChanges) {
                    if (docChange.type == DocumentChange.Type.ADDED) {
                        val doc = docChange.document
                        val title = doc.getString("title") ?: "New Notification"
                        val body = doc.getString("body") ?: ""
                        if (body.isNotBlank()) {
                            onNewNotification(title, body)
                            doc.reference.update("read", true)
                        }
                    }
                }
            }
    }

    /**
     * Listens real-time to the message sub-collection, ordered by timestamp
     * so older messages stay at the top and fresh ones load chronologically.
     * Includes metadata changes so a message flips from pending to sent once the server confirms it.
     */
    fun listenToChatRoom(chatRoomId: String): Flow<ChatThread> = callbackFlow {
        val collectionRef = firestore.collection("chat_rooms")
            .document(chatRoomId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)

        val registration = collectionRef.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                println("CHAT BACKEND ERROR: Listener failed -> ${error.message}")
                close()
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val messages = snapshot.toObjects(MessagePayload::class.java)
                val pendingIds = snapshot.documents
                    .filter { it.metadata.hasPendingWrites() }
                    .map { it.id }
                    .toSet()
                trySend(ChatThread(messages, pendingIds))
            }
        }

        awaitClose {
            println("CHAT BACKEND: Tearing down message listener channel for $chatRoomId")
            registration.remove()
        }
    }

    /**
     * Listens real-time to the latest message in the chat room with each of [contactIds].
     * Only rooms with message history are included. The first emission waits until every
     * room has answered, so the conversation list appears all at once instead of piece by piece.
     */
    fun listenToConversationPreviews(
        currentUserId: String,
        contactIds: Set<String>
    ): Flow<Map<String, ConversationPreview>> = callbackFlow {
        if (currentUserId.isBlank() || contactIds.isEmpty()) {
            trySend(emptyMap())
            awaitClose { }
            return@callbackFlow
        }

        val previews = mutableMapOf<String, ConversationPreview>()
        val answered = mutableSetOf<String>()

        val registrations = contactIds.map { contactId ->
            val chatRoomId = if (currentUserId < contactId) {
                "${currentUserId}_${contactId}"
            } else {
                "${contactId}_${currentUserId}"
            }

            firestore.collection("chat_rooms")
                .document(chatRoomId)
                .collection("messages")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(1)
                .addSnapshotListener { snapshot, error ->
                    val lastDoc = snapshot?.documents?.firstOrNull()
                    if (error != null || lastDoc == null) {
                        previews.remove(contactId)
                    } else {
                        previews[contactId] = ConversationPreview(
                            lastMessage = lastDoc.getString("text") ?: "",
                            lastTimestamp = lastDoc.getLong("timestamp") ?: 0L
                        )
                    }

                    answered.add(contactId)
                    if (answered.size == contactIds.size) {
                        trySend(previews.toMap())
                    }
                }
        }

        awaitClose {
            registrations.forEach { it.remove() }
        }
    }
}
