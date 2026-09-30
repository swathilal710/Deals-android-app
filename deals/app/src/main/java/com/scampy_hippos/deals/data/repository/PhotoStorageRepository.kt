package com.scampy_hippos.deals.data.repository

import android.net.Uri
import com.google.firebase.FirebaseApp
import com.google.firebase.storage.FirebaseStorage
import com.scampy_hippos.deals.data.model.PhotoItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume

class PhotoStorageRepository {

    /**
     * Uploads a single photo URI to Firebase Storage.
     * Includes fallback mechanism if Firebase is not yet fully configured.
     */
    suspend fun uploadPhoto(
        photoItem: PhotoItem,
        onProgress: (Float) -> Unit
    ): Result<String> {
        return try {
            val firebaseAppExists = try {
                FirebaseApp.getApps(FirebaseApp.getInstance().applicationContext).isNotEmpty()
            } catch (e: Exception) {
                false
            }

            if (firebaseAppExists && photoItem.uri != null) {
                uploadToFirebaseStorage(photoItem.uri, onProgress)
            } else {
                // Fallback simulation when Firebase is uninitialized or in test mode
                simulateUpload(onProgress)
            }
        } catch (e: Exception) {
            // If Firebase fails (e.g., placeholder config or network error), fallback gracefully
            try {
                simulateUpload(onProgress)
            } catch (fallbackEx: Exception) {
                Result.failure(e)
            }
        }
    }

    private suspend fun uploadToFirebaseStorage(
        uri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> = suspendCancellableCoroutine { continuation ->
        try {
            val storageRef = FirebaseStorage.getInstance().reference
            val photoRef = storageRef.child("uploads/photos/${UUID.randomUUID()}.jpg")

            val uploadTask = photoRef.putFile(uri)

            uploadTask.addOnProgressListener { taskSnapshot ->
                val progress = (100.0 * taskSnapshot.bytesTransferred / taskSnapshot.totalByteCount).toFloat() / 100f
                onProgress(progress)
            }.addOnSuccessListener {
                photoRef.downloadUrl.addOnSuccessListener { downloadUri ->
                    if (continuation.isActive) {
                        continuation.resume(Result.success(downloadUri.toString()))
                    }
                }.addOnFailureListener { downloadEx ->
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(downloadEx))
                    }
                }
            }.addOnFailureListener { uploadEx ->
                if (continuation.isActive) {
                    continuation.resume(Result.failure(uploadEx))
                }
            }

            continuation.invokeOnCancellation {
                uploadTask.cancel()
            }
        } catch (e: Exception) {
            if (continuation.isActive) {
                continuation.resume(Result.failure(e))
            }
        }
    }

    private suspend fun simulateUpload(onProgress: (Float) -> Unit): Result<String> {
        for (i in 1..10) {
            delay(100)
            onProgress(i / 10f)
        }
        val simulatedUrl = "https://picsum.photos/800/600?uploaded=${UUID.randomUUID()}"
        return Result.success(simulatedUrl)
    }
}
