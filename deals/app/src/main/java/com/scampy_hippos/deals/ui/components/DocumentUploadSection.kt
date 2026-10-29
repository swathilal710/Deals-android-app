package com.scampy_hippos.deals.ui.components

import androidx.hilt.navigation.compose.hiltViewModel
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.data.model.DocumentItem
import com.scampy_hippos.deals.data.model.DocumentType
import com.scampy_hippos.deals.data.model.UploadStatus
import com.scampy_hippos.deals.ui.theme.DEALSTheme
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.DocumentUploadViewModel

@Composable
fun DocumentUploadSection(
    modifier: Modifier = Modifier,
    viewModel: DocumentUploadViewModel = hiltViewModel(),
    title: String = "Upload Documents (.pdf, .txt, .mp3)"
) {
    val documents by viewModel.documents.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addDocumentUris(uris)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = White.copy(alpha = 0.5f),
                shape = RoundedCornerShape(30.dp)
            ),
        shape = RoundedCornerShape(30.dp),
        color = White.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = "Document Upload",
                        tint = Navy,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Navy
                            )
                        )
                        Text(
                            text = "Supports PDF, TXT, MP3, DOC, etc.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Navy.copy(alpha = 0.7f)
                        )
                    }
                }

                if (documents.isNotEmpty()) {
                    Text(
                        text = "${documents.size} file(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Document List Items
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                documents.forEach { docItem ->
                    DocumentListItem(
                        documentItem = docItem,
                        onRemove = { viewModel.removeDocument(docItem) }
                    )
                }

                // Add Document Button Tile
                AddDocumentTile(
                    onClick = {
                        documentPickerLauncher.launch(
                            arrayOf(
                                "application/pdf",
                                "text/plain",
                                "audio/*",
                                "application/msword",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "*/*"
                            )
                        )
                    }
                )
            }

            // Overall Upload Progress
            AnimatedVisibility(visible = uiState.isUploading) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    LinearProgressIndicator(
                        progress = { uiState.overallProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Navy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Uploading... ${(uiState.overallProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy
                    )
                }
            }

            // Status Message
            uiState.statusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (uiState.isError) {
                        Color(0xFFFFEBEE)
                    } else {
                        PaleLavenderCard.copy(alpha = 0.9f)
                    },
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.isError) Color(0xFFD32F2F) else Navy
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (documents.isNotEmpty() && !uiState.isUploading) {
                    OutlinedButton(
                        onClick = { viewModel.clearAll() },
                        modifier = Modifier.padding(end = 8.dp),
                        border = BorderStroke(1.dp, Navy),
                        shape = RoundedCornerShape(35.dp)
                    ) {
                        Text("Clear All", color = Navy)
                    }
                }

                Button(
                    onClick = { viewModel.uploadDocuments() },
                    enabled = documents.isNotEmpty() && !uiState.isUploading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Navy,
                        contentColor = White
                    ),
                    shape = RoundedCornerShape(35.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = "Upload Documents",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (uiState.isUploading) "Uploading..." else "Upload Documents")
                }
            }
        }
    }
}

@Composable
fun DocumentListItem(
    documentItem: DocumentItem,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        color = White.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, White.copy(alpha = 0.8f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // File Type Badge Icon
            DocumentTypeBadge(fileType = documentItem.fileType)

            Spacer(modifier = Modifier.width(12.dp))

            // Document Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = documentItem.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Navy
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (documentItem.sizeFormatted.isNotEmpty()) {
                    Text(
                        text = documentItem.sizeFormatted,
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Status Indicator or Delete Button
            when (documentItem.status) {
                UploadStatus.UPLOADING -> {
                    CircularProgressIndicator(
                        progress = { documentItem.progress },
                        modifier = Modifier.size(24.dp),
                        color = Navy,
                        strokeWidth = 2.dp
                    )
                }
                UploadStatus.SUCCESS -> {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Uploaded",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(24.dp)
                    )
                }
                UploadStatus.ERROR -> {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Failed",
                        tint = Color(0xFFD32F2F),
                        modifier = Modifier.size(24.dp)
                    )
                }
                UploadStatus.IDLE -> {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Remove File",
                            tint = Navy
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentTypeBadge(fileType: DocumentType) {
    val (icon, bgColor, tintColor) = when (fileType) {
        DocumentType.VIDEO -> Triple(Icons.Default.VideoLibrary, Color(0xFFEDE7F6), Color(0xFF512DA8))
        DocumentType.PDF -> Triple(Icons.Default.PictureAsPdf, Color(0xFFFFEBEE), Color(0xFFD32F2F))
        DocumentType.TXT -> Triple(Icons.Default.TextSnippet, Color(0xFFE3F2FD), Color(0xFF1976D2))
        DocumentType.AUDIO -> Triple(Icons.Default.AudioFile, Color(0xFFFFF3E0), Color(0xFFE65100))
        DocumentType.PHOTO -> Triple(Icons.Default.Description, Color(0xFFE8F5E9), Color(0xFF388E3C))
        DocumentType.OTHER -> Triple(Icons.Default.Description, Color(0xFFF5F5F5), Color(0xFF616161))
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = fileType.name,
            tint = tintColor,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
fun AddDocumentTile(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(White.copy(alpha = 0.6f))
            .border(
                width = 1.dp,
                color = Navy.copy(alpha = 0.4f),
                shape = RoundedCornerShape(15.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Document",
                tint = Navy,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Select Document (.pdf, .txt, .mp3)",
                style = MaterialTheme.typography.labelLarge,
                color = Navy,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==========================================
// PREVIEWS
// ==========================================

// hiltViewModel() can't run in previews, so the preview builds its ViewModel by hand
@Suppress("ViewModelConstructorInComposable")
@Preview(showBackground = true, backgroundColor = 0xFFDCE5F8)
@Composable
@Suppress("ViewModelConstructorInComposable")
fun DocumentUploadSectionPreview() {
    DEALSTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            DocumentUploadSection(viewModel = DocumentUploadViewModel())
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AddDocumentTilePreview() {
    DEALSTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            AddDocumentTile(onClick = {})
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DocumentListItemPreview() {
    DEALSTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // PDF Document - Idle State
            DocumentListItem(
                documentItem = DocumentItem(
                    id = "1",
                    name = "Contract_Agreement.pdf",
                    sizeFormatted = "2.4 MB",
                    fileType = DocumentType.PDF,
                    uri = Uri.EMPTY,
                    status = UploadStatus.IDLE
                ),
                onRemove = {}
            )

            // TXT Document - Success State
            DocumentListItem(
                documentItem = DocumentItem(
                    id = "2",
                    name = "Notes.txt",
                    sizeFormatted = "12 KB",
                    fileType = DocumentType.TXT,
                    uri = Uri.EMPTY,
                    status = UploadStatus.SUCCESS
                ),
                onRemove = {}
            )

            // Audio Document - Error State
            DocumentListItem(
                documentItem = DocumentItem(
                    id = "3",
                    name = "Audio_Recording.mp3",
                    sizeFormatted = "5.1 MB",
                    fileType = DocumentType.AUDIO,
                    uri = Uri.EMPTY,
                    status = UploadStatus.ERROR
                ),
                onRemove = {}
            )
        }
    }
}