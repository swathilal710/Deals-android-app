package com.scampy_hippos.deals.data.repository

import com.google.firebase.firestore.DocumentReference
import com.scampy_hippos.deals.data.model.SafeToStayStatus
import com.scampy_hippos.deals.data.model.SafeToStay
import com.google.firebase.firestore.FieldValue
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

    /**
     * Accepts a request from [friendId]. Writes both people's friends entries in one batch, so the
     * friendship is two-sided straight away (safe to stay and location sharing depend on it).
     * If that's refused (e.g. older rules), falls back to the "accepted" signal, which the
     * requester's app turns into their side of the friendship the next time it loads contacts.
     */
    fun acceptFriendRequest(currentUserId: String, friendId: String, onResult: (Boolean, String?) -> Unit) {
        if (currentUserId.isBlank() || friendId.isBlank()) {
            onResult(false, "Invalid user session or contact ID.")
            return
        }

        val myRequestRef = firestore.collection("users").document(currentUserId)
            .collection("friend_requests").document(friendId)
        val myFriendRef = firestore.collection("users").document(currentUserId)
            .collection("friends").document(friendId)
        val theirRequestRef = firestore.collection("users").document(friendId)
            .collection("friend_requests").document(currentUserId)
        val theirFriendRef = firestore.collection("users").document(friendId)
            .collection("friends").document(currentUserId)

        val bothSides = firestore.batch().apply {
            delete(myRequestRef)
            set(myFriendRef, mapOf("status" to "active"))
            set(theirFriendRef, mapOf("status" to "active"))
            delete(theirRequestRef)
        }

        bothSides.commit()
            .addOnSuccessListener {
                Log.d("SocialRepository", "Friend request accepted on both sides.")
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                Log.w("SocialRepository", "Two-sided accept refused: ${e.message}. Falling back to accepted signal...")
                acceptWithSignal(myRequestRef, myFriendRef, theirRequestRef, onResult)
            }
    }

    // Older flow: my side now, their side when their app sees status "accepted"
    private fun acceptWithSignal(
        myRequestRef: DocumentReference,
        myFriendRef: DocumentReference,
        theirRequestRef: DocumentReference,
        onResult: (Boolean, String?) -> Unit
    ) {
        val batch = firestore.batch().apply {
            delete(myRequestRef)
            set(myFriendRef, mapOf("status" to "active"))
            set(theirRequestRef, mapOf("status" to "accepted"))
        }

        batch.commit()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e ->
                Log.e("SocialRepository", "Accept with signal failed: ${e.message}. Performing local update fallback...")
                firestore.batch().apply {
                    delete(myRequestRef)
                    set(myFriendRef, mapOf("status" to "active"))
                }.commit()
                    .addOnSuccessListener { onResult(true, null) }
                    .addOnFailureListener { fallbackErr ->
                        Log.e("SocialRepository", "Fallback accept failed: ${fallbackErr.message}")
                        onResult(false, fallbackErr.localizedMessage)
                    }
            }
    }

    /**
     * Declines a request [otherId] sent me, or withdraws one I sent them. Clears both people's
     * side of the request so it disappears for both.
     */
    fun deleteFriendRequest(currentUserId: String, otherId: String, onResult: (Boolean, String?) -> Unit) {
        if (currentUserId.isBlank() || otherId.isBlank()) {
            onResult(false, "Invalid user session or contact ID.")
            return
        }

        firestore.batch().apply {
            delete(requestRef(currentUserId, otherId))
            delete(requestRef(otherId, currentUserId))
        }.commit()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    /**
     * Ends the friendship with [friendId] on both sides: neither person can see the other's location
     * or safe to stay status, or message them, afterwards. Chat history is kept. Also clears any
     * leftover request entries so the friendship can't be restored automatically.
     * If removing their side is refused (e.g. older rules), still removes mine - that alone stops
     * them seeing my location and messaging me.
     */
    fun removeFriend(currentUserId: String, friendId: String, onResult: (Boolean, String?) -> Unit) {
        if (currentUserId.isBlank() || friendId.isBlank()) {
            onResult(false, "Invalid user session or contact ID.")
            return
        }

        val myFriendRef = friendRef(currentUserId, friendId)
        val myRequestRef = requestRef(currentUserId, friendId)

        firestore.batch().apply {
            delete(myFriendRef)
            delete(friendRef(friendId, currentUserId))
            delete(myRequestRef)
            delete(requestRef(friendId, currentUserId))
            // Neither can see the other's location any more, even if they're added back later
            delete(locationViewerRef(currentUserId, friendId))
            delete(locationViewerRef(friendId, currentUserId))
        }.commit()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e ->
                Log.w("SocialRepository", "Two-sided remove refused: ${e.message}. Removing my side only...")
                firestore.batch().apply {
                    delete(myFriendRef)
                    delete(myRequestRef)
                    delete(locationViewerRef(currentUserId, friendId))
                }.commit()
                    .addOnSuccessListener { onResult(true, null) }
                    .addOnFailureListener { fallbackErr -> onResult(false, fallbackErr.localizedMessage) }
            }
    }

    private fun requestRef(ownerId: String, otherId: String) =
        firestore.collection("users").document(ownerId).collection("friend_requests").document(otherId)

    private fun friendRef(ownerId: String, friendId: String) =
        firestore.collection("users").document(ownerId).collection("friends").document(friendId)

    private fun locationViewerRef(ownerId: String, viewerId: String) =
        firestore.collection("users").document(ownerId).collection("location_viewers").document(viewerId)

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

                firestore.collection("users").document(friendId).get().addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        val username = doc.getString("username") ?: friendId
                        val name = doc.getString("name") ?: ""
                        val initials = if (username.length >= 2) username.take(2).uppercase() else username.uppercase()
                        val role = doc.getString("role")
                            ?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }
                            ?: UserRole.USER

                        items.add(
                            ContactItem(
                                id = friendId,
                                username = username,
                                name = name,
                                initials = initials,
                                status = ContactStatus.TRUSTED,
                                role = role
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
                                        status = ContactStatus.TRUSTED
                                    )
                                )
                                // Promote locally to friends and cleanup request
                                firestore.collection("users").document(currentUserId)
                                    .collection("friends").document(reqId)
                                    .set(mapOf("status" to "active"))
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
                                        status = ContactStatus.PENDING_RECEIVED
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
                                        status = ContactStatus.PENDING_SENT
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

    // ---------------------------------------------------------------------------------------------
    // Safe to stay status: safety_status/{uid} = { safeToStay: Boolean, updatedAt }
    // Readable by the owner and the people in the owner's friends list (see firestore.rules).
    // No document = the user hasn't set one.
    // ---------------------------------------------------------------------------------------------

    /** Real-time "safe to stay" status for [userId]. Anything unreadable counts as not set. */
    fun listenToSafeToStay(userId: String): Flow<SafeToStay> = callbackFlow {
        if (userId.isBlank()) {
            trySend(SafeToStay())
            awaitClose { }
            return@callbackFlow
        }

        val registration = firestore.collection("safety_status").document(userId)
            .addSnapshotListener { doc, error ->
                if (error != null) {
                    // e.g. permission denied once they've removed you as a contact
                    Log.w("SocialRepository", "Safe to stay listener failed: ${error.message}")
                    trySend(SafeToStay())
                    return@addSnapshotListener
                }
                val status = when (doc?.getBoolean("safeToStay")) {
                    true -> SafeToStayStatus.SAFE
                    false -> SafeToStayStatus.NOT_SAFE
                    null -> SafeToStayStatus.NOT_SET
                }
                trySend(
                    SafeToStay(
                        status = status,
                        updatedAtMillis = if (status == SafeToStayStatus.NOT_SET) null
                            else doc?.getTimestamp("updatedAt")?.toDate()?.time
                    )
                )
            }

        awaitClose { registration.remove() }
    }

    /** Sets the signed-in user's own status. [isSafe] = null clears it back to "not set". */
    fun setMySafeToStay(currentUserId: String, isSafe: Boolean?, onResult: (Boolean, String?) -> Unit) {
        if (currentUserId.isBlank()) {
            onResult(false, "Invalid user session.")
            return
        }
        val ref = firestore.collection("safety_status").document(currentUserId)
        val task = if (isSafe == null) {
            ref.delete()
        } else {
            ref.set(mapOf("safeToStay" to isSafe, "updatedAt" to FieldValue.serverTimestamp()))
        }
        task.addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }
}
