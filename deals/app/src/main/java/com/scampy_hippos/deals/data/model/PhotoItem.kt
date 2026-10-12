package com.scampy_hippos.deals.data.model

import android.net.Uri
import java.util.UUID

enum class UploadStatus {
    IDLE,
    UPLOADING,
    SUCCESS,
    ERROR
}

data class PhotoItem(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri? = null,
    val uploadUrl: String? = null,
    val progress: Float = 0f,
    val status: UploadStatus = UploadStatus.IDLE,
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
