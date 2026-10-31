// This file implements the Contact Info screen matched exactly to the reference design.
// Phone, name and notes are the signed-in user's own private details about the contact.

package com.scampy_hippos.deals.ui.messaging

import com.scampy_hippos.deals.viewmodel.SharingViewModel
import com.scampy_hippos.deals.data.model.SafeToStayStatus
import com.scampy_hippos.deals.data.model.SafeToStay
import androidx.compose.material.icons.outlined.Home
import androidx.activity.compose.BackHandler
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PermContactCalendar
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.data.model.ContactInfo
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.ui.theme.*
import com.scampy_hippos.deals.viewmodel.ContactInfoUiState
import com.scampy_hippos.deals.viewmodel.ContactInfoViewModel

// Reached by tapping a contact on the Contacts screen, or the profile at the top of a chat
@Composable
fun ChatContactInfoScreen(
    contact: ContactItem,
    onBack: () -> Unit = {},
    onExitToCover: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onCallClick: () -> Unit = {},
    onContactCardClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onLocationClick: () -> Unit = {},
    onSharedNotesClick: () -> Unit = {},
    // Null hides the "Remove contact" button
    onRemoveContact: (() -> Unit)? = null,
    contactInfoViewModel: ContactInfoViewModel = hiltViewModel(),
    sharingViewModel: SharingViewModel = hiltViewModel()
) {
    LaunchedEffect(contact.id) {
        contactInfoViewModel.load(contact.id)
        // Notes this contact has shared with me (only ever non-empty for Trusted User accounts)
        sharingViewModel.startListeningToItemsFrom(contact.id)
    }

    val uiState by contactInfoViewModel.uiState.collectAsState()
    val sharedNotes by sharingViewModel.sharedWithMe.collectAsState()
    val sharedFiles by sharingViewModel.filesSharedWithMe.collectAsState()

    ChatContactInfoContent(
        contact = contact,
        uiState = uiState,
        onBack = onBack,
        onExitToCover = onExitToCover,
        onSettingsClick = onSettingsClick,
        onCallClick = onCallClick,
        onContactCardClick = onContactCardClick,
        onNotificationClick = onNotificationClick,
        onLocationClick = onLocationClick,
        sharedNotesCount = sharedNotes.size,
        sharedFilesCount = sharedFiles.size,
        onSharedNotesClick = onSharedNotesClick,
        onRemoveContact = onRemoveContact,
        onEditClick = contactInfoViewModel::startEditing,
        onCancelEdit = contactInfoViewModel::cancelEditing,
        onSave = { contactInfoViewModel.save() },
        onNameChange = contactInfoViewModel::onNameChanged,
        onPhoneChange = contactInfoViewModel::onPhoneChanged,
        onNotesChange = contactInfoViewModel::onNotesChanged,
        onErrorShown = contactInfoViewModel::clearError
    )
}

