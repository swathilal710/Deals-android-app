package com.scampy_hippos.deals.data.repository

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.model.ContactStatus

class SocialRepository {
    private val firestore: FirebaseFirestore = Firebase.firestore("scampiehipposdeals")

    fun findUserByUsername(username: String, onResult: (Boolean, Map<String, Any>?, String?) -> Unit) {
        val normalizedInput = username.trim().lowercase()

        // Look up the unique username record first
        firestore.collection("usernames").document(normalizedInput).get()
            .addOnSuccessListener { usernameDoc ->
                if (usernameDoc.exists()) {
                    val targetUid = usernameDoc.getString("uid")

                    if (targetUid != null) {
                        // Extract the full user profile details using the fetched UID link
                        firestore.collection("users").document(targetUid).get()
                            .addOnSuccessListener { userDoc ->
                                if (userDoc.exists() && userDoc.data != null) {
                                    onResult(true, userDoc.data, null)
                                } else {
                                    onResult(false, null, "User profile record was empty.")
                                }
                            }
                            .addOnFailureListener { e ->
                                onResult(false, null, "Profile retrieval failed: ${e.localizedMessage}")
                            }
                    } else {
                        onResult(false, null, "Target record is corrupted or missing a UID index link.")
                    }
                } else {
                    onResult(false, null, "No user discovered with the name '$username'.")
                }
            }
            .addOnFailureListener { e ->
                onResult(false, null, "Database search failed: ${e.localizedMessage}")
            }
    }

    fun sendFriendRequest(senderId: String, receiverId: String, onResult: (Boolean, String?) -> Unit) {
        val batch = firestore.batch()

        // 1. Update sender's outbound request list
        val senderRef = firestore.collection("users").document(senderId)
            .collection("friend_requests").document(receiverId)
        batch.set(senderRef, mapOf("status" to "sent"))

        // 2. Update receiver's inbound request list
        val receiverRef = firestore.collection("users").document(receiverId)
            .collection("friend_requests").document(senderId)
        batch.set(receiverRef, mapOf("status" to "received"))

        // Commit both writes together
        batch.commit()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    fun acceptFriendRequest(currentUserId: String, friendId: String, onResult: (Boolean, String?) -> Unit) {
        if (currentUserId.isBlank() || friendId.isBlank()) {
            onResult(false, "Invalid user session or contact ID.")
            return
        }

        val batch = firestore.batch()

        // References to the old requests
        val myRequestRef = firestore.collection("users").document(currentUserId)
            .collection("friend_requests").document(friendId)
        val theirRequestRef = firestore.collection("users").document(friendId)
            .collection("friend_requests").document(currentUserId)

        // References to the new bi-directional friendship
        val myFriendRef = firestore.collection("users").document(currentUserId)
            .collection("friends").document(friendId)
        val theirFriendRef = firestore.collection("users").document(friendId)
            .collection("friends").document(currentUserId)

        // Delete the request records
        batch.delete(myRequestRef)
        batch.delete(theirRequestRef)

        // Establish the official friendship
        batch.set(myFriendRef, mapOf("status" to "active"))
        batch.set(theirFriendRef, mapOf("status" to "active"))

        // Execute everything atomically
        batch.commit()
            .addOnSuccessListener {
                Log.d("SocialRepository", "Friend request accepted successfully in batch.")
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                Log.e("SocialRepository", "Batch write failed: ${e.message}. Performing direct fallback update...")

                // Fallback: If modifying the other user's collection fails, update the current user's collections
                val fallbackBatch = firestore.batch()
                fallbackBatch.delete(myRequestRef)
                fallbackBatch.set(myFriendRef, mapOf("status" to "active"))

                fallbackBatch.commit()
                    .addOnSuccessListener {
                        Log.d("SocialRepository", "Fallback accept succeeded locally.")
                        onResult(true, null)
                    }
                    .addOnFailureListener { fallbackErr ->
                        Log.e("SocialRepository", "Fallback accept failed: ${fallbackErr.message}")
                        onResult(false, fallbackErr.localizedMessage)
                    }
            }
    }

    fun listenToIncomingRequests(currentUserId: String, onUpdate: (List<String>) -> Unit) {
        firestore.collection("users").document(currentUserId)
            .collection("friend_requests")
            .whereEqualTo("status", "received")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener

                // Extract the Document IDs (which correspond to the sender UIDs)
                val senderIds = snapshot.documents.map { it.id }
                onUpdate(senderIds)
            }
    }

    fun listenToContacts(currentUserId: String, onUpdate: (List<ContactItem>) -> Unit) {
        if (currentUserId.isBlank()) {
            onUpdate(emptyList())
            return
        }

        val friendsRef = firestore.collection("users").document(currentUserId).collection("friends")
        val requestsRef = firestore.collection("users").document(currentUserId).collection("friend_requests")

        var friendsList = listOf<ContactItem>()
        var requestsList = listOf<ContactItem>()

        fun publishCombined() {
            onUpdate((friendsList + requestsList).distinctBy { it.id })
        }

        friendsRef.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener
            val friendIds = snapshot.documents.map { it.id }
            if (friendIds.isEmpty()) {
                friendsList = emptyList()
                publishCombined()
                return@addSnapshotListener
            }

            var count = 0
            val items = mutableListOf<ContactItem>()
            for (friendId in friendIds) {
                firestore.collection("users").document(friendId).get().addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        val username = doc.getString("username") ?: friendId
                        val name = doc.getString("name") ?: ""
                        val initials = if (username.length >= 2) username.take(2).uppercase() else username.uppercase()
                        items.add(
                            ContactItem(
                                id = friendId,
                                username = username,
                                name = name,
                                initials = initials,
                                status = ContactStatus.TRUSTED
                            )
                        )
                    }
                    count++
                    if (count == friendIds.size) {
                        friendsList = items
                        publishCombined()
                    }
                }.addOnFailureListener {
                    count++
                    if (count == friendIds.size) {
                        friendsList = items
                        publishCombined()
                    }
                }
            }
        }

        requestsRef.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener
            val reqDocs = snapshot.documents
            if (reqDocs.isEmpty()) {
                requestsList = emptyList()
                publishCombined()
                return@addSnapshotListener
            }

            var count = 0
            val items = mutableListOf<ContactItem>()
            for (doc in reqDocs) {
                val reqId = doc.id
                val reqStatus = doc.getString("status")
                firestore.collection("users").document(reqId).get().addOnSuccessListener { userDoc ->
                    if (userDoc.exists()) {
                        val username = userDoc.getString("username") ?: reqId
                        val name = userDoc.getString("name") ?: ""
                        val initials = if (username.length >= 2) username.take(2).uppercase() else username.uppercase()
                        val contactStatus = when (reqStatus) {
                            "received" -> ContactStatus.PENDING_RECEIVED
                            "sent" -> ContactStatus.PENDING_SENT
                            else -> ContactStatus.PENDING_RECEIVED
                        }
                        items.add(
                            ContactItem(
                                id = reqId,
                                username = username,
                                name = name,
                                initials = initials,
                                status = contactStatus
                            )
                        )
                    }
                    count++
                    if (count == reqDocs.size) {
                        requestsList = items
                        publishCombined()
                    }
                }.addOnFailureListener {
                    count++
                    if (count == reqDocs.size) {
                        requestsList = items
                        publishCombined()
                    }
                }
            }
        }
    }
}
