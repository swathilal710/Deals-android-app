package com.scampy_hippos.deals.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.DocumentUploadViewModel
import com.scampy_hippos.deals.viewmodel.PhotoUploadViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedUploadSection(
    modifier: Modifier = Modifier,
    photoViewModel: PhotoUploadViewModel = viewModel(),
    docViewModel: DocumentUploadViewModel = viewModel(),
    title: String = "Upload Photos & Documents"
) {
    val photos by photoViewModel.photos.collectAsState()
    val photoUiState by photoViewModel.uiState.collectAsState()

    val documents by docViewModel.documents.collectAsState()
    val docUiState by docViewModel.uiState.collectAsState()

    val isUploading = photoUiState.isUploading || docUiState.isUploading
    val hasSelectedItems = photos.isNotEmpty() || documents.isNotEmpty()

    // Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            photoViewModel.addPhotoUris(uris)
        }
    }

    // Document Picker (.pdf, .txt, .mp3, etc.)
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            docViewModel.addDocumentUris(uris)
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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = "Upload Files",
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
                            text = "Photos, PDFs, Text files, MP3s, etc.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Navy.copy(alpha = 0.7f)
                        )
                    }
                }

                if (hasSelectedItems) {
                    Text(
                        text = "${photos.size + documents.size} item(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Add Buttons Row (Photo & Document Pickers)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Add Photos Tile Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(White.copy(alpha = 0.65f))
                        .border(1.dp, Navy.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = "Add Photos",
                            tint = Navy,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "+ Photos",
                            style = MaterialTheme.typography.labelLarge,
                            color = Navy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Add Documents Tile Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(White.copy(alpha = 0.65f))
                        .border(1.dp, Navy.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                        .clickable {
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
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = "Add Documents",
                            tint = Navy,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "+ Documents",
                            style = MaterialTheme.typography.labelLarge,
                            color = Navy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Selected Photos Grid
            if (photos.isNotEmpty()) {
                Text(
                    text = "Selected Photos:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Navy,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    photos.forEach { photoItem ->
                        PhotoThumbnailItem(
                            photoItem = photoItem,
                            onRemove = { photoViewModel.removePhoto(photoItem) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Selected Documents List
            if (documents.isNotEmpty()) {
                Text(
                    text = "Selected Documents:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Navy,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    documents.forEach { docItem ->
                        DocumentListItem(
                            documentItem = docItem,
                            onRemove = { docViewModel.removeDocument(docItem) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Overall Progress
            AnimatedVisibility(visible = isUploading) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    val progress = (photoUiState.overallProgress + docUiState.overallProgress) / 2f
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Navy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Uploading items...",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy
                    )
                }
            }

            // Status Messages
            photoUiState.statusMessage?.let { msg ->
                StatusBanner(msg = msg, isError = photoUiState.isError)
            }
            docUiState.statusMessage?.let { msg ->
                StatusBanner(msg = msg, isError = docUiState.isError)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasSelectedItems && !isUploading) {
                    OutlinedButton(
                        onClick = {
                            photoViewModel.clearAll()
                            docViewModel.clearAll()
                        },
                        modifier = Modifier.padding(end = 8.dp),
                        border = BorderStroke(1.dp, Navy),
                        shape = RoundedCornerShape(35.dp)
                    ) {
                        Text("Clear All", color = Navy)
                    }
                }

                Button(
                    onClick = {
                        if (photos.isNotEmpty()) photoViewModel.uploadPhotos()
                        if (documents.isNotEmpty()) docViewModel.uploadDocuments()
                    },
                    enabled = hasSelectedItems && !isUploading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Navy,
                        contentColor = White
                    ),
                    shape = RoundedCornerShape(35.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = "Upload All",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isUploading) "Uploading..." else "Upload All Files")
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(msg: String, isError: Boolean) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        color = if (isError) Color(0xFFFFEBEE) else PaleLavenderCard.copy(alpha = 0.9f),
        shape = RoundedCornerShape(15.dp)
    ) {
        Text(
            text = msg,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = if (isError) Color(0xFFD32F2F) else Navy
        )
    }
}
