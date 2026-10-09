package com.scampy_hippos.deals.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class FileCategory {
    PHOTO,
    DOCUMENT,
    NOTE,
    VIDEO
}

@Entity(tableName = "uploaded_files")
data class UploadedFile(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val downloadUrl: String,
    val localUriString: String? = null,
    val noteContent: String? = null,
    val userComment: String? = null,
    val category: FileCategory,
    val documentType: DocumentType = DocumentType.OTHER,
    val formattedSize: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
