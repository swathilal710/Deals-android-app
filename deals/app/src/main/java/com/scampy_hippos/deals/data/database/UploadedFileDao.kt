package com.scampy_hippos.deals.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.scampy_hippos.deals.data.model.UploadedFile
import kotlinx.coroutines.flow.Flow

@Dao
interface UploadedFileDao {

    @Query("SELECT * FROM uploaded_files ORDER BY timestamp DESC")
    fun getAllUploadedFiles(): Flow<List<UploadedFile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: UploadedFile)

    @Query("UPDATE uploaded_files SET userComment = :comment WHERE id = :id")
    suspend fun updateComment(id: String, comment: String?)

    @Query("DELETE FROM uploaded_files WHERE id = :id")
    suspend fun deleteFile(id: String)

    @Query("DELETE FROM uploaded_files")
    suspend fun clearAll()
}
