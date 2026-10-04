package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.model.FileCategory
import com.scampy_hippos.deals.data.model.UploadedFile
import com.scampy_hippos.deals.viewmodel.FileFilter
import com.scampy_hippos.deals.viewmodel.UploadedFilesViewModel
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class UploadedFilesViewModelTest {

    private lateinit var viewModel: UploadedFilesViewModel

    @Before
    fun setUp() {
        viewModel = UploadedFilesViewModel()
    }

    @Test
    fun defaultFilterIsAll() {
        assertEquals(FileFilter.ALL, viewModel.selectedFilter.value)
    }

    @Test
    fun setFilterUpdatesState() {
        viewModel.setFilter(FileFilter.PHOTOS)
        assertEquals(FileFilter.PHOTOS, viewModel.selectedFilter.value)

        viewModel.setFilter(FileFilter.DOCUMENTS)
        assertEquals(FileFilter.DOCUMENTS, viewModel.selectedFilter.value)
    }

    @Test
    fun uploadedFileModelInitialization() {
        val file = UploadedFile(
            name = "test.pdf",
            downloadUrl = "https://example.com/test.pdf",
            category = FileCategory.DOCUMENT
        )
        assertEquals("test.pdf", file.name)
        assertEquals(FileCategory.DOCUMENT, file.category)
    }
}
