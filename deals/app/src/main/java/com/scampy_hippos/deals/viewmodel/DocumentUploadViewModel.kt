package com.scampy_hippos.deals.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.DocumentItem
import com.scampy_hippos.deals.data.model.FileCategory
import com.scampy_hippos.deals.data.model.UploadStatus
import com.scampy_hippos.deals.data.model.UploadedFile
import com.scampy_hippos.deals.data.repository.DocumentStorageRepository
import com.scampy_hippos.deals.data.repository.UploadedFileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DocumentUploadUiState(
    val isUploading: Boolean = false,
    val overallProgress: Float = 0f,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class DocumentUploadViewModel @JvmOverloads constructor(
    application: Application = Application(),
    private val repository: DocumentStorageRepository = DocumentStorageRepository(application),
    private val fileRepository: UploadedFileRepository = UploadedFileRepository(application)
) : AndroidViewModel(application) {

    private val _documents = MutableStateFlow<List<DocumentItem>>(emptyList())
    val documents: StateFlow<List<DocumentItem>> = _documents.asStateFlow()

    private val _uiState = MutableStateFlow(DocumentUploadUiState())
    val uiState: StateFlow<DocumentUploadUiState> = _uiState.asStateFlow()

    fun addDocumentUris(uris: List<Uri>) {
        val currentList = _documents.value.toMutableList()
        val newItems = uris.map { uri ->
            repository.createDocumentItem(uri)
        }
        currentList.addAll(newItems)
        _documents.value = currentList
        _uiState.value = _uiState.value.copy(statusMessage = null, isError = false)
    }

    fun removeDocument(documentItem: DocumentItem) {
        _documents.value = _documents.value.filter { it.id != documentItem.id }
    }

    fun clearAll() {
        _documents.value = emptyList()
        _uiState.value = DocumentUploadUiState()
    }

    fun uploadDocuments() {
        val currentDocs = _documents.value
        if (currentDocs.isEmpty()) {
            _uiState.value = DocumentUploadUiState(
                statusMessage = "Please select at least one document first.",
                isError = true
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = PhotoUploadUiState(
                isUploading = true,
                statusMessage = "Uploading ${currentDocs.size} document(s)...",
                isError = false
            ).run {
                DocumentUploadUiState(isUploading, overallProgress, statusMessage, isError)
            }

            var completedCount = 0
            val updatedList = currentDocs.toMutableList()

            for ((index, item) in currentDocs.withIndex()) {
                if (item.status == UploadStatus.SUCCESS) {
                    completedCount++
                    continue
                }

                updatedList[index] = item.copy(status = UploadStatus.UPLOADING, progress = 0f)
                _documents.value = updatedList.toList()

                val result = repository.uploadDocument(item) { progress ->
                    updatedList[index] = updatedList[index].copy(progress = progress)
                    _documents.value = updatedList.toList()

                    val totalProgress = (completedCount + progress) / currentDocs.size
                    _uiState.value = _uiState.value.copy(overallProgress = totalProgress)
                }

                if (result.isSuccess) {
                    completedCount++
                    val downloadUrl = result.getOrNull() ?: ""
                    val permanentLocalUri = item.uri?.let { repository.saveFileToLocalStorage(it, item.name) } ?: item.uri?.toString()

                    updatedList[index] = updatedList[index].copy(
                        status = UploadStatus.SUCCESS,
                        progress = 1f,
                        uploadUrl = downloadUrl
                    )

                    // Persist uploaded document record with permanent local file URI
                    fileRepository.saveUploadedFile(
                        UploadedFile(
                            name = item.name,
                            downloadUrl = downloadUrl,
                            localUriString = permanentLocalUri,
                            category = FileCategory.DOCUMENT,
                            documentType = item.fileType,
                            formattedSize = item.sizeFormatted
                        )
                    )
                } else {
                    updatedList[index] = updatedList[index].copy(
                        status = UploadStatus.ERROR,
                        errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Upload failed"
                    )
                }
                _documents.value = updatedList.toList()
            }

            val hasError = updatedList.any { it.status == UploadStatus.ERROR }
            _uiState.value = DocumentUploadUiState(
                isUploading = false,
                overallProgress = 1f,
                statusMessage = if (hasError) "Some documents failed to upload." else "All documents uploaded successfully!",
                isError = hasError
            )
        }
    }
}
