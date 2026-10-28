package com.scampy_hippos.deals.viewmodel

import java.util.UUID
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.FileCategory
import com.scampy_hippos.deals.data.model.PhotoItem
import com.scampy_hippos.deals.data.model.UploadStatus
import com.scampy_hippos.deals.data.model.UploadedFile
import com.scampy_hippos.deals.data.repository.PhotoStorageRepository
import com.scampy_hippos.deals.data.repository.UploadedFileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PhotoUploadUiState(
    val isUploading: Boolean = false,
    val overallProgress: Float = 0f,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

@HiltViewModel
class PhotoUploadViewModel @Inject constructor(
    private val repository: PhotoStorageRepository,
    private val fileRepository: UploadedFileRepository
) : ViewModel() {

    // No-context version for unit tests and previews: storage calls do nothing
    constructor() : this(PhotoStorageRepository(null, null), UploadedFileRepository(null))

    private val _photos = MutableStateFlow<List<PhotoItem>>(emptyList())
    val photos: StateFlow<List<PhotoItem>> = _photos.asStateFlow()

    private val _uiState = MutableStateFlow(PhotoUploadUiState())
    val uiState: StateFlow<PhotoUploadUiState> = _uiState.asStateFlow()

    fun addPhotoUris(uris: List<Uri>) {
        val currentList = _photos.value.toMutableList()
        val newItems = uris.map { uri ->
            PhotoItem(uri = uri)
        }
        currentList.addAll(newItems)
        _photos.value = currentList
        _uiState.value = _uiState.value.copy(statusMessage = null, isError = false)
    }

    fun removePhoto(photoItem: PhotoItem) {
        _photos.value = _photos.value.filter { it.id != photoItem.id }
    }

    fun clearAll() {
        _photos.value = emptyList()
        _uiState.value = PhotoUploadUiState()
    }

    fun uploadPhotos() {
        val currentPhotos = _photos.value
        if (currentPhotos.isEmpty()) {
            _uiState.value = PhotoUploadUiState(
                statusMessage = "Please select at least one photo first.",
                isError = true
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = PhotoUploadUiState(
                isUploading = true,
                statusMessage = "Uploading ${currentPhotos.size} photo(s)...",
                isError = false
            )

            var completedCount = 0
            val updatedList = currentPhotos.toMutableList()

            for ((index, item) in currentPhotos.withIndex()) {
                if (item.status == UploadStatus.SUCCESS) {
                    completedCount++
                    continue
                }

                updatedList[index] = item.copy(status = UploadStatus.UPLOADING, progress = 0f)
                _photos.value = updatedList.toList()

                // Same id for the saved record and its private cloud backup folder
                val fileId = UUID.randomUUID().toString()
                val result = repository.uploadPhoto(item, fileId) { progress ->
                    updatedList[index] = updatedList[index].copy(progress = progress)
                    _photos.value = updatedList.toList()

                    val totalProgress = (completedCount + progress) / currentPhotos.size
                    _uiState.value = _uiState.value.copy(overallProgress = totalProgress)
                }

                if (result.isSuccess) {
                    completedCount++
                    val backupPath = result.getOrNull().orEmpty()
                    val fileName = "Photo_${System.currentTimeMillis().toString().takeLast(5)}.jpg"
                    val permanentLocalUri = item.uri?.let { repository.saveFileToLocalStorage(it, fileName) } ?: item.uri?.toString()

                    updatedList[index] = updatedList[index].copy(
                        status = UploadStatus.SUCCESS,
                        progress = 1f,
                        uploadUrl = backupPath
                    )

                    // Persist uploaded file record with permanent local file URI
                    fileRepository.saveUploadedFile(
                        UploadedFile(
                            id = fileId,
                            name = fileName,
                            downloadUrl = "",   // no public links - the backup is private
                            localUriString = permanentLocalUri,
                            category = FileCategory.PHOTO
                        )
                    )
                } else {
                    updatedList[index] = updatedList[index].copy(
                        status = UploadStatus.ERROR,
                        errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Upload failed"
                    )
                }
                _photos.value = updatedList.toList()
            }

            val hasError = updatedList.any { it.status == UploadStatus.ERROR }
            _uiState.value = PhotoUploadUiState(
                isUploading = false,
                overallProgress = 1f,
                statusMessage = if (hasError) "Some photos failed to upload." else "All photos uploaded successfully!",
                isError = hasError
            )
        }
    }
}
