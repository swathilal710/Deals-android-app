package com.scampy_hippos.deals.ui.admin

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scampy_hippos.deals.data.repository.AccountLookup
import com.scampy_hippos.deals.data.repository.AdminRepository
import com.scampy_hippos.deals.data.repository.AuditLogEntry
import com.scampy_hippos.deals.data.repository.StaffMember
import com.scampy_hippos.deals.data.repository.UserRole
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.AdminUiState
import com.scampy_hippos.deals.viewmodel.AdminViewModel
import java.text.DateFormat
import java.util.Date

// Something the admin has to confirm before it happens
private sealed interface PendingAdminAction {
    data class Promote(val account: AccountLookup) : PendingAdminAction
    data class Demote(val member: StaffMember) : PendingAdminAction
    data class SetUnavailable(val member: StaffMember) : PendingAdminAction
}

@Composable
fun AdminDashboardScreen(
    onBack: () -> Unit,
    adminViewModel: AdminViewModel = viewModel(factory = AdminViewModel.Factory)
) {
    val uiState by adminViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        adminViewModel.start()
    }

    AdminDashboardContent(
        uiState = uiState,
        onBack = onBack,
        onRefresh = adminViewModel::refresh,
        onLookUp = adminViewModel::lookUpAccount,
        onClearLookup = adminViewModel::clearLookup,
        onPromote = adminViewModel::promote,
        onDemote = adminViewModel::demote,
        onSetUnavailable = adminViewModel::setUnavailable,
        onDismissMessage = adminViewModel::clearMessages
    )
}

@Composable
fun AdminDashboardContent(
    uiState: AdminUiState,
    onBack: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onLookUp: (String) -> Unit = {},
    onClearLookup: () -> Unit = {},
    onPromote: (AccountLookup) -> Unit = {},
    onDemote: (StaffMember) -> Unit = {},
    onSetUnavailable: (StaffMember) -> Unit = {},
    onDismissMessage: () -> Unit = {}
) {
    var pendingAction by remember { mutableStateOf<PendingAdminAction?>(null) }

    pendingAction?.let { action ->
        ConfirmAdminActionDialog(
            text = when (action) {
                is PendingAdminAction.Promote ->
                    "Make ${action.account.username} support staff? They'll be able to answer anonymous support conversations."
                is PendingAdminAction.Demote ->
                    "Remove ${action.member.username} from support staff? Their account goes back to a standard user."
                is PendingAdminAction.SetUnavailable ->
                    "Stop sending new conversations to ${action.member.username}? Conversations they already have stay with them."
            },
            onConfirm = {
                when (action) {
                    is PendingAdminAction.Promote -> onPromote(action.account)
                    is PendingAdminAction.Demote -> onDemote(action.member)
                    is PendingAdminAction.SetUnavailable -> onSetUnavailable(action.member)
                }
                pendingAction = null
            },
            onDismiss = { pendingAction = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        AdminHeader(onBack = onBack, onRefresh = onRefresh, showRefresh = uiState.isAdmin)

        when {
            uiState.isCheckingRole -> CenteredMessage { CircularProgressIndicator(color = Purple) }

            !uiState.isAdmin -> CenteredMessage {
                Text(
                    text = "This page is only available to admin accounts.",
                    color = Navy,
                    fontSize = 16.sp
                )
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.message != null || uiState.errorMessage != null) {
                    item {
                        StatusBanner(
                            text = uiState.errorMessage ?: uiState.message ?: "",
                            isError = uiState.errorMessage != null,
                            onDismiss = onDismissMessage
                        )
                    }
                }

                // ---- Overview ----
                item { SectionTitle("Support Overview") }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile("Staff", uiState.staff.size.toString(), Modifier.weight(1f))
                        StatTile("Available", uiState.availableStaffCount.toString(), Modifier.weight(1f))
                        StatTile("Open chats", uiState.openConversationCount.toString(), Modifier.weight(1f))
                    }
                }
                item {
                    Text(
                        text = "Counts only. Admins can't read support conversations or see who started them.",
                        fontSize = 12.sp,
                        color = Navy.copy(alpha = 0.7f)
                    )
                }

                // ---- Staff ----
                item { SectionTitle("Support Staff") }
                if (uiState.isLoadingStaff && uiState.staff.isEmpty()) {
                    item { CircularProgressIndicator(color = Purple, modifier = Modifier.size(28.dp)) }
                } else if (uiState.staff.isEmpty()) {
                    item { Text("No support staff yet.", color = Navy) }
                }
                items(uiState.staff, key = { it.uid }) { member ->
                    StaffRow(
                        member = member,
                        enabled = !uiState.isWorking,
                        onSetUnavailable = { pendingAction = PendingAdminAction.SetUnavailable(member) },
                        onRemove = { pendingAction = PendingAdminAction.Demote(member) }
                    )
                }

                // ---- Add staff ----
                item { SectionTitle("Add Support Staff") }
                item {
                    AddStaffCard(
                        uiState = uiState,
                        onLookUp = onLookUp,
                        onClearLookup = onClearLookup,
                        onPromote = { pendingAction = PendingAdminAction.Promote(it) }
                    )
                }

                // ---- Audit log ----
                item { SectionTitle("Audit Log") }
                if (uiState.isLoadingAuditLog && uiState.auditLog.isEmpty()) {
                    item { CircularProgressIndicator(color = Purple, modifier = Modifier.size(28.dp)) }
                } else if (uiState.auditLog.isEmpty()) {
                    item { Text("No admin actions yet.", color = Navy) }
                }
                items(uiState.auditLog, key = { it.id }) { entry ->
                    AuditLogRow(entry = entry, isMine = entry.adminId == uiState.myUid)
                }
            }
        }
    }
}

