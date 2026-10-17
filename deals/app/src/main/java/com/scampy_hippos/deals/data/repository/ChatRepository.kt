package com.scampy_hippos.deals.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.scampy_hippos.deals.data.network.MessagePayload
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class ChatRepository {

    private val firestore = FirebaseFirestore.getInstance()

    /**
     * Pushes a text payload up to Firestore inside a specific room sub-collection
     */
    fun sendMessage(chatRoomId: String, senderId: String, messageText: String) {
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
            .addOnFailureListener { e ->
                println("CHAT ERROR: Message failed to send -> ${e.message}")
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
                close(error)
                return@addSnapshotListener
            }

            if (snapshot != null) {
                // Map the entire collection list back into Kotlin data packets
                val messages = snapshot.toObjects(MessagePayload::class.java)
                trySend(messages)
            }
        }

        awaitClose {
            println("CHAT BACKEND: Tearing down message listener channel for $chatRoomId")
            registration.remove()
        }
    }
}
