package com.scampy_hippos.deals.data.repository

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.scampy_hippos.deals.data.model.SharedNote
import com.scampy_hippos.deals.data.model.UploadedFile
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

/**
 * Notes shared with Trusted Users: shared_notes/{noteId}_{recipientId}
 *   { ownerId, recipientId, noteId, title, content, createdAt }
 * firestore.rules only allows sharing with a contact in the owner's friends list who has the
 * TRUSTED_USER role, and only the owner and that recipient can read it.
 */
class SharedNotesRepository @Inject constructor() {

    companion object {
        private const val COLLECTION = "shared_notes"
        const val MAX_TITLE_LENGTH = 200
        const val MAX_CONTENT_LENGTH = 20_000
    }

    private val firestore: FirebaseFirestore get() = Firebase.firestore("scampiehipposdeals")
    private val sharedNotes get() = firestore.collection(COLLECTION)

    private fun shareId(noteId: String, recipientId: String) = "${noteId}_$recipientId"

    /** Owner side: noteId -> recipients it's currently shared with, for all of my notes. */
    fun listenToMyShares(ownerId: String): Flow<Map<String, Set<String>>> = callbackFlow {
        if (ownerId.isBlank()) {
            trySend(emptyMap())
            awaitClose { }
            return@callbackFlow
        }
        val registration = sharedNotes.whereEqualTo("ownerId", ownerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    Log.w("SharedNotes", "My shares listener failed: ${error?.message}")
                    return@addSnapshotListener
                }
                val byNote = snapshot.documents
                    .mapNotNull { doc ->
                        val noteId = doc.getString("noteId") ?: return@mapNotNull null
                        val recipientId = doc.getString("recipientId") ?: return@mapNotNull null
                        noteId to recipientId
                    }
                    .groupBy({ it.first }, { it.second })
                    .mapValues { it.value.toSet() }
                trySend(byNote)
            }
        awaitClose { registration.remove() }
    }

    /**
     * Shares [note] with [addRecipients] and stops sharing it with [removeRecipients], in one batch.
     * Existing shares are left as they are (not re-sent).
     */
    fun updateNoteSharing(
        ownerId: String,
        note: UploadedFile,
        addRecipients: Set<String>,
        removeRecipients: Set<String>,
        onResult: (Boolean, String?) -> Unit
    ) {
        val content = note.noteContent.orEmpty()
        when {
            ownerId.isBlank() -> return onResult(false, "You must be logged in to share notes.")
            content.length > MAX_CONTENT_LENGTH ->
                return onResult(false, "This note is too long to share (max $MAX_CONTENT_LENGTH characters).")
            addRecipients.isEmpty() && removeRecipients.isEmpty() -> return onResult(true, null)
        }

        val batch = firestore.batch()
        addRecipients.forEach { recipientId ->
            batch.set(
                sharedNotes.document(shareId(note.id, recipientId)),
                mapOf(
                    "ownerId" to ownerId,
                    "recipientId" to recipientId,
                    "noteId" to note.id,
                    "title" to note.name.take(MAX_TITLE_LENGTH),
                    "content" to content,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        removeRecipients.forEach { recipientId ->
            batch.delete(sharedNotes.document(shareId(note.id, recipientId)))
        }

        batch.commit()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    /** Removes every shared copy of a note - used when the owner deletes it. */
    fun unshareNoteEverywhere(ownerId: String, noteId: String) {
        if (ownerId.isBlank() || noteId.isBlank()) return
        sharedNotes.whereEqualTo("ownerId", ownerId).whereEqualTo("noteId", noteId).get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) return@addOnSuccessListener
                val batch = firestore.batch()
                snapshot.documents.forEach { batch.delete(it.reference) }
                batch.commit().addOnFailureListener { e ->
                    Log.w("SharedNotes", "Couldn't remove shared copies: ${e.message}")
                }
            }
    }

    /** Removes every note [ownerId] has shared with [recipientId] - used when the owner removes that contact. */
    fun unshareAllWith(ownerId: String, recipientId: String) {
        if (ownerId.isBlank() || recipientId.isBlank()) return
        sharedNotes.whereEqualTo("ownerId", ownerId).whereEqualTo("recipientId", recipientId).get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) return@addOnSuccessListener
                val batch = firestore.batch()
                snapshot.documents.forEach { batch.delete(it.reference) }
                batch.commit().addOnFailureListener { e ->
                    Log.w("SharedNotes", "Couldn't unshare notes with removed contact: ${e.message}")
                }
            }
    }

    /** Recipient side: notes [ownerId] has shared with me, newest first. */
    fun listenToNotesSharedWithMe(myUid: String, ownerId: String): Flow<List<SharedNote>> = callbackFlow {
        if (myUid.isBlank() || ownerId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        // Must filter on recipientId == me, or the rules reject the query
        val registration = sharedNotes
            .whereEqualTo("recipientId", myUid)
            .whereEqualTo("ownerId", ownerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    Log.w("SharedNotes", "Shared-with-me listener failed: ${error?.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                trySend(
                    snapshot.documents.map { it.toSharedNote() }
                        .sortedByDescending { it.createdAtMillis ?: Long.MAX_VALUE }
                )
            }
        awaitClose { registration.remove() }
    }

    private fun DocumentSnapshot.toSharedNote() = SharedNote(
        id = id,
        ownerId = getString("ownerId").orEmpty(),
        recipientId = getString("recipientId").orEmpty(),
        noteId = getString("noteId").orEmpty(),
        title = getString("title").orEmpty(),
        content = getString("content").orEmpty(),
        // Null while the write is still pending - sorted to the top as "just now"
        createdAtMillis = getTimestamp("createdAt")?.toDate()?.time
    )
}
