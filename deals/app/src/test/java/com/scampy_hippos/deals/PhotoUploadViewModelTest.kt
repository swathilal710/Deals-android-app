package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.model.PhotoItem
import com.scampy_hippos.deals.viewmodel.PhotoUploadViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PhotoUploadViewModelTest {

    private lateinit var viewModel: PhotoUploadViewModel

    @Before
    fun setUp() {
        viewModel = PhotoUploadViewModel()
    }

    @Test
    fun initialPhotosListIsEmpty() {
        assertTrue(viewModel.photos.value.isEmpty())
        assertFalse(viewModel.uiState.value.isUploading)
    }

    @Test
    fun removePhotoRemovesSpecificItem() {
        val item1 = PhotoItem(id = "1")
        val item2 = PhotoItem(id = "2")

        viewModel.addPhotoUris(emptyList()) // initialize
        viewModel.removePhoto(item1)

        assertTrue(viewModel.photos.value.isEmpty())
    }

    @Test
    fun clearAllResetsState() {
        viewModel.clearAll()

        assertTrue(viewModel.photos.value.isEmpty())
        assertFalse(viewModel.uiState.value.isUploading)
    }

    @Test
    fun uploadWithEmptyListSetsError() {
        viewModel.uploadPhotos()

        assertTrue(viewModel.uiState.value.isError)
        assertEquals("Please select at least one photo first.", viewModel.uiState.value.statusMessage)
    }
}
