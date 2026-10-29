package com.scampy_hippos.deals.ui.documents

import com.scampy_hippos.deals.ui.notes.ShareWithTrustedUsersDialog
import com.scampy_hippos.deals.viewmodel.SharingViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalInspectionMode
import android.widget.Toast
import androidx.hilt.navigation.compose.hiltViewModel
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.rotate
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
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.scampy_hippos.deals.data.model.DocumentType
import com.scampy_hippos.deals.data.model.FileCategory
import com.scampy_hippos.deals.data.model.UploadedFile
import com.scampy_hippos.deals.ui.components.InAppFilePreviewDialog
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

enum class SortOption {
    DATE_NEWEST, DATE_OLDEST, NAME_AZ, NAME_ZA
}

enum class FileTypeCategory(val label: String) {
    PHOTOS("Photos"),
    DOCUMENTS("Documents"),
    AUDIO("Audio"),
    VIDEO("Video")
}

@Composable
fun DocumentUploadScreen(
    onBack: () -> Unit = {},
    onCoverBack: () -> Unit = {},
    uploadedFilesViewModel: UploadedFilesViewModel = hiltViewModel(),
    // Null in previews, where hiltViewModel() can't run
    sharingViewModel: SharingViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // ---- Sharing documents/photos with Trusted Users ----
    LaunchedEffect(Unit) { sharingViewModel?.startOwnerSide() }
    val myFileShares by (sharingViewModel?.myFileShares ?: remember { MutableStateFlow(emptyMap()) }).collectAsState()
    val shareTargets by (sharingViewModel?.shareTargets ?: remember { MutableStateFlow(emptyList()) }).collectAsState()
    val isSavingShare by (sharingViewModel?.isSaving ?: remember { MutableStateFlow(false) }).collectAsState()
    val shareMessage by (sharingViewModel?.message ?: remember { MutableStateFlow(null) }).collectAsState()
    var fileToShare by remember { mutableStateOf<UploadedFile?>(null) }

    LaunchedEffect(shareMessage) {
        shareMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            sharingViewModel?.clearMessage()
            fileToShare = null
        }
    }

    fileToShare?.let { file ->
        ShareWithTrustedUsersDialog(
            noteTitle = file.name,
            itemKind = if (file.category == FileCategory.PHOTO) "photo" else "file",
            trustedUsers = shareTargets,
            currentlySharedWith = myFileShares[file.id].orEmpty(),
            isSaving = isSavingShare,
            onSave = { selected -> sharingViewModel?.saveFileSharing(file, selected) },
            onDismiss = { if (!isSavingShare) fileToShare = null }
        )
    }

    val prefs = remember { context.getSharedPreferences("document_folders_prefs", Context.MODE_PRIVATE) }

    var showFullGallerySection by remember { mutableStateOf(false) }

    var folderList: List<String> by remember {
        mutableStateOf(
            try {
                prefs.getStringSet("folder_list", emptySet())?.toList() ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        )
    }
    var selectedFolder by remember { mutableStateOf("All Files") }
    var fileFolderMap: Map<String, String> by remember {
        mutableStateOf(
            try {
                prefs.getStringSet("file_folder_map", emptySet())?.associate {
                    val parts = it.split("|", limit = 2)
                    parts[0] to (if (parts.size > 1) parts[1] else "")
                } ?: emptyMap()
            } catch (_: Exception) {
                emptyMap()
            }
        )
    }

    fun saveFoldersAndMap(newFolders: List<String>, newMap: Map<String, String>) {
        folderList = newFolders
        fileFolderMap = newMap
        prefs.edit().apply {
            putStringSet("folder_list", newFolders.toSet())
            putStringSet("file_folder_map", newMap.entries.map { "${it.key}|${it.value}" }.toSet())
            apply()
        }
    }

    var currentSortOption by remember { mutableStateOf(SortOption.DATE_NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectedCategories by remember { mutableStateOf(setOf<FileTypeCategory>()) }

    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedFileIdsForBatch by remember { mutableStateOf(setOf<String>()) }
    var showBatchMoveDialog by remember { mutableStateOf(false) }

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderNameInput by remember { mutableStateOf("") }

    var showMoveFolderDialog by remember { mutableStateOf(false) }
    var fileToMove by remember { mutableStateOf<UploadedFile?>(null) }

    var hiddenThumbnails by remember { mutableStateOf(setOf<String>()) }
    var activePreviewFile by remember { mutableStateOf<UploadedFile?>(null) }

    var showRenameDialog by remember { mutableStateOf(false) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCategory by remember { mutableStateOf(FileCategory.PHOTO) }
    var pendingDocType by remember { mutableStateOf(DocumentType.PHOTO) }
    var pendingFileName by remember { mutableStateOf("") }
    var verifiedFileExtension by remember { mutableStateOf("") }

    val allUploadedFiles by uploadedFilesViewModel.uploadedFiles.collectAsState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val mimeType = context.contentResolver.getType(it) ?: "image/jpeg"
            verifiedFileExtension = when {
                mimeType.contains("png", ignoreCase = true) -> ".png"
                else -> ".jpg"
            }

            val (fileName, _) = getFileNameAndSize(context, it)
            val safeName = fileName ?: "photo_${System.currentTimeMillis()}$verifiedFileExtension"
            val nameWithoutExt = safeName.substringBeforeLast('.')

            val permanentPath = saveUriToInternalStorage(context, it, safeName)

            pendingUri = if (permanentPath != null) File(permanentPath).toUri() else it
            pendingCategory = FileCategory.PHOTO
            pendingDocType = DocumentType.PHOTO
            pendingFileName = nameWithoutExt
            showRenameDialog = true
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val mimeType = context.contentResolver.getType(it) ?: "video/mp4"
            verifiedFileExtension = when {
                mimeType.contains("webm", ignoreCase = true) -> ".webm"
                mimeType.contains("mkv", ignoreCase = true) -> ".mkv"
                mimeType.contains("3gp", ignoreCase = true) -> ".3gp"
                else -> ".mp4"
            }

            val (fileName, _) = getFileNameAndSize(context, it)
            val safeName = fileName ?: "video_${System.currentTimeMillis()}$verifiedFileExtension"
            val nameWithoutExt = safeName.substringBeforeLast('.')

            val permanentPath = saveUriToInternalStorage(context, it, safeName)

            pendingUri = if (permanentPath != null) File(permanentPath).toUri() else it
            pendingCategory = FileCategory.DOCUMENT
            pendingDocType = DocumentType.OTHER
            pendingFileName = nameWithoutExt
            showRenameDialog = true
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val mimeType = context.contentResolver.getType(it) ?: ""

            verifiedFileExtension = when {
                mimeType.contains("pdf", ignoreCase = true) -> ".pdf"
                mimeType.contains("audio/mpeg", ignoreCase = true) -> ".mp3"
                mimeType.contains("audio/mp4", ignoreCase = true) -> ".m4a"
                mimeType.contains("audio", ignoreCase = true) -> ".mp3"
                mimeType.contains("text", ignoreCase = true) -> ".txt"
                mimeType.contains("image", ignoreCase = true) -> ".jpg"
                mimeType.contains("video", ignoreCase = true) -> ".mp4"
                else -> {
                    val (fileName, _) = getFileNameAndSize(context, it)
                    val origExt = fileName?.substringAfterLast('.', "") ?: ""
                    if (origExt.isNotEmpty()) ".$origExt" else ""
                }
            }

            val (fileName, _) = getFileNameAndSize(context, it)
            val safeName = fileName ?: "document_${System.currentTimeMillis()}$verifiedFileExtension"
            val nameWithoutExt = safeName.substringBeforeLast('.')

            val permanentPath = saveUriToInternalStorage(context, it, safeName)

            val isImage = mimeType.contains("image", ignoreCase = true)
            val docType = when {
                isImage -> DocumentType.PHOTO
                mimeType.contains("pdf", ignoreCase = true) -> DocumentType.PDF
                mimeType.contains("text", ignoreCase = true) -> DocumentType.TXT
                mimeType.contains("audio", ignoreCase = true) -> DocumentType.AUDIO
                else -> DocumentType.OTHER
            }
            val cat = if (isImage) FileCategory.PHOTO else FileCategory.DOCUMENT

            pendingUri = if (permanentPath != null) File(permanentPath).toUri() else it
            pendingCategory = cat
            pendingDocType = docType
            pendingFileName = nameWithoutExt
            showRenameDialog = true
        }
    }

    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create New Folder", color = DarkPurple, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter folder name:", fontSize = 13.sp, color = DarkPurple.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newFolderNameInput,
                        onValueChange = { newFolderNameInput = it },
                        singleLine = true,
                        label = { Text("Folder Name") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newFolderNameInput.trim()
                        if (trimmed.isNotEmpty() && !folderList.contains(trimmed)) {
                            val updatedFolders = folderList + trimmed
                            saveFoldersAndMap(updatedFolders, fileFolderMap)
                            selectedFolder = trimmed
                        }
                        newFolderNameInput = ""
                        showCreateFolderDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        newFolderNameInput = ""
                        showCreateFolderDialog = false
                    }
                ) { Text("Cancel") }
            }
        )
    }

    if (showMoveFolderDialog && fileToMove != null) {
        AlertDialog(
            onDismissRequest = { showMoveFolderDialog = false },
            title = { Text("Move file", color = DarkPurple, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select a folder to move this file to:", fontSize = 13.sp, color = DarkPurple.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(12.dp))

                    if (folderList.isEmpty()) {
                        Text("No folders created yet. Click '+ Folder' first.", fontSize = 12.sp, color = DarkPurple.copy(alpha = 0.5f))
                    } else {
                        folderList.forEach { folderName ->
                            DropdownMenuItem(
                                text = { Text(folderName, fontWeight = FontWeight.Medium) },
                                onClick = {
                                    fileToMove?.let { file ->
                                        val updatedMap = fileFolderMap.toMutableMap().apply { this[file.id] = folderName }
                                        saveFoldersAndMap(folderList, updatedMap)
                                    }
                                    showMoveFolderDialog = false
                                    fileToMove = null
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showMoveFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBatchMoveDialog) {
        AlertDialog(
            onDismissRequest = { showBatchMoveDialog = false },
            title = { Text("Move Selected Files", color = DarkPurple, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select target folder for ${selectedFileIdsForBatch.size} files:", fontSize = 13.sp, color = DarkPurple.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(12.dp))

                    if (folderList.isEmpty()) {
                        Text("No folders created yet.", fontSize = 12.sp, color = DarkPurple.copy(alpha = 0.5f))
                    } else {
                        folderList.forEach { folderName ->
                            DropdownMenuItem(
                                text = { Text(folderName, fontWeight = FontWeight.Medium) },
                                onClick = {
                                    val updatedMap = fileFolderMap.toMutableMap()
                                    selectedFileIdsForBatch.forEach { id ->
                                        updatedMap[id] = folderName
                                    }
                                    saveFoldersAndMap(folderList, updatedMap)
                                    showBatchMoveDialog = false
                                    isMultiSelectMode = false
                                    selectedFileIdsForBatch = emptySet()
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showBatchMoveDialog = false }) { Text("Cancel") }
            }
        )
    }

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
                                val baseName = if (pendingFileName.isBlank()) "File_${System.currentTimeMillis()}" else pendingFileName.trim()
                                val cleanBaseName = baseName.substringBeforeLast('.')
                                val finalName = if (verifiedFileExtension.isNotEmpty()) {
                                    "$cleanBaseName$verifiedFileExtension"
                                } else {
                                    baseName
                                }

                                val (_, fileSize) = getFileNameAndSize(context, savedFileUri)
                                val newFile = UploadedFile(
                                    name = finalName,
                                    category = pendingCategory,
                                    documentType = pendingDocType,
                                    localUriString = savedFileUri.toString(),
                                    downloadUrl = savedFileUri.toString(),
                                    formattedSize = fileSize ?: "",
                                    timestamp = System.currentTimeMillis()
                                )
                                uploadedFilesViewModel.saveFile(newFile)

                                if (selectedFolder != "All Files") {
                                    val updatedMap = fileFolderMap.toMutableMap().apply { this[newFile.id] = selectedFolder }
                                    saveFoldersAndMap(folderList, updatedMap)
                                }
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

    val recentFive = allUploadedFiles.sortedByDescending { it.timestamp }.take(5)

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
                                UploadActionButton(
                                    label = "Photo",
                                    icon = Icons.Outlined.Image,
                                    onClick = { photoPickerLauncher.launch("image/*") }
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                UploadActionButton(
                                    label = "Video",
                                    icon = Icons.Outlined.Movie,
                                    onClick = { videoPickerLauncher.launch("video/*") }
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                UploadActionButton(
                                    label = "Document",
                                    icon = Icons.Outlined.Description,
                                    onClick = { documentPickerLauncher.launch(arrayOf("application/pdf", "text/plain", "audio/*", "video/*", "*/*")) }
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            UploadActionButton(
                                label = "All files",
                                icon = Icons.Outlined.CloudUpload,
                                onClick = { documentPickerLauncher.launch(arrayOf("*/*")) }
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
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(if (showFullGallerySection) 90f else 0f)
                                )
                            }
                        }
                    }
                }

                // Expandable Full Gallery Section
                if (showFullGallerySection) {
                    item(span = { GridItemSpan(6) }) {
                        Column(modifier = Modifier.fillMaxWidth()) {

                            // Folder Filter Row Bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { showCreateFolderDialog = true },
                                    modifier = Modifier.height(36.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ChipGreen, contentColor = Navy),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "New Folder",
                                        tint = Navy,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Folder", fontSize = 12.sp, color = Navy)
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    item {
                                        Surface(
                                            modifier = Modifier.clickable { selectedFolder = "All Files" },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selectedFolder == "All Files") AccentPurple else SoftPurple.copy(alpha = 0.5f)
                                        ) {
                                            Text(
                                                text = "All Files",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Navy,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                    items(folderList) { folderName ->
                                        FolderChip(
                                            name = folderName,
                                            isSelected = selectedFolder == folderName,
                                            onClick = { selectedFolder = folderName }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Category Types, Sort, and Select Buttons in the same horizontal area
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Category Chips on the left/center
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Types:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Navy.copy(alpha = 0.7f))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        items(FileTypeCategory.values()) { category ->
                                            val isCatSelected = selectedCategories.contains(category)
                                            Surface(
                                                modifier = Modifier.clickable {
                                                    selectedCategories = if (isCatSelected) {
                                                        selectedCategories - category
                                                    } else {
                                                        selectedCategories + category
                                                    }
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isCatSelected) DarkPurple else ChipGreen
                                            ) {
                                                Text(
                                                    text = category.label,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isCatSelected) Color.White else Navy,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Sort & Select Buttons on the right side
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    // Sort Menu Button
                                    Box {
                                        IconButton(
                                            onClick = { showSortMenu = true },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                                contentDescription = "Sort Options",
                                                tint = Navy,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showSortMenu,
                                            onDismissRequest = { showSortMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Date: Newest First", fontWeight = if (currentSortOption == SortOption.DATE_NEWEST) FontWeight.Bold else FontWeight.Normal) },
                                                onClick = { currentSortOption = SortOption.DATE_NEWEST; showSortMenu = false }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Date: Oldest First", fontWeight = if (currentSortOption == SortOption.DATE_OLDEST) FontWeight.Bold else FontWeight.Normal) },
                                                onClick = { currentSortOption = SortOption.DATE_OLDEST; showSortMenu = false }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Alphabetical: A to Z", fontWeight = if (currentSortOption == SortOption.NAME_AZ) FontWeight.Bold else FontWeight.Normal) },
                                                onClick = { currentSortOption = SortOption.NAME_AZ; showSortMenu = false }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Alphabetical: Z to A", fontWeight = if (currentSortOption == SortOption.NAME_ZA) FontWeight.Bold else FontWeight.Normal) },
                                                onClick = { currentSortOption = SortOption.NAME_ZA; showSortMenu = false }
                                            )
                                        }
                                    }

                                    // Multi-Select Pill Button
                                    Surface(
                                        modifier = Modifier
                                            .shadow(
                                                elevation = if (isMultiSelectMode) 4.dp else 2.dp,
                                                shape = RoundedCornerShape(20.dp)
                                            )
                                            .clickable {
                                                isMultiSelectMode = !isMultiSelectMode
                                                if (!isMultiSelectMode) selectedFileIdsForBatch = emptySet()
                                            },
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (isMultiSelectMode) DarkPurple else Color(0xFFF0E5FD)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (isMultiSelectMode) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                                contentDescription = "Select Mode",
                                                tint = if (isMultiSelectMode) AccentPurple else DarkPurple,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isMultiSelectMode) "Selecting" else "Select",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isMultiSelectMode) Color.White else DarkPurple
                                            )
                                        }
                                    }
                                }
                            }

                            // Batch Move Floating Header when items are selected
                            AnimatedVisibility(
                                visible = isMultiSelectMode && selectedFileIdsForBatch.isNotEmpty(),
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Column {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .shadow(2.dp, RoundedCornerShape(12.dp)),
                                        shape = RoundedCornerShape(12.dp),
                                        color = SoftPurple
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .background(Purple, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "${selectedFileIdsForBatch.size}",
                                                        color = Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "items chosen",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Navy
                                                )
                                            }
                                            Button(
                                                onClick = { showBatchMoveDialog = true },
                                                modifier = Modifier.height(32.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Purple),
                                                contentPadding = PaddingValues(horizontal = 12.dp)
                                            ) {
                                                Text("Move to Folder", fontSize = 11.sp, color = Color.White)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Filter and Sort files
                            val galleryFiles = allUploadedFiles.filter { file ->
                                val folderMatch = if (selectedFolder == "All Files") {
                                    true
                                } else {
                                    fileFolderMap[file.id] == selectedFolder
                                }

                                val typeMatch = if (selectedCategories.isEmpty()) {
                                    true
                                } else {
                                    selectedCategories.any { cat ->
                                        when (cat) {
                                            FileTypeCategory.PHOTOS -> file.category == FileCategory.PHOTO || file.documentType == DocumentType.PHOTO
                                            FileTypeCategory.DOCUMENTS -> file.documentType == DocumentType.PDF || file.documentType == DocumentType.TXT
                                            FileTypeCategory.AUDIO -> file.documentType == DocumentType.AUDIO
                                            FileTypeCategory.VIDEO -> file.localUriString?.contains("video", ignoreCase = true) == true
                                        }
                                    }
                                }

                                folderMatch && typeMatch
                            }.let { list ->
                                when (currentSortOption) {
                                    SortOption.DATE_NEWEST -> list.sortedByDescending { it.timestamp }
                                    SortOption.DATE_OLDEST -> list.sortedBy { it.timestamp }
                                    SortOption.NAME_AZ -> list.sortedBy { it.name.lowercase() }
                                    SortOption.NAME_ZA -> list.sortedByDescending { it.name.lowercase() }
                                }
                            }

                            if (galleryFiles.isEmpty()) {
                                Text(
                                    text = "No files match current filters",
                                    fontSize = 13.sp,
                                    color = Navy.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    galleryFiles.forEach { file ->
                                        FullGalleryFileRow(
                                            file = file,
                                            currentFolder = fileFolderMap[file.id],
                                            isThumbnailHidden = hiddenThumbnails.contains(file.id),
                                            isMultiSelectMode = isMultiSelectMode,
                                            isSelectedForBatch = selectedFileIdsForBatch.contains(file.id),
                                            onToggleBatchSelect = {
                                                selectedFileIdsForBatch = if (selectedFileIdsForBatch.contains(file.id)) {
                                                    selectedFileIdsForBatch - file.id
                                                } else {
                                                    selectedFileIdsForBatch + file.id
                                                }
                                            },
                                            onToggleThumbnail = {
                                                hiddenThumbnails = if (hiddenThumbnails.contains(file.id)) {
                                                    hiddenThumbnails - file.id
                                                } else {
                                                    hiddenThumbnails + file.id
                                                }
                                            },
                                            onMoveToFolder = {
                                                fileToMove = file
                                                showMoveFolderDialog = true
                                            },
                                            onPreview = { activePreviewFile = file },
                                            onShare = { fileToShare = file },
                                            onDelete = {
                                                uploadedFilesViewModel.deleteFile(file.id)
                                                sharingViewModel?.onFileDeleted(file.id)
                                                if (fileFolderMap.containsKey(file.id)) {
                                                    val updatedMap = fileFolderMap.toMutableMap().apply { remove(file.id) }
                                                    saveFoldersAndMap(folderList, updatedMap)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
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
                            isThumbnailHidden = hiddenThumbnails.contains(file.id),
                            onToggleThumbnail = {
                                hiddenThumbnails = if (hiddenThumbnails.contains(file.id)) {
                                    hiddenThumbnails - file.id
                                } else {
                                    hiddenThumbnails + file.id
                                }
                            },
                            onMoveToFolder = {
                                fileToMove = file
                                showMoveFolderDialog = true
                            },
                            onPreview = { activePreviewFile = file },
                            onShare = { fileToShare = file },
                            onDelete = {
                                uploadedFilesViewModel.deleteFile(file.id)
                                sharingViewModel?.onFileDeleted(file.id)
                                if (fileFolderMap.containsKey(file.id)) {
                                    val updatedMap = fileFolderMap.toMutableMap().apply { remove(file.id) }
                                    saveFoldersAndMap(folderList, updatedMap)
                                }
                            }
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
            onDismiss = { activePreviewFile = null },
            onUpdateComment = { id, comment ->
                uploadedFilesViewModel.updateComment(id, comment)
            }
        )
    }
}

@Composable
private fun FolderChip(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) AccentPurple else SoftPurple.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Filled.Folder else Icons.Outlined.Folder,
                contentDescription = name,
                modifier = Modifier.size(16.dp),
                tint = if (isSelected) Color.White else Navy
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isSelected) Color.White else Navy
            )
        }
    }
}

@Composable
private fun FullGalleryFileRow(
    file: UploadedFile,
    currentFolder: String?,
    isThumbnailHidden: Boolean,
    isMultiSelectMode: Boolean,
    isSelectedForBatch: Boolean,
    onToggleBatchSelect: () -> Unit,
    onToggleThumbnail: () -> Unit,
    onMoveToFolder: () -> Unit,
    onPreview: () -> Unit,
    onShare: () -> Unit = {},
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val formattedDate = remember(file.timestamp) {
        SimpleDateFormat("MMM d, yyyy, h:mm a", Locale.getDefault()).format(Date(file.timestamp))
    }

    val isVideo = file.localUriString?.contains("video", ignoreCase = true) == true
    val fileIcon = when {
        isVideo -> Icons.Outlined.Movie
        file.documentType == DocumentType.PHOTO -> Icons.Outlined.Image
        file.documentType == DocumentType.AUDIO -> Icons.AutoMirrored.Outlined.VolumeUp
        file.documentType == DocumentType.PDF -> Icons.Outlined.Description
        file.documentType == DocumentType.TXT -> Icons.Outlined.Description
        else -> Icons.Outlined.Movie
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(14.dp))
            .clickable {
                if (isMultiSelectMode) onToggleBatchSelect() else onPreview()
            },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F7FD))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Multi-select checkmark indicator
                if (isMultiSelectMode) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isSelectedForBatch) Purple else Color.LightGray.copy(alpha = 0.5f))
                            .clickable { onToggleBatchSelect() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelectedForBatch) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }

                // Thumbnail or Icon Box
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PaleMint),
                    contentAlignment = Alignment.Center
                ) {
                    if (file.category == FileCategory.PHOTO && !file.localUriString.isNullOrEmpty() && !isThumbnailHidden) {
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
                            tint = IconTeal,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = file.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Navy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formattedDate,
                            fontSize = 11.sp,
                            color = Navy.copy(alpha = 0.6f)
                        )
                        if (!currentFolder.isNullOrEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "• $currentFolder",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DarkPurple
                            )
                        }
                    }
                }
            }

            // Three-dot Options Menu
            if (!isMultiSelectMode) {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = Navy
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (file.category == FileCategory.PHOTO) {
                            DropdownMenuItem(
                                text = { Text(if (isThumbnailHidden) "Show Thumbnail" else "Hide Thumbnail") },
                                onClick = {
                                    menuExpanded = false
                                    onToggleThumbnail()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Move to Folder") },
                            onClick = {
                                menuExpanded = false
                                onMoveToFolder()
                            }
                        )
                        if (file.category != FileCategory.NOTE) {
                            DropdownMenuItem(
                                text = { Text("Share with trusted users") },
                                onClick = {
                                    menuExpanded = false
                                    onShare()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete", color = Color.Red) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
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
    isThumbnailHidden: Boolean,
    onToggleThumbnail: () -> Unit,
    onMoveToFolder: () -> Unit,
    onPreview: () -> Unit,
    onShare: () -> Unit = {},
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val formattedDate = remember(file.timestamp) {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(file.timestamp))
    }

    val isVideo = file.localUriString?.contains("video", ignoreCase = true) == true
    val fileIcon = when {
        isVideo -> Icons.Outlined.Movie
        file.documentType == DocumentType.PHOTO -> Icons.Outlined.Image
        file.documentType == DocumentType.AUDIO -> Icons.AutoMirrored.Outlined.VolumeUp
        file.documentType == DocumentType.PDF -> Icons.Outlined.Description
        file.documentType == DocumentType.TXT -> Icons.Outlined.Description
        else -> Icons.Outlined.Movie
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isLarge) 115.dp else 125.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onPreview)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Centered Container for Icon or Thumbnail
                Box(
                    modifier = Modifier
                        .height(if (isLarge) 60.dp else 52.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (file.category == FileCategory.PHOTO && !file.localUriString.isNullOrEmpty() && !isThumbnailHidden) {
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
                            modifier = Modifier
                                .size(if (isLarge) 52.dp else 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Icon(
                            imageVector = fileIcon,
                            contentDescription = file.name,
                            modifier = Modifier.size(42.dp),
                            tint = contentColor
                        )
                    }
                }

                // File Details Label
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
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

            // Options Menu button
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
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = contentColor.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (file.category == FileCategory.PHOTO) {
                        DropdownMenuItem(
                            text = { Text(if (isThumbnailHidden) "Show Thumbnail" else "Hide Thumbnail") },
                            onClick = {
                                menuExpanded = false
                                onToggleThumbnail()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Move to Folder") },
                        onClick = {
                            menuExpanded = false
                            onMoveToFolder()
                        }
                    )
                    if (file.category != FileCategory.NOTE) {
                        DropdownMenuItem(
                            text = { Text("Share with trusted users") },
                            onClick = {
                                menuExpanded = false
                                onShare()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Delete", color = Color.Red) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun UploadActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Surface(
        modifier = Modifier
            .shadow(elevation = 3.dp, shape = RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(12.dp),
        color = if (isPressed) AccentPurple else ChipGreen
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(18.dp),
                tint = if (isPressed) Color.White else Navy
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (isPressed) Color.White else Navy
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
    try {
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
    } catch (_: Exception) {
    }
    return Pair(name, sizeStr)
}

// hiltViewModel() can't run in previews, so the preview builds its ViewModel by hand
@Suppress("ViewModelConstructorInComposable")
@Preview(showBackground = true, showSystemUi = false)
@Composable
@Suppress("ViewModelConstructorInComposable")
fun DocumentUploadScreenPreview() {
    DEALSTheme {
        DocumentUploadScreen(onBack = {}, onCoverBack = {}, uploadedFilesViewModel = UploadedFilesViewModel())
    }
}