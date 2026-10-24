package com.scampy_hippos.deals.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.scampy_hippos.deals.data.model.ActiveConversation
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.network.MessagePayload
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class ChatRepository {

    private val firestore: FirebaseFirestore = try {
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
     */
    fun listenToChatRoom(chatRoomId: String): Flow<List<MessagePayload>> = callbackFlow {
        val collectionRef = firestore.collection("chat_rooms")
            .document(chatRoomId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)

        val registration = collectionRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                println("CHAT BACKEND ERROR: Listener failed -> ${error.message}")
                close()
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val messages = snapshot.toObjects(MessagePayload::class.java)
                trySend(messages)
            }
        }

        awaitClose {
            println("CHAT BACKEND: Tearing down message listener channel for $chatRoomId")
            registration.remove()
        }
    }

    /**
     * Allows a User or Trusted User to send an anonymous message directly to Support Staff.
     * The message sender identity is masked as "ANONYMOUS" and the [isAnonymous] flag is set to true.
     */
    fun sendAnonymousSupportMessage(
        messageText: String,
        onResult: ((Boolean, String?) -> Unit)? = null
    ) {
        if (messageText.isBlank()) {
            onResult?.invoke(false, "Message content cannot be empty.")
            return
        }

        val supportMessage = MessagePayload(
            senderId = "ANONYMOUS",
            text = messageText.trim(),
            timestamp = System.currentTimeMillis(),
            isAnonymous = true,
            recipientRole = "SUPPORT"
        )

        firestore.collection("support_messages")
            .document(supportMessage.messageId)
            .set(supportMessage)
            .addOnSuccessListener {
                println("SUPPORT CHAT: Anonymous support message successfully routed!")
                onResult?.invoke(true, null)
            }
            .addOnFailureListener { e ->
                println("SUPPORT CHAT ERROR: Failed to send anonymous message -> ${e.message}")
                onResult?.invoke(false, e.localizedMessage)
            }
    }

    /**
     * Listens in real time to anonymous support messages sent to support staff.
     */
    fun listenToSupportMessages(): Flow<List<MessagePayload>> = callbackFlow {
        val collectionRef = firestore.collection("support_messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)

        val registration = collectionRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                println("SUPPORT CHAT ERROR: Listener failed -> ${error.message}")
                close()
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val messages = snapshot.toObjects(MessagePayload::class.java)
                trySend(messages)
            }
        }

        awaitClose {
            println("SUPPORT CHAT: Tearing down support message listener channel")
            registration.remove()
        }
    }

    /**
     * Listens real-time across a user's contacts to find only those rooms that contain message history.
     */
    fun listenToActiveConversations(
        currentUserId: String,
        contacts: List<ContactItem>
    ): Flow<List<ActiveConversation>> = callbackFlow {
        if (currentUserId.isBlank() || contacts.isEmpty()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }

        val activeMap = mutableMapOf<String, ActiveConversation>()
        val registrations = mutableListOf<ListenerRegistration>()

        fun publishUpdate() {
            val sortedList = activeMap.values.sortedByDescending { it.lastTimestamp }
            trySend(sortedList)
        }

        for (contact in contacts) {
            val chatRoomId = if (currentUserId < contact.id) {
                "${currentUserId}_${contact.id}"
            } else {
                "${contact.id}_${currentUserId}"
            }

            val reg = firestore.collection("chat_rooms")
                .document(chatRoomId)
                .collection("messages")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(1)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null || snapshot.isEmpty) {
                        activeMap.remove(contact.id)
                        publishUpdate()
                        return@addSnapshotListener
                    }

                    val lastDoc = snapshot.documents.firstOrNull()
                    val text = lastDoc?.getString("text") ?: ""
                    val timestamp = lastDoc?.getLong("timestamp") ?: 0L

                    activeMap[contact.id] = ActiveConversation(
                        contact = contact,
                        lastMessage = text,
                        lastTimestamp = timestamp
                    )
                    publishUpdate()
                }

            registrations.add(reg)
        }

        awaitClose {
            registrations.forEach { it.remove() }
        }
    }
}
