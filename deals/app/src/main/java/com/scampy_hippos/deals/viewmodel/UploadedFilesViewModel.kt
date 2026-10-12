package com.scampy_hippos.deals.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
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

class UploadedFilesViewModel @JvmOverloads constructor(
    application: Application = Application(),
    private val repository: UploadedFileRepository = UploadedFileRepository(application)
) : AndroidViewModel(application) {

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

    fun updateComment(id: String, comment: String) {
        viewModelScope.launch {
            repository.updateComment(id, comment.ifBlank { null })
        }
    }

    fun deleteFile(id: String) {
        viewModelScope.launch {
            repository.deleteFile(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }
}
