package com.scampy_hippos.deals.data.repository

import javax.inject.Inject
import com.scampy_hippos.deals.data.database.UploadedFileDao
import com.scampy_hippos.deals.data.model.UploadedFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class UploadedFileRepository @Inject constructor(
    // A null DAO (unit tests, previews) makes every call a no-op
    private val uploadedFileDao: UploadedFileDao?
) {

    val allUploadedFiles: Flow<List<UploadedFile>> =
        uploadedFileDao?.getAllUploadedFiles() ?: flowOf(emptyList())

    suspend fun saveUploadedFile(file: UploadedFile) {
        uploadedFileDao?.insertFile(file)
    }

    suspend fun updateComment(id: String, comment: String?) {
        uploadedFileDao?.updateComment(id, comment)
    }

    suspend fun deleteFile(id: String) {
        uploadedFileDao?.deleteFile(id)
    }

    suspend fun clearAll() {
        uploadedFileDao?.clearAll()
    }
}
