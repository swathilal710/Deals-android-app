package com.scampy_hippos.deals.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

/**
 * Private cloud backup of the user's own documents/photos:
 *   users/{uid}/uploads/{fileId}/{fileName}
 * Only the owner can read or write it (storage.rules), and no public download links are ever
 * created. The copy on the phone stays the one the app uses; this is a backup only.
 */
class CloudBackupRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val MAX_BACKUP_BYTES = 25L * 1024 * 1024   // keep in sync with storage.rules
    }

    private fun folderFor(uid: String, fileId: String): StorageReference =
        FirebaseStorage.getInstance().reference.child("users/$uid/uploads/$fileId")

    /**
     * Backs up [uri] for the signed-in user. Returns the storage path, or null if it couldn't be
     * backed up (signed out, offline, too large...) - the file is still saved on the phone.
     */
    suspend fun upload(uri: Uri, fileId: String, fileName: String, onProgress: (Float) -> Unit): String? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return null
        val safeName = fileName.replace("[^a-zA-Z0-9._-]".toRegex(), "_").ifBlank { "file" }
        val ref = folderFor(uid, fileId).child(safeName)

        return suspendCancellableCoroutine { cont ->
            val stream = try {
                context.contentResolver.openInputStream(uri)
            } catch (e: Exception) {
                null
            }
            val task = if (stream != null) ref.putStream(stream) else ref.putFile(uri)
            cont.invokeOnCancellation { task.cancel() }

            task.addOnProgressListener { snap ->
                if (snap.totalByteCount > 0) onProgress(snap.bytesTransferred.toFloat() / snap.totalByteCount)
            }.addOnSuccessListener {
                stream?.close()
                if (cont.isActive) cont.resume(ref.path)
            }.addOnFailureListener { e ->
                stream?.close()
                Log.w("CloudBackup", "Backup failed, file kept on the phone only: ${e.message}")
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    /** Deletes the backup of a file, if there is one. */
    fun delete(fileId: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        folderFor(uid, fileId).listAll()
            .addOnSuccessListener { listing -> listing.items.forEach { it.delete() } }
            .addOnFailureListener { e -> Log.w("CloudBackup", "Couldn't delete backup: ${e.message}") }
    }
}
