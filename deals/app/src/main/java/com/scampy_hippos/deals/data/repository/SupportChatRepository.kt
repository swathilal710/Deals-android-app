package com.scampy_hippos.deals.data.repository

import javax.inject.Inject
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.scampy_hippos.deals.data.model.SupportConversation
import com.scampy_hippos.deals.data.model.SupportConversationStatus
import com.scampy_hippos.deals.data.network.MessagePayload
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Firestore layout:
 *  support_conversations/{id}                  -> SupportConversation (no requester uid stored)
 *  support_conversations/{id}/messages/{msgId} -> MessagePayload
 *  support_staff/{staffUid}                    -> { available, openConversationCount } used for delegation
 *  users/{requesterUid}/support_conversations/{id} -> private ownership link, only readable by the requester
 */
class SupportChatRepository @Inject constructor() {

    companion object {
        const val ANONYMOUS_SENDER_ID = "ANONYMOUS"
        private const val CONVERSATIONS = "support_conversations"
        private const val MESSAGES = "messages"
        private const val STAFF = "support_staff"
        private const val OWNER_LINKS = "support_conversations"
    }

    private val firestore: FirebaseFirestore get() = try {
        Firebase.firestore("scampiehipposdeals")
    } catch (_: Exception) {
        FirebaseFirestore.getInstance()
    }

    private val conversations get() = firestore.collection(CONVERSATIONS)
    private val staff get() = firestore.collection(STAFF)

    private fun ownerLinks(requesterUid: String) =
        firestore.collection("users").document(requesterUid).collection(OWNER_LINKS)

    // ---------------------------------------------------------------------------------------------
    // Requester side (User / Trusted User)
    // ---------------------------------------------------------------------------------------------

    /**
     * Opens a new anonymous conversation and automatically delegates it to the available
     * support staff member with the fewest open conversations. If nobody is available,
     * it lands in the unassigned queue for staff to claim.
     * [onResult] receives (success, conversationId, errorMessage).
     */
    fun startConversation(
        requesterUid: String,
        firstMessage: String,
        onResult: (Boolean, String?, String?) -> Unit
    ) {
        val text = firstMessage.trim()
        if (requesterUid.isBlank()) {
            onResult(false, null, "You must be logged in to contact support.")
            return
        }
        if (text.isBlank()) {
            onResult(false, null, "Message content cannot be empty.")
            return
        }

        staff.whereEqualTo("available", true).get()
            .addOnSuccessListener { snapshot ->
                val leastBusy = snapshot.documents.minByOrNull { it.getLong("openConversationCount") ?: 0L }
                createConversation(requesterUid, text, leastBusy?.id, onResult)
            }
            .addOnFailureListener { e ->
                // Still let the question through; staff can pick it up from the queue
                println("SUPPORT CHAT ERROR: Staff lookup failed -> ${e.message}")
                createConversation(requesterUid, text, null, onResult)
            }
    }

    private fun createConversation(
        requesterUid: String,
        text: String,
        candidateStaffId: String?,
        onResult: (Boolean, String?, String?) -> Unit
    ) {
        val conversationRef = conversations.document()
        val now = System.currentTimeMillis()
        val message = MessagePayload(
            senderId = ANONYMOUS_SENDER_ID,
            text = text,
            timestamp = now,
            isAnonymous = true,
            recipientRole = UserRole.SUPPORT.name
        )

        firestore.runTransaction { tx ->
            // Re-check availability inside the transaction in case they went offline since the lookup
            val staffRef = candidateStaffId
                ?.let { staff.document(it) }
                ?.takeIf { tx.get(it).getBoolean("available") == true }

            val conversation = SupportConversation(
                id = conversationRef.id,
                anonymousAlias = "Anonymous #${(1000..9999).random()}",
                assignedStaffId = staffRef?.id,
                status = if (staffRef != null) SupportConversationStatus.OPEN else SupportConversationStatus.UNASSIGNED,
                createdAt = now,
                lastMessage = text,
                lastTimestamp = now
            )

            tx.set(conversationRef, conversation)
            tx.set(conversationRef.collection(MESSAGES).document(message.messageId), message)
            // conversationId lets the server find who to push staff replies to (see functions/index.js)
            tx.set(
                ownerLinks(requesterUid).document(conversationRef.id),
                mapOf("createdAt" to now, "conversationId" to conversationRef.id)
            )
            staffRef?.let { tx.update(it, "openConversationCount", FieldValue.increment(1)) }

            staffRef?.id
        }
            .addOnSuccessListener {
                onResult(true, conversationRef.id, null)
            }
            .addOnFailureListener { e ->
                println("SUPPORT CHAT ERROR: Failed to open conversation -> ${e.message}")
                onResult(false, null, e.localizedMessage)
            }
    }

