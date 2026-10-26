package com.scampy_hippos.deals.data.repository

import javax.inject.Inject
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.scampy_hippos.deals.data.model.ContactInfo
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.model.ContactStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class SocialRepository @Inject constructor() {
    private val firestore: FirebaseFirestore get() = Firebase.firestore("scampiehipposdeals")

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

        // 1. Local references (User B accepting the request)
        val myRequestRef = firestore.collection("users").document(currentUserId)
            .collection("friend_requests").document(friendId)
        val myFriendRef = firestore.collection("users").document(currentUserId)
            .collection("friends").document(friendId)

        // 2. Remote reference (User A who originally sent the request)
        val theirRequestRef = firestore.collection("users").document(friendId)
            .collection("friend_requests").document(currentUserId)

        // Remove B's inbound request and create B's active friend entry
        batch.delete(myRequestRef)
        batch.set(myFriendRef, mapOf("status" to "active"))

        // Update A's request status to "accepted" so A's app learns B accepted in real time
        batch.set(theirRequestRef, mapOf("status" to "accepted"))

        batch.commit()
            .addOnSuccessListener {
                Log.d("SocialRepository", "Friend request accepted and signaling status written for sender.")
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                Log.e("SocialRepository", "Batch accept write failed: ${e.message}. Performing local update fallback...")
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
        if (currentUserId.isBlank()) {
            onUpdate(emptyList())
            return
        }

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

    /**
     * Listens real-time to friends + friend requests, with each contact's profile filled in.
     * Returns a registration so the caller can stop listening.
     */
    fun listenToContacts(currentUserId: String, onUpdate: (List<ContactItem>) -> Unit): ListenerRegistration {
        if (currentUserId.isBlank()) {
            onUpdate(emptyList())
            return ListenerRegistration { }
        }

        val friendsRef = firestore.collection("users").document(currentUserId).collection("friends")
        val requestsRef = firestore.collection("users").document(currentUserId).collection("friend_requests")

        var friendsList = listOf<ContactItem>()
        var requestsList = listOf<ContactItem>()

        fun publishCombined() {
            onUpdate((friendsList + requestsList).distinctBy { it.id })
        }

        val friendsRegistration = friendsRef.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener
            val friendDocs = snapshot.documents
            if (friendDocs.isEmpty()) {
                friendsList = emptyList()
                publishCombined()
                return@addSnapshotListener
            }

            var count = 0
            val items = mutableListOf<ContactItem>()
            for (friendDoc in friendDocs) {
                val friendId = friendDoc.id

                // 1. Read the real-time status flag written by your friend from the friendship document
                val friendSafeStatus = friendDoc.getBoolean("isSafeToStay") ?: true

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
                                status = ContactStatus.TRUSTED,
                                isSafeToStay = friendSafeStatus // 2. Pass it safely into your UI model mapping
                            )
                        )
                    }
                    count++
                    if (count == friendDocs.size) {
                        friendsList = items
                        publishCombined()
                    }
                }.addOnFailureListener {
                    count++
                    if (count == friendDocs.size) {
                        friendsList = items
                        publishCombined()
                    }
                }
            }
        }

        val requestsRegistration = requestsRef.addSnapshotListener { snapshot, error ->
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

                        when (reqStatus) {
                            "accepted" -> {
                                // Target user accepted our request!
                                items.add(
                                    ContactItem(
                                        id = reqId,
                                        username = username,
                                        name = name,
                                        initials = initials,
                                        status = ContactStatus.TRUSTED,
                                        isSafeToStay = true // Pending requests default to true initially
                                    )
                                )
                                // Promote locally to friends and cleanup request
                                firestore.collection("users").document(currentUserId)
                                    .collection("friends").document(reqId)
                                    .set(mapOf("status" to "active", "isSafeToStay" to true))
                                firestore.collection("users").document(currentUserId)
                                    .collection("friend_requests").document(reqId)
                                    .delete()
                            }
                            "received" -> {
                                items.add(
                                    ContactItem(
                                        id = reqId,
                                        username = username,
                                        name = name,
                                        initials = initials,
                                        status = ContactStatus.PENDING_RECEIVED,
                                        isSafeToStay = true
                                    )
                                )
                            }
                            else -> { // "sent"
                                items.add(
                                    ContactItem(
                                        id = reqId,
                                        username = username,
                                        name = name,
                                        initials = initials,
                                        status = ContactStatus.PENDING_SENT,
                                        isSafeToStay = true
                                    )
                                )
                            }
                        }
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

        return ListenerRegistration {
            friendsRegistration.remove()
            requestsRegistration.remove()
        }
    }

    /**
     * Listens real-time to just the IDs of everyone in the contact list (friends + requests).
     * Much faster than [listenToContacts] since it doesn't wait on each contact's profile,
     * so chat previews can start loading in parallel with the profiles.
     */
    fun listenToContactIds(currentUserId: String): Flow<Set<String>> = callbackFlow {
        if (currentUserId.isBlank()) {
            trySend(emptySet())
            awaitClose { }
            return@callbackFlow
        }

        var friendIds: Set<String>? = null
        var requestIds: Set<String>? = null

        // Wait for both collections so the first emission is the complete list
        fun publishCombined() {
            val friends = friendIds ?: return
            val requests = requestIds ?: return
            trySend(friends + requests)
        }

        val userRef = firestore.collection("users").document(currentUserId)

        val friendsRegistration = userRef.collection("friends").addSnapshotListener { snapshot, _ ->
            friendIds = snapshot?.documents?.map { it.id }?.toSet() ?: emptySet()
            publishCombined()
        }
        val requestsRegistration = userRef.collection("friend_requests").addSnapshotListener { snapshot, _ ->
            requestIds = snapshot?.documents?.map { it.id }?.toSet() ?: emptySet()
            publishCombined()
        }

        awaitClose {
            friendsRegistration.remove()
            requestsRegistration.remove()
        }
    }

    /**
     * Saves or updates a personal, private note about a friend.
     * The note document ID matches the friend's UID for clean 1:1 lookups.
     */
    fun saveNoteForFriend(currentUserId: String, friendId: String, noteContent: String, onResult: (Boolean, String?) -> Unit) {
        if (currentUserId.isBlank() || friendId.isBlank()) {
            onResult(false, "Invalid user session or friend ID.")
            return
        }

        val noteData = mapOf(
            "friendId" to friendId,
            "content" to noteContent.trim(),
            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
        )

        firestore.collection("users").document(currentUserId)
            .collection("notes").document(friendId)
            .set(noteData)
            .addOnSuccessListener {
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage)
            }
    }

    /**
     * Fetches a single private note for a specific friend profile view.
     * Returns null if no note has been created yet.
     */
    fun getNoteForFriend(currentUserId: String, friendId: String, onResult: (Boolean, String?, String?) -> Unit) {
        if (currentUserId.isBlank() || friendId.isBlank()) {
            onResult(false, null, "Invalid user session or friend ID.")
            return
        }

        firestore.collection("users").document(currentUserId)
            .collection("notes").document(friendId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val content = doc.getString("content")
                    onResult(true, content, null)
                } else {
                    onResult(true, null, null) // Success, but no note exists yet
                }
            }
            .addOnFailureListener { e ->
                onResult(false, null, e.localizedMessage)
            }
    }

    /**
     * Deletes a private note if a user clears out the text field or removes it.
     */
    fun deleteNoteForFriend(currentUserId: String, friendId: String, onResult: (Boolean, String?) -> Unit) {
        if (currentUserId.isBlank() || friendId.isBlank()) {
            onResult(false, "Invalid user session or friend ID.")
            return
        }

        firestore.collection("users").document(currentUserId)
            .collection("notes").document(friendId)
            .delete()
            .addOnSuccessListener {
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage)
            }
    }
    /**
     * Fetches the private contact card (custom name, phone, notes) for a contact.
     * Lives in the same private doc as the friend note, so "content" is the notes text.
     * Returns an empty ContactInfo if nothing has been saved yet.
     */
    fun getContactInfo(currentUserId: String, friendId: String, onResult: (Boolean, ContactInfo?, String?) -> Unit) {
        if (currentUserId.isBlank() || friendId.isBlank()) {
            onResult(false, null, "Invalid user session or friend ID.")
            return
        }

        firestore.collection("users").document(currentUserId)
            .collection("notes").document(friendId)
            .get()
            .addOnSuccessListener { doc ->
                val info = ContactInfo(
                    name = doc.getString("customName").orEmpty(),
                    phone = doc.getString("phone").orEmpty(),
                    notes = doc.getString("content").orEmpty()
                )
                onResult(true, info, null)
            }
            .addOnFailureListener { e ->
                onResult(false, null, e.localizedMessage)
            }
    }

    /**
     * Saves the private contact card. Merges so any other fields on the note doc are kept.
     */
    fun saveContactInfo(currentUserId: String, friendId: String, info: ContactInfo, onResult: (Boolean, String?) -> Unit) {
        if (currentUserId.isBlank() || friendId.isBlank()) {
            onResult(false, "Invalid user session or friend ID.")
            return
        }

        val data = mapOf(
            "friendId" to friendId,
            "customName" to info.name.trim(),
            "phone" to info.phone.trim(),
            "content" to info.notes.trim(),
            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
        )

        firestore.collection("users").document(currentUserId)
            .collection("notes").document(friendId)
            .set(data, SetOptions.merge())
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    fun updateSafeStatusForFriend(currentUserId: String, friendId: String, isSafe: Boolean, onResult: (Boolean, String?) -> Unit) {
        if (currentUserId.isBlank() || friendId.isBlank()) {
            onResult(false, "Invalid user session or friend ID.")
            return
        }

        // Write directly into the friend's subcollection folder under our ID node
        firestore.collection("users").document(friendId)
            .collection("friends").document(currentUserId)
            .update("isSafeToStay", isSafe)
            .addOnSuccessListener {
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage)
            }
    }
    fun updateMySafeStatusForFriends(currentUserId: String, friendIds: List<String>, isSafe: Boolean, onResult: (Boolean, String?) -> Unit) {
        if (currentUserId.isBlank()) {
            onResult(false, "Invalid user session.")
            return
        }
        if (friendIds.isEmpty()) {
            onResult(true, null) // No friends to update yet, succeed silently
            return
        }

        val batch = firestore.batch()

        // Loop through each friend ID and apply the update to our folder inside their subcollection
        for (friendId in friendIds) {
            val friendRef = firestore.collection("users").document(friendId)
                .collection("friends").document(currentUserId)
            batch.update(friendRef, "isSafeToStay", isSafe)
        }

        batch.commit()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }
}
