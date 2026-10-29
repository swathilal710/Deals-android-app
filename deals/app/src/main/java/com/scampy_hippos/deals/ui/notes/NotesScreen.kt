package com.scampy_hippos.deals.ui.notes

import com.scampy_hippos.deals.viewmodel.SharingViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.hilt.navigation.compose.hiltViewModel
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Folder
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.data.model.DocumentType
import com.scampy_hippos.deals.data.model.FileCategory
import com.scampy_hippos.deals.data.model.UploadedFile
import com.scampy_hippos.deals.ui.components.InAppFilePreviewDialog
import com.scampy_hippos.deals.ui.documents.SortOption
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.viewmodel.UploadedFilesViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val LavenderHeader = Color(0xFFE2D5F8)
private val DarkPurple = Color(0xFF343063)
private val AccentPurple = Color(0xFFC9A8EE)
private val SoftPurple = Color(0xFFE5CEF7)
private val ChipGreen = Color(0xFFC7E3D4)

@Composable
fun NotesScreen(
    onBack: () -> Unit = {},
    onCoverBack: () -> Unit = {},
    uploadedFilesViewModel: UploadedFilesViewModel = hiltViewModel(),
    // Null in previews, where hiltViewModel() can't run
    sharingViewModel: SharingViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // ---- Sharing notes with Trusted Users ----
    LaunchedEffect(Unit) { sharingViewModel?.startOwnerSide() }
    val myShares by (sharingViewModel?.myShares ?: remember { MutableStateFlow(emptyMap()) }).collectAsState()
    val shareTargets by (sharingViewModel?.shareTargets ?: remember { MutableStateFlow(emptyList()) }).collectAsState()
    val isSavingShare by (sharingViewModel?.isSaving ?: remember { MutableStateFlow(false) }).collectAsState()
    val shareMessage by (sharingViewModel?.message ?: remember { MutableStateFlow(null) }).collectAsState()
    var noteToShare by remember { mutableStateOf<UploadedFile?>(null) }

    LaunchedEffect(shareMessage) {
        shareMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            sharingViewModel?.clearMessage()
            noteToShare = null
        }
    }

    noteToShare?.let { note ->
        ShareWithTrustedUsersDialog(
            noteTitle = note.name,
            trustedUsers = shareTargets,
            currentlySharedWith = myShares[note.id].orEmpty(),
            isSaving = isSavingShare,
            onSave = { selected -> sharingViewModel?.saveSharing(note, selected) },
            onDismiss = { noteToShare = null }
        )
    }

    fun deleteNote(note: UploadedFile) {
        uploadedFilesViewModel.deleteFile(note.id)
        sharingViewModel?.onNoteDeleted(note.id)   // remove any shared copies too
    }

    val prefs = remember { context.getSharedPreferences("notes_folders_prefs", Context.MODE_PRIVATE) }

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
    var selectedFolder by remember { mutableStateOf("All Notes") }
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

    var noteTitleInput by remember { mutableStateOf("") }
    var noteBodyInput by remember { mutableStateOf("") }

    var searchQuery by remember { mutableStateOf("") }
    var currentSortOption by remember { mutableStateOf(SortOption.DATE_NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderNameInput by remember { mutableStateOf("") }

    var showMoveFolderDialog by remember { mutableStateOf(false) }
    var fileToMove by remember { mutableStateOf<UploadedFile?>(null) }

    var activePreviewFile by remember { mutableStateOf<UploadedFile?>(null) }

    val allUploadedFiles by uploadedFilesViewModel.uploadedFiles.collectAsState()
    val allNotes = remember(allUploadedFiles) {
        allUploadedFiles.filter { it.category == FileCategory.NOTE || it.noteContent != null }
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
            title = { Text("Move Note", color = DarkPurple, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select a folder to move this note to:", fontSize = 13.sp, color = DarkPurple.copy(alpha = 0.7f))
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

    val recentNotes = allNotes.sortedByDescending { it.timestamp }.take(5)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Header Bar (matching DocumentUploadScreen style)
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
                        text = "Notes",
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

                // Write Note Composer Box (styled like Upload Box in DocumentUploadScreen)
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.NoteAdd,
                                    contentDescription = "Write Note",
                                    modifier = Modifier.size(28.dp),
                                    tint = Navy
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Write a New Note",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Navy
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = noteTitleInput,
                                onValueChange = { noteTitleInput = it },
                                label = { Text("Note Title (e.g. Shopping List)", color = Navy) }, // Add color = Navy here
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Navy,
                                    unfocusedTextColor = Navy,
                                    focusedLabelColor = Navy,
                                    unfocusedLabelColor = Navy.copy(alpha = 0.6f),
                                    focusedBorderColor = Navy,
                                    unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = noteBodyInput,
                                onValueChange = { noteBodyInput = it },
                                label = { Text("Write note details here...", color = Navy) }, // Add color = Navy here
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Navy,
                                    unfocusedTextColor = Navy,
                                    focusedLabelColor = Navy,
                                    unfocusedLabelColor = Navy.copy(alpha = 0.6f),
                                    focusedBorderColor = Navy,
                                    unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    if (noteBodyInput.isBlank()) {
                                        Toast.makeText(context, "Please write note content", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }

                                    val now = System.currentTimeMillis()
                                    val timeString = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(now))
                                    val displayTitle = if (noteTitleInput.isNotBlank()) noteTitleInput.trim() else "Note • $timeString"

                                    val newNote = UploadedFile(
                                        name = displayTitle,
                                        downloadUrl = "https://example.com/notes/${UUID.randomUUID()}",
                                        localUriString = null,
                                        noteContent = noteBodyInput.trim(),
                                        category = FileCategory.NOTE,
                                        documentType = DocumentType.TXT,
                                        formattedSize = "${noteBodyInput.trim().length} chars",
                                        timestamp = now
                                    )

                                    scope.launch {
                                        uploadedFilesViewModel.saveFile(newNote)
                                        if (selectedFolder != "All Notes") {
                                            val updatedMap = fileFolderMap.toMutableMap().apply { this[newNote.id] = selectedFolder }
                                            saveFoldersAndMap(folderList, updatedMap)
                                        }
                                    }

                                    Toast.makeText(context, "Note saved!", Toast.LENGTH_SHORT).show()
                                    noteTitleInput = ""
                                    noteBodyInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Navy),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = "Save Note",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Save Note to My App", color = Color.White, fontWeight = FontWeight.Bold)
                            }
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
                                text = "My Saved Notes",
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

                // Expandable Full Notes List Section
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
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "New Folder",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Folder", fontSize = 12.sp)
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    item {
                                        Surface(
                                            modifier = Modifier.clickable { selectedFolder = "All Notes" },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selectedFolder == "All Notes") AccentPurple else SoftPurple.copy(alpha = 0.5f)
                                        ) {
                                            Text(
                                                text = "All Notes",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (selectedFolder == "All Notes") Color.White else Navy,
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

                            Spacer(modifier = Modifier.height(6.dp))

                            // Search Bar
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search notes...", color = Navy.copy(alpha = 0.5f)) },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = Navy)
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Navy,
                                    unfocusedTextColor = Navy,
                                    focusedBorderColor = Navy,
                                    unfocusedBorderColor = Navy.copy(alpha = 0.3f),
                                    focusedContainerColor = Color(0xFFF8F8F8),
                                    unfocusedContainerColor = Color(0xFFF8F8F8)
                                )
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Filtered Notes
                            val galleryNotes = allNotes.filter { note ->
                                val folderMatch = if (selectedFolder == "All Notes") true else fileFolderMap[note.id] == selectedFolder
                                val searchMatch = searchQuery.isBlank() ||
                                        note.name.contains(searchQuery, ignoreCase = true) ||
                                        (note.noteContent?.contains(searchQuery, ignoreCase = true) ?: false)
                                folderMatch && searchMatch
                            }.let { list ->
                                when (currentSortOption) {
                                    SortOption.DATE_NEWEST -> list.sortedByDescending { it.timestamp }
                                    SortOption.DATE_OLDEST -> list.sortedBy { it.timestamp }
                                    SortOption.NAME_AZ -> list.sortedBy { it.name.lowercase() }
                                    SortOption.NAME_ZA -> list.sortedByDescending { it.name.lowercase() }
                                }
                            }

                            if (galleryNotes.isEmpty()) {
                                Text(
                                    text = "No notes match current filters",
                                    fontSize = 13.sp,
                                    color = Navy.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    galleryNotes.forEach { note ->
                                        NoteRowItem(
                                            note = note,
                                            currentFolder = fileFolderMap[note.id],
                                            onMoveToFolder = {
                                                fileToMove = note
                                                showMoveFolderDialog = true
                                            },
                                            onPreview = { activePreviewFile = note },
                                            sharedWithCount = myShares[note.id]?.size ?: 0,
                                            onShare = { noteToShare = note },
                                            onDelete = { deleteNote(note) }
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
                        text = "Recent written notes",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }

                // Recent Notes Cards
                if (recentNotes.isEmpty()) {
                    item(span = { GridItemSpan(6) }) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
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
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = "No Notes",
                                    modifier = Modifier.size(40.dp),
                                    tint = DarkPurple.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Write your first note above to save it here",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = DarkPurple.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = recentNotes,
                        key = { it.id },
                        span = { GridItemSpan(6) }
                    ) { note ->
                        NoteRowItem(
                            note = note,
                            currentFolder = fileFolderMap[note.id],
                            onMoveToFolder = {
                                fileToMove = note
                                showMoveFolderDialog = true
                            },
                            onPreview = { activePreviewFile = note },
                            sharedWithCount = myShares[note.id]?.size ?: 0,
                            onShare = { noteToShare = note },
                            onDelete = { deleteNote(note) }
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
    activePreviewFile?.let { note ->
        InAppFilePreviewDialog(
            file = note,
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
                imageVector = if (isSelected) Icons.Default.Folder else Icons.Outlined.Folder,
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
private fun NoteRowItem(
    note: UploadedFile,
    currentFolder: String?,
    onMoveToFolder: () -> Unit,
    onPreview: () -> Unit,
    sharedWithCount: Int = 0,
    onShare: () -> Unit = {},
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val formattedDate = remember(note.timestamp) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(note.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(14.dp))
            .clickable(onClick = onPreview),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F7FD))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SoftPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Note",
                            tint = DarkPurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = note.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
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
                            if (sharedWithCount > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "• Shared with $sharedWithCount",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DarkPurple
                                )
                            }
                        }
                    }
                }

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
                        DropdownMenuItem(
                            text = { Text("Move to Folder") },
                            onClick = {
                                menuExpanded = false
                                onMoveToFolder()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share with trusted users") },
                            onClick = {
                                menuExpanded = false
                                onShare()
                            }
                        )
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

            // Note Content Preview
            note.noteContent?.let { textBody ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Navy.copy(alpha = 0.15f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = textBody,
                        style = MaterialTheme.typography.bodySmall.copy(color = Navy),
                        modifier = Modifier.padding(10.dp),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// hiltViewModel() can't run in previews, so the preview builds its ViewModel by hand
@Suppress("ViewModelConstructorInComposable")
@Preview(showBackground = true, widthDp = 392, heightDp = 800)
@Composable
@Suppress("ViewModelConstructorInComposable")
fun NotesScreenPreview() {
    MaterialTheme {
        NotesScreen(uploadedFilesViewModel = UploadedFilesViewModel())
    }
}