package com.scampy_hippos.deals.ui.notes

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.model.FileCategory
import com.scampy_hippos.deals.data.model.SharedFile
import com.scampy_hippos.deals.data.model.SharedNote
import com.scampy_hippos.deals.ui.components.InAppFilePreviewDialog
import com.scampy_hippos.deals.ui.messaging.ContactInfoBottomBar
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.SharingViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Read-only list of the notes and files [contact] has shared with the signed-in Trusted User. */
@Composable
fun SharedNotesScreen(
    contact: ContactItem,
    onBack: () -> Unit,
    onExitToCover: () -> Unit,
    sharingViewModel: SharingViewModel = hiltViewModel()
) {
    val context = LocalContext.current

    LaunchedEffect(contact.id) {
        sharingViewModel.startListeningToItemsFrom(contact.id)
    }
    val notes by sharingViewModel.sharedWithMe.collectAsState()
    val files by sharingViewModel.filesSharedWithMe.collectAsState()
    val downloadingId by sharingViewModel.downloadingId.collectAsState()
    val openedFile by sharingViewModel.openedFile.collectAsState()
    val message by sharingViewModel.message.collectAsState()

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            sharingViewModel.clearMessage()
        }
    }

    SharedNotesContent(
        contactName = contact.name.ifBlank { contact.username },
        notes = notes,
        files = files,
        downloadingId = downloadingId,
        onOpenFile = sharingViewModel::openSharedFile,
        onBack = onBack,
        onExitToCover = onExitToCover
    )

    // Shared files open read-only in the same viewer as the user's own files
    openedFile?.let { file ->
        InAppFilePreviewDialog(
            file = file,
            onDismiss = sharingViewModel::closeOpenedFile,
            onUpdateComment = { _, _ -> },
            allowShareOut = false
        )
    }
}

@Composable
fun SharedNotesContent(
    contactName: String,
    notes: List<SharedNote>,
    files: List<SharedFile> = emptyList(),
    downloadingId: String? = null,
    onOpenFile: (SharedFile) -> Unit = {},
    onBack: () -> Unit = {},
    onExitToCover: () -> Unit = {}
) {
    Scaffold(
        bottomBar = { ContactInfoBottomBar(onClose = onExitToCover) },
        containerColor = White
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PaleMint)
                    .padding(start = 12.dp, end = 16.dp, top = 40.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Purple, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = White)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Shared with you", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Navy)
                    Text("From $contactName", fontSize = 13.sp, color = Navy.copy(alpha = 0.7f))
                }
            }

            if (notes.isEmpty() && files.isEmpty()) {
                Text(
                    text = "$contactName hasn't shared anything with you.",
                    fontSize = 14.sp,
                    color = Navy.copy(alpha = 0.7f),
                    modifier = Modifier.padding(24.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (files.isNotEmpty()) {
                        item { SectionTitle("Documents & photos") }
                        items(files, key = { "file_${it.id}" }) { file ->
                            SharedFileRow(
                                file = file,
                                isDownloading = file.id == downloadingId,
                                onClick = { onOpenFile(file) }
                            )
                        }
                    }
                    if (notes.isNotEmpty()) {
                        item { SectionTitle("Notes") }
                        items(notes, key = { "note_${it.id}" }) { note -> SharedNoteCard(note) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Navy, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun rememberSharedText(createdAtMillis: Long?): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(createdAtMillis, locale) { sharedText(createdAtMillis, locale) }
}

private fun sharedText(createdAtMillis: Long?, locale: Locale): String =
    createdAtMillis?.let { "Shared " + SimpleDateFormat("MMM d, yyyy • h:mm a", locale).format(Date(it)) }
        ?: "Shared just now"

@Composable
private fun SharedFileRow(file: SharedFile, isDownloading: Boolean, onClick: () -> Unit) {
    val sharedText = rememberSharedText(file.createdAtMillis)
    val icon = when (file.category) {
        FileCategory.PHOTO -> Icons.Default.Image
        FileCategory.VIDEO -> Icons.Default.Movie
        else -> Icons.AutoMirrored.Filled.InsertDriveFile
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F7FD)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isDownloading, onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Purple, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name.ifBlank { "Untitled file" },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(file.formattedSize, sharedText).filter { it.isNotBlank() }.joinToString(" • "),
                    fontSize = 11.sp,
                    color = Navy.copy(alpha = 0.6f)
                )
            }
            if (isDownloading) {
                CircularProgressIndicator(color = Purple, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            }
        }
    }
}

// Tap to expand the full note
@Composable
private fun SharedNoteCard(note: SharedNote) {
    var expanded by remember { mutableStateOf(false) }
    val sharedText = rememberSharedText(note.createdAtMillis)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F7FD)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .animateContentSize()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EditNote, contentDescription = null, tint = Purple, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = note.title.ifBlank { "Untitled note" },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(sharedText, fontSize = 11.sp, color = Navy.copy(alpha = 0.6f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = note.content,
                fontSize = 14.sp,
                color = Navy,
                lineHeight = 20.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SharedNotesContentPreview() {
    SharedNotesContent(
        contactName = "Jamie",
        files = listOf(
            SharedFile(id = "f1", name = "Lease.pdf", formattedSize = "220 KB", createdAtMillis = System.currentTimeMillis()),
            SharedFile(id = "f2", name = "IMG_2041.jpg", category = FileCategory.PHOTO, formattedSize = "1.4 MB")
        ),
        downloadingId = "f2",
        notes = listOf(
            SharedNote(
                id = "1",
                title = "Tuesday night",
                content = "Writing this down in case I need it later. He came home angry around 11pm...",
                createdAtMillis = System.currentTimeMillis()
            )
        )
    )
}
