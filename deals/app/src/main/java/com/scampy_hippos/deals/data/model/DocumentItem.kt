package com.scampy_hippos.deals.data.model

import android.net.Uri
import java.util.UUID

enum class DocumentType {
    PDF,
    TXT,
    AUDIO,
    PHOTO,
    VIDEO,
    OTHER;

    companion object {
        fun fromMimeOrName(mimeType: String?, name: String): DocumentType {
            val mime = mimeType?.lowercase() ?: ""
            val ext = name.substringAfterLast('.', "").lowercase()

            return when {
                mime.contains("video") || ext in listOf("mp4", "mkv", "mov", "avi", "3gp", "webm") -> VIDEO
                mime.contains("pdf") || ext == "pdf" -> PDF
                mime.contains("text") || mime.contains("plain") || ext == "txt" -> TXT
                mime.contains("audio") || mime.contains("mpeg") || mime.contains("mp3") || ext == "mp3" -> AUDIO
                mime.contains("image") || ext in listOf("jpg", "jpeg", "png", "webp", "gif") -> PHOTO
                else -> OTHER
            }
        }
    }
}

data class DocumentItem(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri? = null,
    val name: String = "Document",
    val sizeFormatted: String = "",
    val mimeType: String = "",
    val fileType: DocumentType = DocumentType.OTHER,
    val uploadUrl: String? = null,
    val progress: Float = 0f,
    val status: UploadStatus = UploadStatus.IDLE,
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
