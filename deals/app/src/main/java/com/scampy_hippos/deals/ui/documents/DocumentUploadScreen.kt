package com.scampy_hippos.deals.ui.documents

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.scampy_hippos.deals.data.model.DocumentType
import com.scampy_hippos.deals.data.model.FileCategory
import com.scampy_hippos.deals.data.model.UploadedFile
import com.scampy_hippos.deals.data.repository.UploadedFileRepository
import com.scampy_hippos.deals.ui.components.InAppFilePreviewDialog
import com.scampy_hippos.deals.ui.components.UploadedFilesSection
import com.scampy_hippos.deals.ui.theme.DEALSTheme
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.viewmodel.UploadedFilesViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val LavenderHeader = Color(0xFFE2D5F8)
private val DarkPurple = Color(0xFF343063)
private val AccentPurple = Color(0xFFC9A8EE)
private val SoftPurple = Color(0xFFE5CEF7)
private val ChipGreen = Color(0xFFC7E3D4)
private val IconTeal = Color(0xFF457B7A)

@Composable
fun DocumentUploadScreen(
    onBack: () -> Unit = {},          // Goes back to Secure Home page
    onCoverBack: () -> Unit = {},     // Goes back to Cover page
    uploadedFilesViewModel: UploadedFilesViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { UploadedFileRepository(context) }

    var selectedFilter by remember { mutableStateOf("") }
    var showFullGallerySection by remember { mutableStateOf(false) }

    // Active Preview File State for the In-App Preview Dialog
    var activePreviewFile by remember { mutableStateOf<UploadedFile?>(null) }

    // Rename Dialog States
    var showRenameDialog by remember { mutableStateOf(false) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCategory by remember { mutableStateOf(FileCategory.PHOTO) }
    var pendingDocType by remember { mutableStateOf(DocumentType.PHOTO) }
    var pendingFileName by remember { mutableStateOf("") }

    val allUploadedFiles by uploadedFilesViewModel.uploadedFiles.collectAsState()

    // Photo picker launcher (Copies file directly to internal storage)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val (fileName, _) = getFileNameAndSize(context, it)
            val safeName = fileName ?: "photo_${System.currentTimeMillis()}.jpg"
            val permanentPath = saveUriToInternalStorage(context, it, safeName)

            pendingUri = if (permanentPath != null) Uri.fromFile(File(permanentPath)) else it
            pendingCategory = FileCategory.PHOTO
            pendingDocType = DocumentType.PHOTO
            pendingFileName = safeName
            showRenameDialog = true
        }
    }

    // Document picker launcher (Copies file directly to internal storage)
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val (fileName, _) = getFileNameAndSize(context, it)
            val safeName = fileName ?: "document_${System.currentTimeMillis()}"
            val permanentPath = saveUriToInternalStorage(context, it, safeName)
            val mimeType = context.contentResolver.getType(it) ?: ""
            val docType = when {
                mimeType.contains("pdf", ignoreCase = true) -> DocumentType.PDF
                mimeType.contains("text", ignoreCase = true) -> DocumentType.TXT
                mimeType.contains("audio", ignoreCase = true) -> DocumentType.AUDIO
                else -> DocumentType.OTHER
            }

            pendingUri = if (permanentPath != null) Uri.fromFile(File(permanentPath)) else it
            pendingCategory = FileCategory.DOCUMENT
            pendingDocType = docType
            pendingFileName = safeName
            showRenameDialog = true
        }
    }

    // Rename Dialog Prompt
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Name Your Upload", color = DarkPurple, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter a custom name for your uploaded file:", fontSize = 13.sp, color = DarkPurple.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = pendingFileName,
                        onValueChange = { pendingFileName = it },
                        singleLine = true,
                        label = { Text("File Name") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRenameDialog = false
                        pendingUri?.let { savedFileUri ->
                            scope.launch {
                                val (_, fileSize) = getFileNameAndSize(context, savedFileUri)
                                val finalName = if (pendingFileName.isBlank()) "File_${System.currentTimeMillis()}" else pendingFileName
                                val newFile = UploadedFile(
                                    name = finalName,
                                    category = pendingCategory,
                                    documentType = pendingDocType,
                                    localUriString = savedFileUri.toString(), // CRITICAL: Save permanent internal file URI!
                                    downloadUrl = savedFileUri.toString(),
                                    formattedSize = fileSize ?: "",
                                    timestamp = System.currentTimeMillis()
                                )
                                repository.saveUploadedFile(newFile)
                            }
                        }
                        pendingUri = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showRenameDialog = false
                        pendingUri = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    val filteredFiles = when (selectedFilter) {
        "Photo" -> allUploadedFiles.filter { it.category == FileCategory.PHOTO }
        "Document" -> allUploadedFiles.filter { it.category == FileCategory.DOCUMENT }
        else -> allUploadedFiles
    }

    val recentFive = filteredFiles.sortedByDescending { it.timestamp }.take(5)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Header Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(bottomEnd = 120.dp)),
                color = LavenderHeader,
                shape = RoundedCornerShape(bottomEnd = 120.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(12.dp, RoundedCornerShape(14.dp))
                            .background(Purple, RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Secure Home",
                            tint = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(24.dp))

                    Text(
                        text = "Files",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy
                    )
                }
            }

            // Scrollable Grid Layout
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 90.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Upload Box
                item(span = { GridItemSpan(6) }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(elevation = 8.dp, shape = RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = PaleMint)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = "Upload",
                                modifier = Modifier.size(54.dp),
                                tint = Navy
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Upload your files here",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                color = Navy
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                FilterChipItem(
                                    label = "Photo",
                                    icon = Icons.Outlined.Image,
                                    isSelected = selectedFilter == "Photo",
                                    onClick = {
                                        selectedFilter = "Photo"
                                        photoPickerLauncher.launch("image/*")
                                    }
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                FilterChipItem(
                                    label = "Document",
                                    icon = Icons.Outlined.Description,
                                    isSelected = selectedFilter == "Document",
                                    onClick = {
                                        selectedFilter = "Document"
                                        documentPickerLauncher.launch(arrayOf("application/pdf", "text/plain", "audio/*", "*/*"))
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            FilterChipItem(
                                label = "All files",
                                icon = Icons.Outlined.CloudUpload,
                                isSelected = selectedFilter == "All",
                                onClick = { selectedFilter = "All" }
                            )
                        }
                    }
                }

                // Banner
                item(span = { GridItemSpan(6) }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp))
                            .clickable { showFullGallerySection = !showFullGallerySection },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AccentPurple)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "My Gallery & Documents",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = Navy
                            )

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Navy, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Go",
                                    tint = AccentPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Expandable Full Gallery Section
                if (showFullGallerySection) {
                    item(span = { GridItemSpan(6) }) {
                        UploadedFilesSection(viewModel = uploadedFilesViewModel)
                    }
                }

                // Section Title
                item(span = { GridItemSpan(6) }) {
                    Text(
                        text = "Recently uploaded",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }

                // Empty State vs Grid
                if (recentFive.isEmpty()) {
                    item(span = { GridItemSpan(6) }) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp)),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudUpload,
                                    contentDescription = "No Files",
                                    modifier = Modifier.size(48.dp),
                                    tint = DarkPurple.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Upload files to see your most recent",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = DarkPurple.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = recentFive,
                        key = { _, file -> file.id },
                        span = { index, _ -> GridItemSpan(if (index < 2) 3 else 2) }
                    ) { index, file ->
                        val (cardBg, contentColor) = getPlacementStyle(index)

                        FileCardItem(
                            file = file,
                            cardBg = cardBg,
                            contentColor = contentColor,
                            isLarge = index < 2,
                            onPreview = { activePreviewFile = file },
                            onDelete = { uploadedFilesViewModel.deleteFile(file.id) }
                        )
                    }
                }
            }
        }

        // Floating Close Button
        FloatingActionButton(
            onClick = onCoverBack,
            containerColor = Purple,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .size(56.dp)
                .shadow(elevation = 8.dp, shape = CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Back to Cover Page"
            )
        }
    }

    // Trigger In-App Preview Dialog when clicked
    activePreviewFile?.let { file ->
        InAppFilePreviewDialog(
            file = file,
            onDismiss = { activePreviewFile = null }
        )
    }
}