@Composable
private fun AdminHeader(onBack: () -> Unit, onRefresh: () -> Unit, showRefresh: Boolean) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .shadow(elevation = 2.dp),
        color = PaleMint
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Navy)
            }
            Text(
                text = "Admin Dashboard",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Navy,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            if (showRefresh) {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Navy)
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }
    }
}

@Composable
private fun CenteredMessage(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = Navy,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun StatusBanner(text: String, isError: Boolean, onDismiss: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isError) Color(0xFFFDE7E7) else PaleMint
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                color = if (isError) Color(0xFFB00020) else Navy,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text("OK", color = Navy, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = PaleLavenderCard),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Navy)
            Text(label, fontSize = 12.sp, color = Navy)
        }
    }
}

@Composable
private fun StaffRow(
    member: StaffMember,
    enabled: Boolean,
    onSetUnavailable: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = member.username,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (member.available) "Available" else "Away",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (member.available) Color(0xFF2E7D32) else Navy.copy(alpha = 0.6f)
                )
            }
            Text(
                text = "${member.openConversationCount} open conversation" +
                    if (member.openConversationCount == 1L) "" else "s",
                fontSize = 13.sp,
                color = Navy
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (member.available) {
                    OutlinedButton(onClick = onSetUnavailable, enabled = enabled) {
                        Text("Set unavailable", color = Navy, fontSize = 13.sp)
                    }
                }
                OutlinedButton(
                    onClick = onRemove,
                    // The rules refuse this too while conversations are still assigned
                    enabled = enabled && member.openConversationCount == 0L
                ) {
                    Text("Remove from staff", color = Purple, fontSize = 13.sp)
                }
            }
            if (member.openConversationCount > 0) {
                Text(
                    text = "Can be removed once their open conversations are closed.",
                    fontSize = 12.sp,
                    color = Navy.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun AddStaffCard(
    uiState: AdminUiState,
    onLookUp: (String) -> Unit,
    onClearLookup: () -> Unit,
    onPromote: (AccountLookup) -> Unit
) {
    var username by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = PaleLavenderCard),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Enter the exact username of the account to add.",
                fontSize = 13.sp,
                color = Navy
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        if (uiState.lookupResult != null || uiState.lookupError != null) onClearLookup()
                    },
                    label = { Text("Username") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onLookUp(username) }),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onLookUp(username) },
                    enabled = username.isNotBlank() && !uiState.isLookingUp,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy)
                ) {
                    Text(if (uiState.isLookingUp) "..." else "Find")
                }
            }

            uiState.lookupError?.let {
                Text(it, color = Color(0xFFB00020), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            }

            uiState.lookupResult?.let { account ->
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(account.username, fontWeight = FontWeight.Bold, color = Navy)
                        Text(roleLabel(account.role), fontSize = 13.sp, color = Navy)
                    }
                    if (account.role == UserRole.USER || account.role == UserRole.TRUSTED_USER) {
                        Button(
                            onClick = { onPromote(account) },
                            enabled = !uiState.isWorking && account.uid != uiState.myUid,
                            colors = ButtonDefaults.buttonColors(containerColor = Purple)
                        ) {
                            Text("Make staff")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogRow(entry: AuditLogEntry, isMine: Boolean) {
    val actionText = when (entry.action) {
        AdminRepository.ACTION_PROMOTE -> "Added ${entry.targetUsername} to support staff"
        AdminRepository.ACTION_DEMOTE -> "Removed ${entry.targetUsername} from support staff"
        AdminRepository.ACTION_SET_UNAVAILABLE -> "Set ${entry.targetUsername} unavailable"
        else -> "${entry.action} - ${entry.targetUsername}"
    }
    val time = entry.timestampMillis
        ?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it)) }
        ?: "Just now"

    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(actionText, fontSize = 14.sp, color = Navy, fontWeight = FontWeight.Medium)
        Text(
            text = "$time · ${if (isMine) "by you" else "by another admin"}",
            fontSize = 12.sp,
            color = Navy.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun ConfirmAdminActionDialog(text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text = text, fontSize = 16.sp, color = Navy) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Yes", fontWeight = FontWeight.Bold, color = Purple)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("No", fontWeight = FontWeight.Bold, color = Navy)
            }
        },
        containerColor = White,
        shape = RoundedCornerShape(24.dp)
    )
}

private fun roleLabel(role: UserRole) = when (role) {
    UserRole.USER -> "Standard User"
    UserRole.TRUSTED_USER -> "Trusted User"
    UserRole.SUPPORT -> "Support Staff (already staff)"
    UserRole.ADMIN -> "Admin (change in the Firebase console)"
}

@Preview(showBackground = true)
@Composable
fun AdminDashboardPreview() {
    AdminDashboardContent(
        uiState = AdminUiState(
            isCheckingRole = false,
            isAdmin = true,
            myUid = "me",
            staff = listOf(
                StaffMember("1", "jordan_support", available = true, openConversationCount = 2),
                StaffMember("2", "sam_helper", available = false, openConversationCount = 0)
            ),
            auditLog = listOf(
                AuditLogEntry("a", "me", AdminRepository.ACTION_PROMOTE, "sam_helper", "", System.currentTimeMillis())
            )
        )
    )
}
