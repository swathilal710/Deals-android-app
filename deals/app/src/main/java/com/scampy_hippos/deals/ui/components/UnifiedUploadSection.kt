package com.scampy_hippos.deals.ui.components

import com.scampy_hippos.deals.viewmodel.UploadedFilesViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.data.model.DocumentType
import com.scampy_hippos.deals.data.model.FileCategory
import com.scampy_hippos.deals.data.model.UploadedFile
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.DocumentUploadViewModel
import com.scampy_hippos.deals.viewmodel.PhotoUploadViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedUploadSection(
    modifier: Modifier = Modifier,
    photoViewModel: PhotoUploadViewModel = hiltViewModel(),
    docViewModel: DocumentUploadViewModel = hiltViewModel(),
    uploadedFilesViewModel: UploadedFilesViewModel = hiltViewModel(),
    title: String = "Upload Media, Documents & Notes"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photos by photoViewModel.photos.collectAsState()
    val photoUiState by photoViewModel.uiState.collectAsState()

    val documents by docViewModel.documents.collectAsState()
    val docUiState by docViewModel.uiState.collectAsState()

    val isUploading = photoUiState.isUploading || docUiState.isUploading
    val hasSelectedItems = photos.isNotEmpty() || documents.isNotEmpty()

    // Note Composition State
    var showNoteComposer by remember { mutableStateOf(false) }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    // Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            photoViewModel.addPhotoUris(uris)
        }
    }

    // Video Picker (Camera Roll / Gallery Videos)
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            docViewModel.addDocumentUris(uris)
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
                            text = "Photos, Videos, PDFs, MP3s & Notes",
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

            // Add Action Buttons Row (Photos, Videos, Docs, Note)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Add Photos Button
                AddActionTile(
                    icon = Icons.Default.PhotoLibrary,
                    label = "+ Photos",
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )

                // Add Videos Button (Camera Roll Videos)
                AddActionTile(
                    icon = Icons.Default.VideoLibrary,
                    label = "+ Video",
                    onClick = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    }
                )

                // Add Documents Button
                AddActionTile(
                    icon = Icons.Default.FolderOpen,
                    label = "+ Docs",
                    onClick = {
                        documentPickerLauncher.launch(
                            arrayOf(
                                "application/pdf",
                                "video/*",
                                "text/plain",
                                "audio/*",
                                "application/msword",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "*/*"
                            )
                        )
                    }
                )

                // Write Note Button
                AddActionTile(
                    icon = Icons.Default.EditNote,
                    label = "+ Note",
                    onClick = {
                        showNoteComposer = !showNoteComposer
                    }
                )
            }

            // In-App Direct Note Composition Box
            AnimatedVisibility(visible = showNoteComposer) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = White.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, Navy.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.NoteAdd,
                                contentDescription = "Write Note",
                                tint = Navy,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Write Custom Note",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Navy
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = noteTitle,
                            onValueChange = { noteTitle = it },
                            label = { Text("Note Title (e.g., Shopping Details)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Navy,
                                unfocusedBorderColor = Navy.copy(alpha = 0.4f)
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = noteBody,
                            onValueChange = { noteBody = it },
                            label = { Text("Write note content here...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Navy,
                                unfocusedBorderColor = Navy.copy(alpha = 0.4f)
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = {
                                    if (noteBody.isBlank()) {
                                        Toast.makeText(context, "Please enter note text", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }

                                    val now = System.currentTimeMillis()
                                    val timeString = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(now))
                                    val displayTitle = if (noteTitle.isNotBlank()) noteTitle.trim() else "Note • $timeString"

                                    // Store natively as FileCategory.NOTE with noteContent (not converted to txt file!)
                                    val uploadedNote = UploadedFile(
                                        name = displayTitle,
                                        downloadUrl = "https://example.com/notes/${UUID.randomUUID()}",
                                        localUriString = null,
                                        noteContent = noteBody.trim(),
                                        category = FileCategory.NOTE,
                                        documentType = DocumentType.TXT,
                                        formattedSize = "${noteBody.trim().length} chars",
                                        timestamp = now
                                    )

                                    scope.launch {
                                        uploadedFilesViewModel.saveFile(uploadedNote)
                                    }

                                    Toast.makeText(context, "Written note saved successfully!", Toast.LENGTH_SHORT).show()
                                    noteTitle = ""
                                    noteBody = ""
                                    showNoteComposer = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = "Save Note",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Note")
                            }
                        }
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

            // Selected Documents & Videos List
            if (documents.isNotEmpty()) {
                Text(
                    text = "Selected Videos & Documents:",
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
private fun AddActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(White.copy(alpha = 0.65f))
            .border(1.dp, Navy.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Navy,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Navy,
                fontWeight = FontWeight.Bold
            )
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