@Composable
private fun getPlacementStyle(index: Int): Pair<Color, Color> {
    return when (index) {
        0 -> Pair(PaleMint, IconTeal)
        1 -> Pair(SoftPurple, DarkPurple)
        2 -> Pair(Purple, Color.White)
        3 -> Pair(SoftPurple, DarkPurple)
        4 -> Pair(PaleMint, IconTeal)
        else -> Pair(PaleMint, IconTeal)
    }
}

@Composable
private fun FileCardItem(
    file: UploadedFile,
    cardBg: Color,
    contentColor: Color,
    isLarge: Boolean,
    onPreview: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val formattedDate = remember(file.timestamp) {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(file.timestamp))
    }

    val fileIcon = when (file.documentType) {
        DocumentType.PHOTO -> Icons.Outlined.Image
        DocumentType.AUDIO -> Icons.AutoMirrored.Outlined.VolumeUp
        DocumentType.PDF, DocumentType.TXT -> Icons.Outlined.Description
        else -> Icons.Outlined.Movie
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isLarge) 140.dp else 130.dp)
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(18.dp))
            .clickable(onClick = onPreview),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {

            // Top-Right Options Menu (...) button
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
            ) {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "Options",
                        tint = contentColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Delete", color = Color.Red) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Thumbnail or Fallback Icon Box
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (file.category == FileCategory.PHOTO && !file.localUriString.isNullOrEmpty()) {
                        val imageModel = remember(file.localUriString) {
                            if (file.localUriString.startsWith("file://")) {
                                File(Uri.parse(file.localUriString).path ?: "")
                            } else if (file.localUriString.startsWith("/")) {
                                File(file.localUriString)
                            } else {
                                file.localUriString
                            }
                        }

                        AsyncImage(
                            model = imageModel,
                            contentDescription = file.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = fileIcon,
                            contentDescription = file.name,
                            modifier = Modifier.size(if (isLarge) 52.dp else 38.dp),
                            tint = contentColor
                        )
                    }
                }

                // File Details Label
                Column {
                    Text(
                        text = file.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formattedDate,
                        fontSize = 10.sp,
                        color = contentColor.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .shadow(elevation = 3.dp, shape = RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) AccentPurple else ChipGreen
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(18.dp),
                tint = if (isSelected) Color.White else Navy
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (isSelected) Color.White else Navy
            )
        }
    }
}

fun saveUriToInternalStorage(context: Context, uri: Uri, defaultName: String): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val file = File(context.filesDir, "file_${System.currentTimeMillis()}_$defaultName")
        val outputStream = FileOutputStream(file)
        inputStream?.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

private fun getFileNameAndSize(context: Context, uri: Uri): Pair<String?, String?> {
    var name: String? = null
    var sizeStr: String? = null
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
            if (nameIndex != -1) name = cursor.getString(nameIndex)
            if (sizeIndex != -1) {
                val bytes = cursor.getLong(sizeIndex)
                sizeStr = when {
                    bytes > 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024f * 1024f))
                    bytes > 1024 -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1024f)
                    else -> "$bytes B"
                }
            }
        }
    }
    return Pair(name, sizeStr)
}

@Preview(showBackground = true, showSystemUi = false)
@Composable
fun DocumentUploadScreenPreview() {
    DEALSTheme {
        DocumentUploadScreen(onBack = {}, onCoverBack = {})
    }
}