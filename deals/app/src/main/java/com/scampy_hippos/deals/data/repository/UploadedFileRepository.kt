package com.scampy_hippos.deals.data.repository

import android.content.Context
import com.scampy_hippos.deals.data.database.AppDatabase
import com.scampy_hippos.deals.data.database.UploadedFileDao
import com.scampy_hippos.deals.data.model.UploadedFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class UploadedFileRepository(context: Context? = null) {

    private val uploadedFileDao: UploadedFileDao? = context?.let { ctx ->
        try {
            AppDatabase.getDatabase(ctx).uploadedFileDao()
        } catch (_: Throwable) {
            null
        }
    }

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
