package com.scampy_hippos.deals.data.repository

import javax.inject.Inject
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.scampy_hippos.deals.data.model.CheckInRequest

class CheckInRepository @Inject constructor() {

    private val db get() = Firebase.firestore("scampiehipposdeals")
    private val checkInsCollection get() = db.collection("check_ins")

    /**
     * Creates a new check-in request in Firestore.
     * Automatically generates a unique document ID.
     */
    fun createCheckInRequest(
        requesterId: String,
        responderId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        // Generate a document reference first to get its unique ID
        val docRef = checkInsCollection.document()

        val request = CheckInRequest(
            id = docRef.id,
            requesterId = requesterId,
            responderId = responderId,
            status = "pending"
            // timestamp is handled automatically by Firestore via @ServerTimestamp in the model
        )

        docRef.set(request)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }

    /**
     * Updates the status of a check-in (e.g., when a peer responds and clicks "I'm Safe").
     */
    fun updateCheckInStatus(
        requestId: String,
        newStatus: String, // "completed" or "expired"
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        checkInsCollection.document(requestId)
            .update("status", newStatus)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }

    /**
     * Listens in real-time for any pending check-ins where the current user is the responder.
     * This allows the app to show an immediate pop-up alert to the peer.
     */
    fun listenForIncomingRequests(
        responderId: String,
        onUpdate: (List<CheckInRequest>) -> Unit
    ) {
        if (responderId.isBlank()) {
            onUpdate(emptyList())
            return
        }

        checkInsCollection
            .whereEqualTo("responderId", responderId)
            .whereEqualTo("status", "pending")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener

                // Automatically converts Firestore documents into Kotlin CheckInRequest objects
                val requests = snapshot.toObjects(CheckInRequest::class.java)
                onUpdate(requests)
            }
    }
}
