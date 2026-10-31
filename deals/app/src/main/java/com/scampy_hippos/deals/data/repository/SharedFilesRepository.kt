package com.scampy_hippos.deals.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.scampy_hippos.deals.data.model.DocumentType
import com.scampy_hippos.deals.data.model.FileCategory
import com.scampy_hippos.deals.data.model.SharedFile
import com.scampy_hippos.deals.data.model.UploadedFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Documents/photos shared with Trusted Users.
 *  Firestore: shared_files/{fileId}_{recipientId} -> SharedFile fields (firestore.rules checks the
 *             recipient is a friend with the TRUSTED_USER role)
 *  Storage:   shared/{ownerId}/{recipientId}/{shareId}/{name} -> a private copy per recipient
 *             (storage.rules: only the owner and that recipient can read it)
 * Recipients download into cacheDir/shared_downloads, which is wiped at logout.
 */
class SharedFilesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        private const val COLLECTION = "shared_files"
        private const val DOWNLOADS_DIR = "shared_downloads"
        const val MAX_FILE_BYTES = 15L * 1024 * 1024   // keep in sync with storage.rules

        /** Deletes every downloaded shared file on this phone. Called at logout. */
        fun clearDownloads(context: Context) {
            File(context.cacheDir, DOWNLOADS_DIR).deleteRecursively()
        }
    }

    private val firestore: FirebaseFirestore get() = Firebase.firestore("scampiehipposdeals")
    private val sharedFiles get() = firestore.collection(COLLECTION)
    private val storage: FirebaseStorage get() = FirebaseStorage.getInstance()

    private fun shareId(fileId: String, recipientId: String) = "${fileId}_$recipientId"

    /** Owner side: fileId -> recipients it's currently shared with. */
    fun listenToMyShares(ownerId: String): Flow<Map<String, Set<String>>> = callbackFlow {
        if (ownerId.isBlank()) {
            trySend(emptyMap())
            awaitClose { }
            return@callbackFlow
        }
        val registration = sharedFiles.whereEqualTo("ownerId", ownerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    Log.w("SharedFiles", "My shares listener failed: ${error?.message}")
                    return@addSnapshotListener
                }
                trySend(
                    snapshot.documents
                        .mapNotNull { doc ->
                            val fileId = doc.getString("fileId") ?: return@mapNotNull null
                            val recipientId = doc.getString("recipientId") ?: return@mapNotNull null
                            fileId to recipientId
                        }
                        .groupBy({ it.first }, { it.second })
                        .mapValues { it.value.toSet() }
                )
            }
        awaitClose { registration.remove() }
    }

    /**
     * Uploads a private copy for each of [addRecipients] and removes the copies for [removeRecipients].
     * Each new share uploads the file first, then writes its record (the record is what the recipient sees).
     */
    suspend fun updateFileSharing(
        ownerId: String,
        file: UploadedFile,
        addRecipients: Set<String>,
        removeRecipients: Set<String>
    ): Result<Unit> = runCatching {
        require(ownerId.isNotBlank()) { "You must be logged in to share files." }

        if (addRecipients.isNotEmpty()) {
            val localFile = localFileFor(file)
                ?: throw IllegalStateException("This file isn't saved on this phone, so it can't be shared.")
            require(localFile.length() <= MAX_FILE_BYTES) {
                "This file is too large to share (max ${MAX_FILE_BYTES / (1024 * 1024)} MB)."
            }

            val safeName = file.name.replace("[^a-zA-Z0-9._-]".toRegex(), "_").ifBlank { "file" }
            for (recipientId in addRecipients) {
                val id = shareId(file.id, recipientId)
                val storagePath = "shared/$ownerId/$recipientId/$id/$safeName"
                val ref = storage.reference.child(storagePath)

                ref.putFile(Uri.fromFile(localFile)).await()
                try {
                    sharedFiles.document(id).set(
                        mapOf(
                            "ownerId" to ownerId,
                            "recipientId" to recipientId,
                            "fileId" to file.id,
                            "name" to file.name.take(200),
                            "category" to file.category.name,
                            "documentType" to file.documentType.name,
                            "formattedSize" to file.formattedSize.take(30),
                            "storagePath" to storagePath,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: Exception) {
                    ref.deleteQuietly()   // don't leave an orphaned copy behind
                    throw e
                }
            }
        }

        for (recipientId in removeRecipients) {
            removeShare(sharedFiles.document(shareId(file.id, recipientId)).get().await())
        }
    }

    /** Removes every shared copy of a file - used when the owner deletes it. */
    suspend fun unshareFileEverywhere(ownerId: String, fileId: String) {
        if (ownerId.isBlank() || fileId.isBlank()) return
        runCatching {
            sharedFiles.whereEqualTo("ownerId", ownerId).whereEqualTo("fileId", fileId).get().await()
                .documents.forEach { removeShare(it) }
        }.onFailure { Log.w("SharedFiles", "Couldn't remove shared copies: ${it.message}") }
    }

    /** Removes every file [ownerId] has shared with [recipientId] - used when the owner removes that contact. */
    suspend fun unshareAllWith(ownerId: String, recipientId: String) {
        if (ownerId.isBlank() || recipientId.isBlank()) return
        runCatching {
            sharedFiles.whereEqualTo("ownerId", ownerId).whereEqualTo("recipientId", recipientId).get().await()
                .documents.forEach { removeShare(it) }
        }.onFailure { Log.w("SharedFiles", "Couldn't unshare files with removed contact: ${it.message}") }
    }

    private suspend fun removeShare(doc: DocumentSnapshot) {
        if (!doc.exists()) return
        doc.getString("storagePath")?.let { storage.reference.child(it).deleteQuietly() }
        doc.reference.delete().await()
    }

    /** Recipient side: files [ownerId] has shared with me, newest first. */
    fun listenToFilesSharedWithMe(myUid: String, ownerId: String): Flow<List<SharedFile>> = callbackFlow {
        if (myUid.isBlank() || ownerId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        // Must filter on recipientId == me, or the rules reject the query
        val registration = sharedFiles
            .whereEqualTo("recipientId", myUid)
            .whereEqualTo("ownerId", ownerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    Log.w("SharedFiles", "Shared-with-me listener failed: ${error?.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                trySend(
                    snapshot.documents.map { it.toSharedFile() }
                        .sortedByDescending { it.createdAtMillis ?: Long.MAX_VALUE }
                )
            }
        awaitClose { registration.remove() }
    }

    /**
     * Downloads a shared file into the app's cache (reused if already downloaded) and returns it
     * as an UploadedFile so the normal in-app preview can show it.
     */
    suspend fun download(sharedFile: SharedFile): Result<UploadedFile> = runCatching {
        val dir = File(File(context.cacheDir, DOWNLOADS_DIR), sharedFile.id).apply { mkdirs() }
        val target = File(dir, sharedFile.storagePath.substringAfterLast('/').ifBlank { "file" })
        if (!target.exists() || target.length() == 0L) {
            storage.reference.child(sharedFile.storagePath).getFile(target).await()
        }
        UploadedFile(
            id = sharedFile.id,
            name = sharedFile.name,
            downloadUrl = "",
            localUriString = Uri.fromFile(target).toString(),
            category = sharedFile.category,
            documentType = sharedFile.documentType,
            formattedSize = sharedFile.formattedSize,
            timestamp = sharedFile.createdAtMillis ?: System.currentTimeMillis()
        )
    }

    private fun localFileFor(file: UploadedFile): File? {
        val uri = file.localUriString?.let(Uri::parse) ?: return null
        if (uri.scheme != "file") return null
        return uri.path?.let(::File)?.takeIf { it.exists() }
    }

    private fun DocumentSnapshot.toSharedFile() = SharedFile(
        id = id,
        ownerId = getString("ownerId").orEmpty(),
        recipientId = getString("recipientId").orEmpty(),
        fileId = getString("fileId").orEmpty(),
        name = getString("name").orEmpty(),
        category = getString("category")
            ?.let { runCatching { FileCategory.valueOf(it) }.getOrNull() } ?: FileCategory.DOCUMENT,
        documentType = getString("documentType")
            ?.let { runCatching { DocumentType.valueOf(it) }.getOrNull() } ?: DocumentType.OTHER,
        formattedSize = getString("formattedSize").orEmpty(),
        storagePath = getString("storagePath").orEmpty(),
        createdAtMillis = getTimestamp("createdAt")?.toDate()?.time
    )

    private suspend fun com.google.firebase.storage.StorageReference.deleteQuietly() {
        try {
            delete().await()
        } catch (e: StorageException) {
            if (e.errorCode != StorageException.ERROR_OBJECT_NOT_FOUND) {
                Log.w("SharedFiles", "Couldn't delete ${path}: ${e.message}")
            }
        }
    }

    // Small bridge from Firebase Tasks to coroutines (the play-services coroutines library isn't used here)
    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { if (cont.isActive) cont.resume(it) }
        addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
        addOnCanceledListener { cont.cancel() }
    }
}
