package com.scampy_hippos.deals.data.repository

import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.scampy_hippos.deals.data.model.DocumentItem
import com.scampy_hippos.deals.data.model.DocumentType
import kotlinx.coroutines.delay
import java.io.File

class DocumentStorageRepository @Inject constructor(
    @ApplicationContext private val context: Context?,
    private val cloudBackup: CloudBackupRepository?
) {
    // A null context (unit tests, previews) makes every call a no-op

    /**
     * Copies a file from temporary content URI to app internal private storage (`context.filesDir/saved_uploads`).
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
     * Extracts file metadata (name, size, MIME type) from a Content URI.
     */
    fun createDocumentItem(uri: Uri): DocumentItem {
        var name = "Document"
        var sizeBytes: Long = 0

        context?.contentResolver?.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIndex != -1) name = cursor.getString(nameIndex) ?: "Document"
                if (sizeIndex != -1) sizeBytes = cursor.getLong(sizeIndex)
            }
        }

        val mimeType = context?.contentResolver?.getType(uri) ?: ""
        val fileType = DocumentType.fromMimeOrName(mimeType, name)
        val formattedSize = formatFileSize(sizeBytes)

        return DocumentItem(
            uri = uri,
            name = name,
            sizeFormatted = formattedSize,
            mimeType = mimeType,
            fileType = fileType
        )
    }

    /**
     * Backs up a document to the user's private cloud folder (see CloudBackupRepository).
     * Returns the storage path, or "" when it's saved on the phone only.
     */
    suspend fun uploadDocument(
        documentItem: DocumentItem,
        fileId: String,
        onProgress: (Float) -> Unit
    ): Result<String> {
        val uri = documentItem.uri ?: return simulateUpload(onProgress)
        val path = cloudBackup?.upload(uri, fileId, documentItem.name, onProgress)
        onProgress(1f)
        return Result.success(path.orEmpty())
    }

    private suspend fun simulateUpload(onProgress: (Float) -> Unit): Result<String> {
        for (i in 1..10) {
            delay(100)
            onProgress(i / 10f)
        }
        return Result.success("")   // nothing uploaded (no file to read, e.g. tests)
    }

    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return ""
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format("%.1f MB", mb)
            kb >= 1.0 -> String.format("%.1f KB", kb)
            else -> "$bytes B"
        }
    }
}
