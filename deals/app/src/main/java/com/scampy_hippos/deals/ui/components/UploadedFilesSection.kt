package com.scampy_hippos.deals.ui.components

import androidx.core.content.FileProvider
import android.webkit.MimeTypeMap
import android.content.Context
import androidx.hilt.navigation.compose.hiltViewModel
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.scampy_hippos.deals.data.model.DocumentType
import com.scampy_hippos.deals.data.model.FileCategory
import com.scampy_hippos.deals.data.model.UploadedFile
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.FileFilter
import com.scampy_hippos.deals.viewmodel.UploadedFilesViewModel
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UploadedFilesSection(
    modifier: Modifier = Modifier,
    viewModel: UploadedFilesViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val files by viewModel.uploadedFiles.collectAsState()
    val filter by viewModel.selectedFilter.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()
    val photoCount by viewModel.photoCount.collectAsState()
    val videoCount by viewModel.videoCount.collectAsState()
    val docCount by viewModel.documentCount.collectAsState()
    val noteCount by viewModel.noteCount.collectAsState()

    var activePreviewFile by remember { mutableStateOf<UploadedFile?>(null) }
    var activeCommentFile by remember { mutableStateOf<UploadedFile?>(null) }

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
                        imageVector = Icons.Default.PermMedia,
                        contentDescription = "Uploaded Media",
                        tint = Navy,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Uploaded Gallery & Documents",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Navy
                        )
                    )
                }

                if (totalCount > 0) {
                    Text(
                        text = "$totalCount total",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Chips (All, Photos, Videos, Docs, Notes)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    FilterChip(
                        selected = filter == FileFilter.ALL,
                        onClick = { viewModel.setFilter(FileFilter.ALL) },
                        label = { Text("All ($totalCount)") }
                    )
                }
                item {
                    FilterChip(
                        selected = filter == FileFilter.PHOTOS,
                        onClick = { viewModel.setFilter(FileFilter.PHOTOS) },
                        label = { Text("Photos ($photoCount)") }
                    )
                }
                item {
                    FilterChip(
                        selected = filter == FileFilter.VIDEOS,
                        onClick = { viewModel.setFilter(FileFilter.VIDEOS) },
                        label = { Text("Videos ($videoCount)") }
                    )
                }
                item {
                    FilterChip(
                        selected = filter == FileFilter.DOCUMENTS,
                        onClick = { viewModel.setFilter(FileFilter.DOCUMENTS) },
                        label = { Text("Docs ($docCount)") }
                    )
                }
                item {
                    FilterChip(
                        selected = filter == FileFilter.NOTES,
                        onClick = { viewModel.setFilter(FileFilter.NOTES) },
                        label = { Text("Notes ($noteCount)") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Empty State or List
            if (files.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.UploadFile,
                            contentDescription = "No Uploads",
                            tint = Navy.copy(alpha = 0.6f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (totalCount == 0) "No uploaded items yet." else "No items match filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Navy
                        )
                        Text(
                            text = "Upload photos, videos, documents, or write notes above to view them here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Navy.copy(alpha = 0.7f)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    files.forEach { file ->
                        UploadedFileCard(
                            file = file,
                            onPreview = {
                                activePreviewFile = file
                            },
                            onAddComment = {
                                activeCommentFile = file
                            },
                            onDelete = {
                                viewModel.deleteFile(file.id)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Clear History Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = { viewModel.clearAllHistory() },
                        border = BorderStroke(1.dp, Navy),
                        shape = RoundedCornerShape(35.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Clear History",
                            tint = Navy,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear History", color = Navy)
                    }
                }
            }
        }
    }

    // In-App Preview Dialog
    activePreviewFile?.let { file ->
        InAppFilePreviewDialog(
            file = file,
            onDismiss = { activePreviewFile = null },
            onUpdateComment = { id, comment ->
                viewModel.updateComment(id, comment)
            }
        )
    }

    // Add / Edit Comment Modal Dialog
    activeCommentFile?.let { file ->
        CommentDialog(
            file = file,
            onDismiss = { activeCommentFile = null },
            onSaveComment = { newComment ->
                viewModel.updateComment(file.id, newComment)
                activeCommentFile = null
                Toast.makeText(context, "Comment updated!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

// Reads the locale from the composition, so the date re-formats if the phone's language changes
@Composable
private fun rememberFileTimestamp(timestamp: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(timestamp, locale) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", locale).format(Date(timestamp))
    }
}

@Composable
fun UploadedFileCard(
    file: UploadedFile,
    onPreview: () -> Unit,
    onAddComment: () -> Unit,
    onDelete: () -> Unit
) {
    val formattedTime = rememberFileTimestamp(file.timestamp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPreview),
        shape = RoundedCornerShape(16.dp),
        color = White.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, Navy.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Thumbnail / Icon
                when {
                    file.category == FileCategory.PHOTO -> {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Navy.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                        ) {
                            AsyncImage(
                                model = file.localUriString ?: file.downloadUrl,
                                contentDescription = file.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    file.category == FileCategory.NOTE -> {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PaleLavenderCard.copy(alpha = 0.9f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = "Written Note",
                                tint = Navy,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    else -> {
                        DocumentTypeBadge(fileType = file.documentType)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // File Info
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Navy
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Created: $formattedTime ${if (file.formattedSize.isNotEmpty()) "• ${file.formattedSize}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy.copy(alpha = 0.7f)
                    )
                }

                // Comment Button
                IconButton(onClick = onAddComment) {
                    Icon(
                        imageVector = if (file.userComment != null) Icons.Default.Comment else Icons.Default.AddComment,
                        contentDescription = "Add Comment",
                        tint = Navy,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // In-App Preview Button
                IconButton(onClick = onPreview) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = "Preview in App",
                        tint = Navy,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Delete Button
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete File",
                        tint = Color(0xFFD32F2F),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Display Direct Written Note Content
            file.noteContent?.let { textContent ->
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = PaleLavenderCard.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = textContent,
                        style = MaterialTheme.typography.bodySmall.copy(color = Navy),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Display User Comment on Upload
            file.userComment?.let { comment ->
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = White.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Navy.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "💬 $comment",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = Navy
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun CommentDialog(
    file: UploadedFile,
    onDismiss: () -> Unit,
    onSaveComment: (String) -> Unit
) {
    var commentText by remember { mutableStateOf(file.userComment ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Add Comment on Upload",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Navy
                        )
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "File: ${file.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Navy.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    label = { Text("Write your comment/notes here...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Navy,
                        unfocusedBorderColor = Navy.copy(alpha = 0.4f)
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.padding(end = 8.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = { onSaveComment(commentText) },
                        colors = ButtonDefaults.buttonColors(containerColor = Navy),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text("Save Comment")
                    }
                }
            }
        }
    }
}

@Composable
fun InAppFilePreviewDialog(
    file: UploadedFile,
    onDismiss: () -> Unit,
    onUpdateComment: (String, String) -> Unit,
    // False for files someone else shared with you - they shouldn't be passed on to other apps
    allowShareOut: Boolean = true
) {
    val context = LocalContext.current
    val formattedTime = rememberFileTimestamp(file.timestamp)

    var commentText by remember { mutableStateOf(file.userComment ?: "") }
    var isEditingComment by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.94f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Modal Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DocumentTypeBadge(fileType = file.documentType)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Created: $formattedTime ${if (file.formattedSize.isNotEmpty()) "• ${file.formattedSize}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Preview"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // In-App Content Viewer Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        // Direct Written Note Viewer
                        file.category == FileCategory.NOTE || file.noteContent != null -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = file.name,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Navy
                                    )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Written Note • $formattedTime",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = file.noteContent ?: "No note text.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Video Player (Camera Roll & Gallery Videos)
                        file.category == FileCategory.VIDEO || file.documentType == DocumentType.VIDEO -> {
                            InAppVideoPlayer(file = file)
                        }

                        // Photo Viewer
                        file.category == FileCategory.PHOTO || file.documentType == DocumentType.PHOTO -> {
                            AsyncImage(
                                model = file.localUriString ?: file.downloadUrl,
                                contentDescription = file.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Audio Player (MP3)
                        file.documentType == DocumentType.AUDIO -> {
                            InAppAudioPlayer(file = file)
                        }

                        // Text Viewer (TXT)
                        file.documentType == DocumentType.TXT -> {
                            InAppTextViewer(file = file)
                        }

                        // In-App PDF Page Viewer
                        file.documentType == DocumentType.PDF -> {
                            InAppPdfViewer(file = file)
                        }

                        // Document Summary / Other
                        else -> {
                            InAppDocumentSummary(file = file)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // In-App Comments Bar inside Preview Modal
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "💬 Comments / Notes on Upload:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            IconButton(
                                onClick = { isEditingComment = !isEditingComment },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddComment,
                                    contentDescription = "Edit Comment",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (isEditingComment) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = commentText,
                                onValueChange = { commentText = it },
                                placeholder = { Text("Add comment...") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    onUpdateComment(file.id, commentText)
                                    isEditingComment = false
                                    Toast.makeText(context, "Comment saved!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Save Comment", fontSize = 12.sp)
                            }
                        } else {
                            Text(
                                text = if (file.userComment.isNullOrBlank()) "No comments added yet. Tap + to add a comment." else file.userComment ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Share Local File
                    if (allowShareOut) OutlinedButton(
                        onClick = {
                            val uri = shareableUri(context, file)
                            if (uri == null) {
                                Toast.makeText(context, "Sharing unavailable", Toast.LENGTH_SHORT).show()
                                return@OutlinedButton
                            }
                            try {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = mimeTypeFor(file)
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share ${file.name}"))
                            } catch (_: Exception) {
                                Toast.makeText(context, "Sharing unavailable", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }

                    Button(onClick = onDismiss) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
fun InAppVideoPlayer(file: UploadedFile) {
    val targetUri = remember(file) {
        file.localUriString?.let { Uri.parse(it) } ?: Uri.parse(file.downloadUrl)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoURI(targetUri)
                    val mediaController = MediaController(ctx)
                    mediaController.setAnchorView(this)
                    setMediaController(mediaController)
                    start()
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun InAppPdfViewer(file: UploadedFile) {
    val context = LocalContext.current
    var pdfPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isRenderError by remember { mutableStateOf(false) }

    LaunchedEffect(file) {
        try {
            val uri = file.localUriString?.let { Uri.parse(it) }
            if (uri != null) {
                val pfd = if (uri.scheme == "file") {
                    val localFile = File(uri.path ?: "")
                    if (localFile.exists()) ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY) else null
                } else {
                    context.contentResolver.openFileDescriptor(uri, "r")
                }

                if (pfd != null) {
                    val renderer = PdfRenderer(pfd)
                    val count = renderer.pageCount
                    val loadedPages = mutableListOf<Bitmap>()

                    for (i in 0 until count) {
                        val page = renderer.openPage(i)
                        val targetWidth = 1080
                        val scale = targetWidth.toFloat() / page.width.toFloat()
                        val targetHeight = (page.height * scale).toInt().coerceAtLeast(1)

                        val bitmap = Bitmap.createBitmap(
                            targetWidth,
                            targetHeight,
                            Bitmap.Config.ARGB_8888
                        )
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(android.graphics.Color.WHITE)

                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        loadedPages.add(bitmap)
                        page.close()
                    }
                    renderer.close()
                    pfd.close()
                    pdfPages = loadedPages
                    isRenderError = false
                } else {
                    isRenderError = true
                }
            } else {
                isRenderError = true
            }
        } catch (_: Exception) {
            isRenderError = true
        }
    }

    if (isRenderError || pdfPages.isEmpty()) {
        InAppDocumentSummary(file = file)
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            itemsIndexed(pdfPages) { index, bmp ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF Page ${index + 1}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Page ${index + 1} of ${pdfPages.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InAppAudioPlayer(file: UploadedFile) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(1) }
    var isPrepared by remember { mutableStateOf(false) }

    val mediaPlayer = remember { MediaPlayer() }

    DisposableEffect(file) {
        try {
            val targetUri = file.localUriString?.let { Uri.parse(it) } ?: Uri.parse(file.downloadUrl)
            mediaPlayer.setDataSource(context, targetUri)
            mediaPlayer.prepareAsync()
            mediaPlayer.setOnPreparedListener { mp ->
                durationMs = if (mp.duration > 0) mp.duration else 1
                isPrepared = true
            }
            mediaPlayer.setOnCompletionListener {
                isPlaying = false
                currentPosMs = 0
            }
        } catch (_: Exception) {
            isPrepared = false
        }

        onDispose {
            try {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            } catch (_: Exception) {}
        }
    }

    // Timer loop for audio position progress
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            try {
                if (mediaPlayer.isPlaying) {
                    currentPosMs = mediaPlayer.currentPosition
                }
            } catch (_: Exception) {}
            delay(200)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DocumentTypeBadge(fileType = DocumentType.AUDIO)

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = file.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Audio Progress Slider
        Slider(
            value = (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
            onValueChange = { percent ->
                if (isPrepared) {
                    val newPos = (percent * durationMs).toInt()
                    currentPosMs = newPos
                    mediaPlayer.seekTo(newPos)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatMs(currentPosMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatMs(durationMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Play / Pause Button
        IconButton(
            onClick = {
                if (isPrepared) {
                    if (isPlaying) {
                        mediaPlayer.pause()
                        isPlaying = false
                    } else {
                        mediaPlayer.start()
                        isPlaying = true
                    }
                }
            },
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Composable
fun InAppTextViewer(file: UploadedFile) {
    val context = LocalContext.current
    var textContent by remember { mutableStateOf("Reading file content...") }

    LaunchedEffect(file) {
        try {
            val uri = file.localUriString?.let { Uri.parse(it) }
            if (uri != null) {
                val text = if (uri.scheme == "file") {
                    val localFile = File(uri.path ?: "")
                    if (localFile.exists()) localFile.readText() else null
                } else {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                textContent = text ?: "Empty text file."
            } else {
                textContent = file.noteContent ?: "Text content stored locally on device."
            }
        } catch (_: Exception) {
            textContent = file.noteContent ?: "Text file preview: ${file.name}\nSize: ${file.formattedSize}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = textContent,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun InAppDocumentSummary(file: UploadedFile) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DocumentTypeBadge(fileType = file.documentType)

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = file.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (file.formattedSize.isNotEmpty()) {
            Text(
                text = "File Size: ${file.formattedSize}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Open in Local Device Document Viewer
        Button(
            onClick = {
                val uri = shareableUri(context, file)
                try {
                    requireNotNull(uri)
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, mimeTypeFor(file))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                    Toast.makeText(context, "No app on this phone can open this file", Toast.LENGTH_SHORT).show()
                }
            }
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open Local File",
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open with System Viewer")
        }
    }
}

/**
 * A link other apps are allowed to open. Files saved inside the app become content:// links through
 * the FileProvider (Android blocks file:// links), limited to this one file.
 */
private fun shareableUri(context: Context, file: UploadedFile): Uri? {
    val uri = file.localUriString?.let(Uri::parse)
        ?: file.downloadUrl.takeIf { it.startsWith("http") }?.let(Uri::parse)
        ?: return null
    return when (uri.scheme) {
        "file" -> try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(uri.path ?: return null))
        } catch (_: IllegalArgumentException) {
            null   // outside the folders listed in res/xml/file_paths.xml
        }
        else -> uri
    }
}

// Real type from the file extension, so the right app is offered (not always "PDF")
private fun mimeTypeFor(file: UploadedFile): String {
    val ext = file.name.substringAfterLast('.', "").lowercase()
        .ifBlank { file.localUriString?.substringAfterLast('.', "")?.lowercase().orEmpty() }
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
}

private fun formatMs(ms: Int): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}