    /**
     * Listens real-time to every support conversation the requester has opened.
     * Follows their private ownership links, then watches each conversation document.
     */
    fun listenToMyConversations(requesterUid: String): Flow<List<SupportConversation>> = callbackFlow {
        val found = mutableMapOf<String, SupportConversation>()
        val docListeners = mutableMapOf<String, ListenerRegistration>()

        fun publishUpdate() {
            trySend(found.values.sortedByDescending { it.lastTimestamp })
        }

        val linksRegistration = ownerLinks(requesterUid).addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) {
                println("SUPPORT CHAT ERROR: Conversation link listener failed -> ${error?.message}")
                close()
                return@addSnapshotListener
            }

            val ids = snapshot.documents.map { it.id }.toSet()

            (docListeners.keys - ids).forEach { id ->
                docListeners.remove(id)?.remove()
                found.remove(id)
            }
            (ids - docListeners.keys).forEach { id ->
                docListeners[id] = conversations.document(id).addSnapshotListener { doc, _ ->
                    doc?.toObject(SupportConversation::class.java)?.let {
                        found[id] = it
                        publishUpdate()
                    }
                }
            }

            if (ids.isEmpty()) publishUpdate()
        }

        awaitClose {
            linksRegistration.remove()
            docListeners.values.forEach { it.remove() }
        }
    }

    fun sendRequesterMessage(
        conversationId: String,
        messageText: String,
        onResult: ((Boolean, String?) -> Unit)? = null
    ) {
        val payload = MessagePayload(
            senderId = ANONYMOUS_SENDER_ID,
            text = messageText.trim(),
            isAnonymous = true,
            recipientRole = UserRole.SUPPORT.name
        )

        // The assigned staff member is pushed a notification server-side, without the sender's identity
        postMessage(conversationId, payload) { success, error -> onResult?.invoke(success, error) }
    }

    // ---------------------------------------------------------------------------------------------
    // Support staff side
    // ---------------------------------------------------------------------------------------------

    /**
     * Adds/removes a support staff member from the automatic delegation pool.
     */
    fun setStaffAvailability(
        staffUid: String,
        available: Boolean,
        onResult: ((Boolean, String?) -> Unit)? = null
    ) {
        // increment(0) creates the counter at 0 for new staff without resetting existing staff
        val data = mapOf(
            "available" to available,
            "openConversationCount" to FieldValue.increment(0)
        )

        staff.document(staffUid).set(data, SetOptions.merge())
            .addOnSuccessListener { onResult?.invoke(true, null) }
            .addOnFailureListener { e -> onResult?.invoke(false, e.localizedMessage) }
    }

    fun listenToAssignedConversations(staffUid: String): Flow<List<SupportConversation>> =
        listenToConversationQuery(conversations.whereEqualTo("assignedStaffId", staffUid))

    fun listenToUnassignedConversations(): Flow<List<SupportConversation>> =
        listenToConversationQuery(
            conversations.whereEqualTo("status", SupportConversationStatus.UNASSIGNED.name)
        )

    /**
     * Lets a staff member pick up a conversation from the unassigned queue.
     * Fails gracefully if another staff member claimed it first.
     */
    fun claimConversation(
        conversationId: String,
        staffUid: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val conversationRef = conversations.document(conversationId)

        firestore.runTransaction { tx ->
            val snapshot = tx.get(conversationRef)
            if (snapshot.getString("status") != SupportConversationStatus.UNASSIGNED.name) {
                return@runTransaction false
            }

            tx.update(
                conversationRef, mapOf(
                    "assignedStaffId" to staffUid,
                    "status" to SupportConversationStatus.OPEN.name
                )
            )
            tx.set(
                staff.document(staffUid),
                mapOf("openConversationCount" to FieldValue.increment(1)),
                SetOptions.merge()
            )
            true
        }
            .addOnSuccessListener { claimed ->
                onResult(claimed, if (claimed) null else "This conversation was already picked up.")
            }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    fun closeConversation(conversationId: String, onResult: ((Boolean, String?) -> Unit)? = null) {
        val conversationRef = conversations.document(conversationId)

        firestore.runTransaction { tx ->
            val snapshot = tx.get(conversationRef)
            if (snapshot.getString("status") == SupportConversationStatus.CLOSED.name) {
                return@runTransaction false
            }

            tx.update(conversationRef, "status", SupportConversationStatus.CLOSED.name)
            // Free up a slot for the assigned staff member so delegation stays balanced
            snapshot.getString("assignedStaffId")?.let {
                tx.update(staff.document(it), "openConversationCount", FieldValue.increment(-1))
            }
            true
        }
            .addOnSuccessListener { onResult?.invoke(true, null) }
            .addOnFailureListener { e -> onResult?.invoke(false, e.localizedMessage) }
    }

    fun sendStaffMessage(
        conversationId: String,
        staffUid: String,
        messageText: String,
        onResult: ((Boolean, String?) -> Unit)? = null
    ) {
        val payload = MessagePayload(senderId = staffUid, text = messageText.trim())
        postMessage(conversationId, payload) { success, error -> onResult?.invoke(success, error) }
    }

    // ---------------------------------------------------------------------------------------------
    // Shared
    // ---------------------------------------------------------------------------------------------

    /**
     * Listens real-time to a conversation's messages, oldest first.
     */
    fun listenToMessages(conversationId: String): Flow<List<MessagePayload>> = callbackFlow {
        val registration = conversations.document(conversationId)
            .collection(MESSAGES)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    println("SUPPORT CHAT ERROR: Message listener failed -> ${error.message}")
                    close()
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    trySend(snapshot.toObjects(MessagePayload::class.java))
                }
            }

        awaitClose { registration.remove() }
    }

    private fun postMessage(
        conversationId: String,
        payload: MessagePayload,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (payload.text.isBlank()) {
            onResult(false, "Message content cannot be empty.")
            return
        }

        val conversationRef = conversations.document(conversationId)
        val batch = firestore.batch()
        batch.set(conversationRef.collection(MESSAGES).document(payload.messageId), payload)
        batch.update(
            conversationRef, mapOf(
                "lastMessage" to payload.text,
                "lastTimestamp" to payload.timestamp
            )
        )

        batch.commit()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e ->
                println("SUPPORT CHAT ERROR: Message failed to send -> ${e.message}")
                onResult(false, e.localizedMessage)
            }
    }

    private fun listenToConversationQuery(query: Query): Flow<List<SupportConversation>> = callbackFlow {
        // Sorted client-side so these queries don't need a composite Firestore index
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                println("SUPPORT CHAT ERROR: Conversation listener failed -> ${error.message}")
                close()
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val list = snapshot.toObjects(SupportConversation::class.java)
                trySend(list.sortedByDescending { it.lastTimestamp })
            }
        }

        awaitClose { registration.remove() }
    }
}
