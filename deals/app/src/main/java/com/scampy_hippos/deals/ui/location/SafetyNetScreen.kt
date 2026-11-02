package com.scampy_hippos.deals.ui.location

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.House
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.ui.components.AppBottomNavigationBar
import com.scampy_hippos.deals.ui.components.AppHeaderBar
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.LightGrayBorder
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.LocationViewModel

// ============================================================================
// SAFETY NET
// Turn location sharing on or off, and tick which contacts can see it.
// Ticks are saved even while sharing is off, so they apply as soon as it's turned on.
// ============================================================================

@Composable
fun SafetyNetScreen(
    contacts: List<ContactItem>,
    onBack: () -> Unit,
    onViewMapClick: () -> Unit,
    onFindShelterClick: () -> Unit,
    onExitToCover: () -> Unit,
    locationViewModel: LocationViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    if (locationViewModel == null) {
        SafetyNetContent(contacts, isSharing = false, viewers = emptySet(), errorMessage = null, onBack = onBack, onViewMapClick = onViewMapClick, onFindShelterClick = onFindShelterClick, onExitToCover = onExitToCover)
        return
    }

    val context = LocalContext.current
    val isSharing by locationViewModel.isSharingLocation.collectAsState()
    val viewers by locationViewModel.locationViewers.collectAsState()
    val errorMessage by locationViewModel.errorMessage.collectAsState()

    DisposableEffect(Unit) {
        locationViewModel.startListeningForLocationViewers()
        onDispose { locationViewModel.stopListeningForLocationViewers() }
    }

    // Asked only when the user turns sharing on
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) locationViewModel.startSharingMyLocation()
    }

    SafetyNetContent(
        contacts = contacts,
        isSharing = isSharing,
        viewers = viewers,
        errorMessage = errorMessage,
        onSharingChange = { turnOn ->
            locationViewModel.clearError()
            if (!turnOn) {
                // Also removes the last shared location, so contacts stop seeing it
                locationViewModel.stopSharingMyLocation()
            } else if (hasLocationPermission(context)) {
                locationViewModel.startSharingMyLocation()
            } else {
                permissionLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }
        },
        onContactAccessChange = { contact, canSee ->
            locationViewModel.clearError()
            locationViewModel.setContactCanSeeLocation(contact.id, canSee)
        },
        onBack = onBack,
        onViewMapClick = onViewMapClick,
        onFindShelterClick = onFindShelterClick,
        onExitToCover = onExitToCover
    )
}

@Composable
fun SafetyNetContent(
    contacts: List<ContactItem>,
    isSharing: Boolean,
    viewers: Set<String>,
    errorMessage: String?,
    onSharingChange: (Boolean) -> Unit = {},
    onContactAccessChange: (ContactItem, Boolean) -> Unit = { _, _ -> },
    onBack: () -> Unit = {},
    onViewMapClick: () -> Unit = {},
    onFindShelterClick: () -> Unit = {},
    onExitToCover: () -> Unit = {}
) {
    // Pending requests can't see anything, so only accepted contacts are listed
    val trustedContacts = contacts.filter { it.isTrusted }
    val sharedWithCount = trustedContacts.count { it.id in viewers }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeaderBar(title = "Safety Net", onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)
            ) {
                item {
                    ShareLocationCard(
                        isSharing = isSharing,
                        sharedWithCount = sharedWithCount,
                        onSharingChange = onSharingChange
                    )
                }

                if (errorMessage != null) {
                    item {
                        Text(
                            text = errorMessage,
                            color = Color(0xFFD32F2F),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text("Who can see my location", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Only the contacts you tick can see where you are.",
                        fontSize = 13.sp,
                        color = Navy.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (trustedContacts.isEmpty()) {
                    item {
                        Text(
                            text = "You don't have any contacts yet. Add trusted contacts to choose who can see your location.",
                            fontSize = 14.sp,
                            color = Navy,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                } else {
                    items(trustedContacts, key = { it.id }) { contact ->
                        ContactAccessRow(
                            contact = contact,
                            canSee = contact.id in viewers,
                            onCanSeeChange = { onContactAccessChange(contact, it) }
                        )
                        HorizontalDivider(color = LightGrayBorder)
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onViewMapClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = White)
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View map", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Shelter directory, opened in the private in-app browser (no browser history)
                    OutlinedButton(
                        onClick = onFindShelterClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(2.dp, Purple),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Purple)
                    ) {
                        Icon(Icons.Default.House, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Find a shelter", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Opens privately in the app - nothing is saved on this phone.",
                        fontSize = 12.sp,
                        color = Navy.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        AppBottomNavigationBar(
            onClose = onExitToCover,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ShareLocationCard(
    isSharing: Boolean,
    sharedWithCount: Int,
    onSharingChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PaleMint,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Share my location", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Navy)
                Text(
                    text = sharingStatusText(isSharing, sharedWithCount),
                    fontSize = 12.sp,
                    color = Navy.copy(alpha = 0.75f)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = isSharing,
                onCheckedChange = onSharingChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = White,
                    checkedTrackColor = Purple,
                    uncheckedBorderColor = LightGrayBorder,
                    uncheckedTrackColor = Color(0xFFF1F1F1)
                )
            )
        }
    }
}

/** The line under "Share my location", e.g. "On - 2 contacts can see you while the app is open". */
internal fun sharingStatusText(isSharing: Boolean, sharedWithCount: Int): String = when {
    !isSharing -> "Off - your location isn't shared"
    sharedWithCount == 0 -> "On - but no contacts are ticked, so nobody can see you"
    sharedWithCount == 1 -> "On - 1 contact can see you while the app is open"
    else -> "On - $sharedWithCount contacts can see you while the app is open"
}

@Composable
private fun ContactAccessRow(
    contact: ContactItem,
    canSee: Boolean,
    onCanSeeChange: (Boolean) -> Unit
) {
    val displayName = contact.name.ifBlank { contact.username }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            // The whole row toggles, not just the small checkbox
            .toggleable(value = canSee, role = Role.Checkbox, onValueChange = onCanSeeChange)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(Lavender.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = contact.initials.ifBlank { displayName.take(1).uppercase() },
                color = Navy,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(displayName, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Navy, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (contact.name.isNotBlank()) {
                Text("@${contact.username}", fontSize = 12.sp, color = Navy.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // null: the row handles the click, so the checkbox isn't a second, separate target
        Checkbox(
            checked = canSee,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = Purple, uncheckedColor = Navy.copy(alpha = 0.5f))
        )
    }
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun SafetyNetScreenPreview() {
    SafetyNetContent(
        contacts = listOf(
            ContactItem(id = "1", username = "sam_r", name = "Sam R", initials = "SR"),
            ContactItem(id = "2", username = "jordan", initials = "J"),
            ContactItem(id = "3", username = "alex_k", name = "Alex K", initials = "AK")
        ),
        isSharing = true,
        viewers = setOf("1", "3"),
        errorMessage = null
    )
}
