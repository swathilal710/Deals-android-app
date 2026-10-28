package com.scampy_hippos.deals.viewmodel

import kotlinx.coroutines.flow.first
import com.scampy_hippos.deals.data.repository.CloudBackupRepository
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.DocumentType
import com.scampy_hippos.deals.data.model.FileCategory
import com.scampy_hippos.deals.data.model.UploadedFile
import com.scampy_hippos.deals.data.repository.UploadedFileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FileFilter {
    ALL,
    PHOTOS,
    VIDEOS,
    DOCUMENTS,
    NOTES
}

@HiltViewModel
class UploadedFilesViewModel @Inject constructor(
    private val repository: UploadedFileRepository,
    private val cloudBackup: CloudBackupRepository?
) : ViewModel() {

    // No-context version for unit tests and previews: storage calls do nothing
    constructor() : this(UploadedFileRepository(null), null)

    private val _selectedFilter = MutableStateFlow(FileFilter.ALL)
    val selectedFilter: StateFlow<FileFilter> = _selectedFilter.asStateFlow()

    val uploadedFiles: StateFlow<List<UploadedFile>> = combine(
        repository.allUploadedFiles,
        _selectedFilter
    ) { files, filter ->
        when (filter) {
            FileFilter.ALL -> files
            FileFilter.PHOTOS -> files.filter { it.category == FileCategory.PHOTO }
            FileFilter.VIDEOS -> files.filter { it.category == FileCategory.VIDEO || it.documentType == DocumentType.VIDEO }
            FileFilter.DOCUMENTS -> files.filter { it.category == FileCategory.DOCUMENT && it.documentType != DocumentType.VIDEO }
            FileFilter.NOTES -> files.filter { it.category == FileCategory.NOTE }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val totalCount: StateFlow<Int> = repository.allUploadedFiles.combine(MutableStateFlow(Unit)) { files, _ ->
        files.size
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val photoCount: StateFlow<Int> = repository.allUploadedFiles.combine(MutableStateFlow(Unit)) { files, _ ->
        files.count { it.category == FileCategory.PHOTO }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val videoCount: StateFlow<Int> = repository.allUploadedFiles.combine(MutableStateFlow(Unit)) { files, _ ->
        files.count { it.category == FileCategory.VIDEO || it.documentType == DocumentType.VIDEO }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val documentCount: StateFlow<Int> = repository.allUploadedFiles.combine(MutableStateFlow(Unit)) { files, _ ->
        files.count { it.category == FileCategory.DOCUMENT && it.documentType != DocumentType.VIDEO }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val noteCount: StateFlow<Int> = repository.allUploadedFiles.combine(MutableStateFlow(Unit)) { files, _ ->
        files.count { it.category == FileCategory.NOTE }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setFilter(filter: FileFilter) {
        _selectedFilter.value = filter
    }

    // Suspends until the file is stored, so callers can do follow-up work (like folder assignment) after it
    suspend fun saveFile(file: UploadedFile) {
        repository.saveUploadedFile(file)
    }

    fun updateComment(id: String, comment: String) {
        viewModelScope.launch {
            repository.updateComment(id, comment.ifBlank { null })
        }
    }

    // Deleting a file also deletes its private cloud backup, if it has one
    fun deleteFile(id: String) {
        viewModelScope.launch {
            repository.deleteFile(id)
        }
        cloudBackup?.delete(id)
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            val ids = repository.allUploadedFiles.first().map { it.id }
            repository.clearAll()
            ids.forEach { cloudBackup?.delete(it) }
        }
    }
}