@Composable
fun ChatContactInfoContent(
    contact: ContactItem,
    uiState: ContactInfoUiState,
    onBack: () -> Unit = {},
    onExitToCover: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onCallClick: () -> Unit = {},
    onContactCardClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onLocationClick: () -> Unit = {},
    sharedNotesCount: Int = 0,
    sharedFilesCount: Int = 0,
    onSharedNotesClick: () -> Unit = {},
    onRemoveContact: (() -> Unit)? = null,
    onEditClick: () -> Unit = {},
    onCancelEdit: () -> Unit = {},
    onSave: () -> Unit = {},
    onNameChange: (String) -> Unit = {},
    onPhoneChange: (String) -> Unit = {},
    onNotesChange: (String) -> Unit = {},
    onErrorShown: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Leaving mid-edit asks first. The quick-exit X never asks - it has to stay instant.
    var showDiscardDialog by remember { mutableStateOf(false) }
    val hasUnsavedEdits = uiState.isEditing && uiState.hasChanges
    val requestBack = { if (hasUnsavedEdits) showDiscardDialog = true else onBack() }

    BackHandler(enabled = hasUnsavedEdits) { showDiscardDialog = true }

    var showRemoveDialog by remember { mutableStateOf(false) }
    if (showRemoveDialog && onRemoveContact != null) {
        RemoveContactDialog(
            contactName = contact.name.ifBlank { contact.username },
            onRemove = {
                showRemoveDialog = false
                onRemoveContact()
            },
            onCancel = { showRemoveDialog = false }
        )
    }

    if (showDiscardDialog) {
        DiscardContactChangesDialog(
            changedFields = changedFieldNames(uiState),
            onDiscard = {
                showDiscardDialog = false
                onCancelEdit()
                onBack()
            },
            onKeepEditing = { showDiscardDialog = false }
        )
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            onErrorShown()
        }
    }

    // Your saved name for them wins, otherwise fall back to their own profile name
    val displayName = uiState.saved.name.ifBlank { contact.name.ifBlank { contact.username } }

    Scaffold(
        bottomBar = { ContactInfoBottomBar(onClose = onExitToCover) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = White
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Top Header Bar with Back Button & Settings Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = requestBack,
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(4.dp, RoundedCornerShape(14.dp))
                        .background(Purple, RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = White
                    )
                }

                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = Navy,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Contact Profile Avatar (Hippo Mascot)
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .shadow(4.dp, CircleShape)
                    .background(PaleMint, CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hippo_mascot),
                    contentDescription = "Contact Profile Picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Contact Name
            Text(
                text = displayName,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Navy
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Action Quick Icons Row (Call, Contact Card, Mute/Notification)
            Row(
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCallClick) {
                    Icon(
                        imageVector = Icons.Outlined.PhoneInTalk,
                        contentDescription = "Call",
                        tint = Navy,
                        modifier = Modifier.size(26.dp)
                    )
                }
                IconButton(onClick = onContactCardClick) {
                    Icon(
                        imageVector = Icons.Outlined.PermContactCalendar,
                        contentDescription = "Contact Info",
                        tint = Navy,
                        modifier = Modifier.size(26.dp)
                    )
                }
                IconButton(onClick = onNotificationClick) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = "Notifications",
                        tint = Navy,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Location banner - opens this contact's shared location on the map
            Surface(
                onClick = onLocationClick,
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFE2B8D8), // Light Purple/Pink tint matching screenshot
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location",
                            tint = Navy,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "View location",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Navy
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Map",
                            fontSize = 12.sp,
                            color = Navy.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Navy.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // The contact's own "safe to stay" answer (set by them, not editable here)
            SafeToStayRow(safeToStay = uiState.safeToStay)

            // Only shown when this contact has shared notes or files with me
            if (sharedNotesCount + sharedFilesCount > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                SharedItemsRow(
                    noteCount = sharedNotesCount,
                    fileCount = sharedFilesCount,
                    onClick = onSharedNotesClick
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Green Information Box
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F0E6)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (uiState.isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Purple)
                        }
                    } else if (uiState.isEditing) {
                        ContactInfoEditFields(
                            draft = uiState.draft,
                            namePlaceholder = contact.name.ifBlank { contact.username },
                            canSave = uiState.hasChanges,
                            onNameChange = onNameChange,
                            onPhoneChange = onPhoneChange,
                            onNotesChange = onNotesChange,
                            onCancel = onCancelEdit,
                            onSave = onSave
                        )
                    } else {
                        // Read-only view with an edit button
                        Box(modifier = Modifier.fillMaxWidth()) {
                            ContactInfoField(
                                label = "Phone",
                                value = uiState.saved.phone,
                                emptyText = "No phone number added"
                            )
                            IconButton(
                                onClick = onEditClick,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit contact info",
                                    tint = Navy,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        ContactInfoField(
                            label = "Name",
                            value = displayName,
                            emptyText = ""
                        )

                        ContactInfoField(
                            label = "Notes",
                            value = uiState.saved.notes,
                            emptyText = "No notes yet",
                            showDivider = false
                        )
                    }
                }
            }

            if (onRemoveContact != null && contact.isTrusted) {
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = { showRemoveDialog = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonRemove,
                        contentDescription = null,
                        tint = ExitPink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remove contact", color = ExitPink, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

// e.g. ["notes"] or ["name", "phone number"]
private fun changedFieldNames(uiState: ContactInfoUiState): List<String> = buildList {
    if (uiState.draft.name != uiState.saved.name) add("name")
    if (uiState.draft.phone != uiState.saved.phone) add("phone number")
    if (uiState.draft.notes != uiState.saved.notes) add("notes")
}

// Explains exactly what removing does, since it cuts off location, status and messaging both ways
@Composable
private fun RemoveContactDialog(
    contactName: String,
    onRemove: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Remove $contactName?", fontWeight = FontWeight.Bold, color = Navy) },
        text = {
            Text(
                text = "You'll be removed from each other's contacts. Neither of you will be able to see " +
                    "the other's location or safe to stay status, or send messages. Anything you've shared " +
                    "with them will be unshared.\n\nYour chat history stays. To reconnect, you'd need to " +
                    "send a new request.",
                fontSize = 15.sp,
                color = Navy
            )
        },
        confirmButton = {
            TextButton(onClick = onRemove) {
                Text("Remove", fontWeight = FontWeight.Bold, color = ExitPink)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Cancel", fontWeight = FontWeight.Bold, color = Navy)
            }
        },
        containerColor = White,
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
private fun DiscardContactChangesDialog(
    changedFields: List<String>,
    onDiscard: () -> Unit,
    onKeepEditing: () -> Unit
) {
    val fieldText = when (changedFields.size) {
        0 -> "this contact"
        1 -> "the ${changedFields[0]}"
        else -> "the " + changedFields.dropLast(1).joinToString(", ") + " and " + changedFields.last()
    }

    AlertDialog(
        onDismissRequest = onKeepEditing,
        title = { Text("Discard changes?", fontWeight = FontWeight.Bold, color = Navy) },
        text = {
            Text(
                text = "You haven't saved your changes to $fieldText.",
                fontSize = 16.sp,
                color = Navy
            )
        },
        confirmButton = {
            TextButton(onClick = onDiscard) {
                Text("Discard", fontWeight = FontWeight.Bold, color = Purple)
            }
        },
        dismissButton = {
            TextButton(onClick = onKeepEditing) {
                Text("Keep Editing", fontWeight = FontWeight.Bold, color = Navy)
            }
        },
        containerColor = White,
        shape = RoundedCornerShape(24.dp)
    )
}

// --- "Notes shared with you" row ---
@Composable
private fun SharedItemsRow(noteCount: Int, fileCount: Int, onClick: () -> Unit) {
    // e.g. "2 notes and 1 file shared with you"
    val parts = buildList {
        if (fileCount > 0) add(if (fileCount == 1) "1 file" else "$fileCount files")
        if (noteCount > 0) add(if (noteCount == 1) "1 note" else "$noteCount notes")
    }
    val label = parts.joinToString(" and ") + " shared with you"

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = White,
        border = BorderStroke(1.dp, LightGrayBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = Navy,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Navy,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Navy.copy(alpha = 0.8f)
            )
        }
    }
}

// --- Safe to stay row: Yes / No / Not set ---
@Composable
private fun SafeToStayRow(safeToStay: SafeToStay) {
    val (label, pillColor, textColor) = when (safeToStay.status) {
        SafeToStayStatus.SAFE -> Triple("Yes", Color(0xFFCDE8D3), Color(0xFF1E6B34))
        SafeToStayStatus.NOT_SAFE -> Triple("No", Color(0xFFF6D0D0), Color(0xFFB00020))
        SafeToStayStatus.NOT_SET -> Triple("Not set", LightGrayBorder, Navy.copy(alpha = 0.7f))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = White,
        border = BorderStroke(1.dp, LightGrayBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Home,
                contentDescription = null,
                tint = Navy,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Safe to stay",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                val updated = safeToStay.updatedText()
                Text(
                    text = updated ?: "This contact hasn't shared a status",
                    fontSize = 11.sp,
                    color = Navy.copy(alpha = 0.6f)
                )
            }
            Box(
                modifier = Modifier
                    .background(pillColor, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textColor)
            }
        }
    }
}

// --- Read-only field row inside the green card ---
@Composable
private fun ContactInfoField(
    label: String,
    value: String,
    emptyText: String,
    showDivider: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Navy.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value.ifBlank { emptyText },
            fontSize = 15.sp,
            fontWeight = if (value.isBlank()) FontWeight.Normal else FontWeight.Bold,
            color = if (value.isBlank()) Navy.copy(alpha = 0.5f) else Navy
        )
        if (showDivider) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                color = Color(0xFFA8D5B5),
                thickness = 1.dp
            )
        }
    }
}

