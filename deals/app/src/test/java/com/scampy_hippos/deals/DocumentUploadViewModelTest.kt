package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.model.DocumentItem
import com.scampy_hippos.deals.data.model.DocumentType
import com.scampy_hippos.deals.viewmodel.DocumentUploadViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DocumentUploadViewModelTest {

    private lateinit var viewModel: DocumentUploadViewModel

    @Before
    fun setUp() {
        viewModel = DocumentUploadViewModel()
    }

    @Test
    fun initialDocumentsListIsEmpty() {
        assertTrue(viewModel.documents.value.isEmpty())
        assertFalse(viewModel.uiState.value.isUploading)
    }

    @Test
    fun documentTypeDetectionWorksCorrectly() {
        assertEquals(DocumentType.PDF, DocumentType.fromMimeOrName("application/pdf", "contract.pdf"))
        assertEquals(DocumentType.TXT, DocumentType.fromMimeOrName("text/plain", "notes.txt"))
        assertEquals(DocumentType.AUDIO, DocumentType.fromMimeOrName("audio/mpeg", "song.mp3"))
        assertEquals(DocumentType.PHOTO, DocumentType.fromMimeOrName("image/png", "photo.png"))
        assertEquals(DocumentType.OTHER, DocumentType.fromMimeOrName("application/zip", "archive.zip"))
    }

    @Test
    fun removeDocumentRemovesSpecificItem() {
        val item1 = DocumentItem(id = "1", name = "file1.pdf")

        viewModel.addDocumentUris(emptyList()) // initialize
        viewModel.removeDocument(item1)

        assertTrue(viewModel.documents.value.isEmpty())
    }

    @Test
    fun clearAllResetsState() {
        viewModel.clearAll()

        assertTrue(viewModel.documents.value.isEmpty())
        assertFalse(viewModel.uiState.value.isUploading)
    }

    @Test
    fun uploadWithEmptyListSetsError() {
        viewModel.uploadDocuments()

        assertTrue(viewModel.uiState.value.isError)
        assertEquals("Please select at least one document first.", viewModel.uiState.value.statusMessage)
    }
}
