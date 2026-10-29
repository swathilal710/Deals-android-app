package com.scampy_hippos.deals.data.repository

import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import android.content.Context
import android.net.Uri
import com.scampy_hippos.deals.data.model.PhotoItem
import kotlinx.coroutines.delay
import java.io.File
import java.util.UUID

class PhotoStorageRepository @Inject constructor(
    @ApplicationContext private val context: Context?,
    private val cloudBackup: CloudBackupRepository?
) {
    // A null context (unit tests, previews) makes every call a no-op

    /**
     * Copies a photo from temporary content URI to app internal private storage (`context.filesDir/saved_uploads`).
     * Ensures permanent offline availability across app restarts and app exits.
     */
    fun saveFileToLocalStorage(uri: Uri, fileName: String): String? {
        val ctx = context ?: return null
        return try {
            val docsDir = File(ctx.filesDir, "saved_uploads")
            if (!docsDir.exists()) {
                docsDir.mkdirs()
            }
            val safeName = fileName.replace("[^a-zA-Z0-9._-]".toRegex(), "_")
            val targetFile = File(docsDir, "${System.currentTimeMillis()}_$safeName")

            ctx.contentResolver.openInputStream(uri)?.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(targetFile).toString()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Backs up a photo to the user's private cloud folder (see CloudBackupRepository).
     * Returns the storage path, or "" when it's saved on the phone only.
     */
    suspend fun uploadPhoto(
        photoItem: PhotoItem,
        fileId: String,
        onProgress: (Float) -> Unit
    ): Result<String> {
        val uri = photoItem.uri ?: return simulateUpload(onProgress)
        val path = cloudBackup?.upload(uri, fileId, "photo.jpg", onProgress)
        onProgress(1f)
        return Result.success(path.orEmpty())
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