// --- Editable fields inside the green card ---
@Composable
private fun ContactInfoEditFields(
    draft: ContactInfo,
    namePlaceholder: String,
    canSave: Boolean,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Navy,
        unfocusedBorderColor = Color(0xFFA8D5B5),
        focusedLabelColor = Navy,
        cursorColor = Navy,
        focusedContainerColor = White,
        unfocusedContainerColor = White
    )

    OutlinedTextField(
        value = draft.phone,
        onValueChange = onPhoneChange,
        label = { Text("Phone") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        colors = fieldColors,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        value = draft.name,
        onValueChange = onNameChange,
        label = { Text("Name") },
        placeholder = { Text(namePlaceholder, color = Navy.copy(alpha = 0.5f)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        colors = fieldColors,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        value = draft.notes,
        onValueChange = onNotesChange,
        label = { Text("Notes") },
        placeholder = { Text("Add notes about this contact", color = Navy.copy(alpha = 0.5f)) },
        minLines = 3,
        maxLines = 8,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        supportingText = {
            Text(
                text = "${draft.notes.length} / ${ContactInfoViewModel.MAX_NOTES_LENGTH}",
                color = Navy.copy(alpha = 0.6f)
            )
        },
        colors = fieldColors,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
    ) {
        TextButton(onClick = onCancel) {
            Text("Cancel", color = Navy, fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onSave,
            enabled = canSave,
            colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = White),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Save", fontWeight = FontWeight.Bold)
        }
    }
}

// --- Bottom Action Navigation Bar ---
@Composable
fun ContactInfoBottomBar(onClose: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .background(Color(0xFFEADBFA)) // Lavender background container
    ) {
        Column {
            // Media Action Icons Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(Color(0xFFC7A2E9)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaTabItem(icon = Icons.Outlined.Image, modifier = Modifier.weight(1f))
                VerticalDivider(color = Color(0xFFA87ED6), thickness = 1.dp)

                MediaTabItem(icon = Icons.Outlined.Description, modifier = Modifier.weight(1f))
                VerticalDivider(color = Color(0xFFA87ED6), thickness = 1.dp)

                MediaTabItem(icon = Icons.Outlined.VolumeUp, modifier = Modifier.weight(1f))
                VerticalDivider(color = Color(0xFFA87ED6), thickness = 1.dp)

                MediaTabItem(icon = Icons.Outlined.Videocam, modifier = Modifier.weight(1f))
            }

            // Bottom Area with Floating FAB (X)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(end = 24.dp, bottom = 20.dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                FloatingActionButton(
                    onClick = onClose,
                    shape = CircleShape,
                    containerColor = Purple,
                    contentColor = White,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Back to Cover Page",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MediaTabItem(
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable { },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Navy,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    name = "Contact Info",
    device = "spec:width=411dp,height=891dp"
)
@Composable
fun ChatContactInfoScreenPreview() {
    MaterialTheme {
        ChatContactInfoContent(
            contact = ContactItem(
                id = "1",
                name = "Stacy",
                username = "stacy_anderson",
                initials = "S"
            ),
            uiState = ContactInfoUiState(
                saved = ContactInfo(
                    name = "Stacy Anderson",
                    phone = "780 - 123 - 4567",
                    notes = "Door code is 1726\nOut of town til November"
                )
            )
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    name = "Contact Info - Editing",
    device = "spec:width=411dp,height=891dp"
)
@Composable
fun ChatContactInfoEditingPreview() {
    MaterialTheme {
        ChatContactInfoContent(
            contact = ContactItem(id = "1", name = "Stacy", username = "stacy_anderson", initials = "S"),
            uiState = ContactInfoUiState(
                isEditing = true,
                draft = ContactInfo(name = "Stacy Anderson", phone = "780 123 4567", notes = "Door code is 1726")
            )
        )
    }
}