package com.scampy_hippos.deals.ui.location

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.model.MapPlace
import com.scampy_hippos.deals.data.model.ShelterLine
import com.scampy_hippos.deals.data.network.LocationPayload
import com.scampy_hippos.deals.data.places.SHELTERS_LAST_CHECKED
import com.scampy_hippos.deals.data.places.confidentialShelterLines
import com.scampy_hippos.deals.data.places.curatedShelters
import com.scampy_hippos.deals.ui.components.AppBottomNavigationBar
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.LightGrayBorder
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.ContactsMapViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ============================================================================
// SAFETY NET MAP
// Every contact who is sharing their location with me, on one Google Map.
// Contacts only appear if they've ticked me in their own Safety Net (the active_locations rule).
// Shelters with public addresses are green pins (tap the label to call); domestic-violence
// shelters keep their locations secret, so they're only in the "Call a shelter" list.
// ============================================================================

// Edmonton - only used until there's something to show
private val DEFAULT_MAP_CENTER = LatLng(53.5461, -113.4938)
private const val SINGLE_PIN_ZOOM = 15f
private const val FIT_PADDING_PX = 160

@Composable
fun SafetyMapScreen(
    contacts: List<ContactItem>,
    onBack: () -> Unit,
    onExitToCover: () -> Unit,
    places: List<MapPlace> = curatedShelters,
    shelterLines: List<ShelterLine> = confidentialShelterLines,
    mapViewModel: ContactsMapViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val trustedContacts = contacts.filter { it.isTrusted }
    val contactLocations by mapViewModel?.contactLocations?.collectAsState()
        ?: remember { mutableStateOf(emptyMap<String, LocationPayload>()) }

    // Follow the current contacts while the map is open
    val contactIds = trustedContacts.map { it.id }.toSet()
    LaunchedEffect(contactIds) { mapViewModel?.trackContacts(contactIds) }
    DisposableEffect(Unit) {
        onDispose { mapViewModel?.stopTracking() }
    }

    SafetyMapContent(
        contacts = trustedContacts,
        contactLocations = contactLocations,
        places = places,
        shelterLines = shelterLines,
        onBack = onBack,
        onExitToCover = onExitToCover
    )
}

@Composable
fun SafetyMapContent(
    contacts: List<ContactItem>,
    contactLocations: Map<String, LocationPayload>,
    places: List<MapPlace> = emptyList(),
    shelterLines: List<ShelterLine> = emptyList(),
    onBack: () -> Unit = {},
    onExitToCover: () -> Unit = {}
) {
    val context = LocalContext.current
    var showShelters by remember { mutableStateOf(true) }
    var showShelterLines by remember { mutableStateOf(false) }
    val dial = { phone: String -> dialNumber(context, phone) }
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()

    // Re-reads "Live" / "Last seen 5 min ago" every 30 seconds
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(DEFAULT_MAP_CENTER, 10f)
    }
    // One pin per contact, kept across redraws so they move instead of flickering
    val markerStates = remember { mutableMapOf<String, MarkerState>() }
    var mapLoaded by remember { mutableStateOf(false) }
    var hasFitted by remember { mutableStateOf(false) }

    val sharingContacts = contacts.filter { it.id in contactLocations }
    val orderedContacts = contactsForMap(contacts, contactLocations.keys)

    // Once the map is ready, show everyone sharing the first time they arrive. With nobody
    // sharing, show the shelters instead (they're always there, so they'd otherwise pull the view
    // away from contacts in another city).
    LaunchedEffect(mapLoaded, contactLocations.isNotEmpty()) {
        if (!mapLoaded || hasFitted) return@LaunchedEffect
        val points = contactLocations.values.map { LatLng(it.latitude, it.longitude) }
            .ifEmpty { places.map { LatLng(it.latitude, it.longitude) } }
        when {
            points.isEmpty() -> return@LaunchedEffect
            points.size == 1 -> cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(points.first(), SINGLE_PIN_ZOOM))
            else -> {
                val bounds = LatLngBounds.builder().apply { points.forEach { include(it) } }.build()
                cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, FIT_PADDING_PX))
            }
        }
        hasFitted = true
    }

    Box(modifier = Modifier.fillMaxSize().background(White)) {
        if (isPreview) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFE8EFE9)))
        } else {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                // Keeps Google's own buttons clear of the header and the contact strip
                contentPadding = PaddingValues(top = 120.dp, bottom = 190.dp),
                // My own blue dot - shown only on this phone, never shared
                properties = MapProperties(isMyLocationEnabled = hasLocationPermission(context)),
                uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
                onMapLoaded = { mapLoaded = true }
            ) {
                sharingContacts.forEach { contact ->
                    val payload = contactLocations.getValue(contact.id)
                    val position = LatLng(payload.latitude, payload.longitude)
                    key(contact.id) {
                        val markerState = remember { MarkerState(position) }
                        // Lets the contact chips below find this pin
                        DisposableEffect(markerState) {
                            markerStates[contact.id] = markerState
                            onDispose { markerStates.remove(contact.id) }
                        }
                        LaunchedEffect(position) { markerState.position = position }
                        val isLive = payload.getMinutesAgoStatus(now) == "Live"
                        Marker(
                            state = markerState,
                            title = contact.displayName,
                            snippet = payload.getMinutesAgoStatus(now),
                            icon = BitmapDescriptorFactory.defaultMarker(
                                if (isLive) BitmapDescriptorFactory.HUE_VIOLET else BitmapDescriptorFactory.HUE_AZURE
                            ),
                            // Older locations fade, so it's clear they may be out of date
                            alpha = if (isLive) 1f else 0.6f
                        )
                    }
                }

                if (showShelters) {
                    places.forEach { place ->
                        key("place-${place.id}") {
                            Marker(
                                state = remember { MarkerState(LatLng(place.latitude, place.longitude)) },
                                title = place.name,
                                snippet = place.details.ifBlank { place.kind.label },
                                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN),
                                // Tapping the label opens the dialer with their number (nothing is dialled yet)
                                onInfoWindowClick = { if (place.phone.isNotBlank()) dial(place.phone) }
                            )
                        }
                    }
                }
            }
        }

        // Header: back, title, how many are sharing
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PaleMint,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .shadow(4.dp, RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier.padding(8.dp),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text("Contacts map", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
                    Text(
                        text = mapSharingSummary(sharingContacts.size, contacts.size),
                        fontSize = 13.sp,
                        color = Navy.copy(alpha = 0.75f)
                    )
                }
                if (places.isNotEmpty()) {
                    FilterChip(
                        selected = showShelters,
                        onClick = { showShelters = !showShelters },
                        label = { Text("Shelters", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Purple,
                            selectedLabelColor = White,
                            labelColor = Navy
                        )
                    )
                }
            }
        }

        // Contacts along the bottom - tap one sharing with you to jump to them
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            if (shelterLines.isNotEmpty()) {
                Surface(
                    onClick = { showShelterLines = true },
                    shape = RoundedCornerShape(16.dp),
                    color = Purple,
                    shadowElevation = 4.dp,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Call a shelter", color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (orderedContacts.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(orderedContacts, key = { it.id }) { contact ->
                        val payload = contactLocations[contact.id]
                        ContactMapChip(
                            contact = contact,
                            status = payload?.getMinutesAgoStatus(now) ?: "Not sharing with you",
                            isSharing = payload != null,
                            onClick = {
                                val markerState = markerStates[contact.id] ?: return@ContactMapChip
                                scope.launch {
                                    cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(markerState.position, SINGLE_PIN_ZOOM))
                                    markerState.showInfoWindow()
                                }
                            }
                        )
                    }
                }
            }

            AppBottomNavigationBar(onClose = onExitToCover)
        }
    }

    if (showShelterLines) {
        ShelterLinesDialog(
            shelterLines = shelterLines,
            onCall = dial,
            onDismiss = { showShelterLines = false }
        )
    }
}

@Composable
private fun ShelterLinesDialog(
    shelterLines: List<ShelterLine>,
    onCall: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Call a shelter", color = Navy, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Women's shelters keep their addresses private to keep everyone safe, so they " +
                        "aren't on the map. Call and they'll tell you where to go. If you're in danger, call 911.",
                    fontSize = 13.sp,
                    color = Navy.copy(alpha = 0.8f)
                )
                shelterLines.forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(line.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                            Text(line.serves, fontSize = 12.sp, color = Navy.copy(alpha = 0.7f))
                            Text(line.phone, fontSize = 13.sp, color = Purple)
                        }
                        IconButton(
                            onClick = { onCall(line.phone) },
                            modifier = Modifier
                                .size(40.dp)
                                .background(Purple, CircleShape)
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = "Call ${line.name}", tint = White)
                        }
                    }
                }
                Text(
                    text = "Numbers last checked $SHELTERS_LAST_CHECKED.",
                    fontSize = 11.sp,
                    color = Navy.copy(alpha = 0.5f)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Purple) }
        }
    )
}

/** Opens the phone app with [phone] filled in - the person still chooses to call. */
private fun dialNumber(context: Context, phone: String) {
    val intent = Intent(Intent.ACTION_DIAL, "tel:${phone.filter { it.isDigit() || it == '+' }}".toUri())
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No phone app found. The number is $phone", Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun ContactMapChip(
    contact: ContactItem,
    status: String,
    isSharing: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = isSharing,
        shape = RoundedCornerShape(16.dp),
        color = White,
        shadowElevation = 4.dp,
        modifier = Modifier.width(170.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(if (isSharing) Lavender.copy(alpha = 0.6f) else LightGrayBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contact.initials.ifBlank { contact.displayName.take(1).uppercase() },
                    color = Navy.copy(alpha = if (isSharing) 1f else 0.5f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = contact.displayName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Navy.copy(alpha = if (isSharing) 1f else 0.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = status,
                    fontSize = 11.sp,
                    color = if (status == "Live") Purple else Navy.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val ContactItem.displayName: String get() = name.ifBlank { username }

/** Contacts sharing with me first, then the rest; each group keeps the contact list's order. */
internal fun contactsForMap(contacts: List<ContactItem>, sharingIds: Set<String>): List<ContactItem> =
    contacts.sortedBy { it.id !in sharingIds }

/** The line under "Contacts map". */
internal fun mapSharingSummary(sharingCount: Int, contactCount: Int): String = when {
    contactCount == 0 -> "Add trusted contacts to see them here"
    sharingCount == 0 -> "None of your contacts are sharing with you right now"
    else -> "$sharingCount of $contactCount ${if (contactCount == 1) "contact" else "contacts"} sharing with you"
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun SafetyMapScreenPreview() {
    SafetyMapContent(
        contacts = listOf(
            ContactItem(id = "1", username = "sam_r", name = "Sam R", initials = "SR"),
            ContactItem(id = "2", username = "jordan", initials = "J"),
            ContactItem(id = "3", username = "alex_k", name = "Alex K", initials = "AK")
        ),
        contactLocations = mapOf(
            "3" to LocationPayload(userId = "3", latitude = 53.54, longitude = -113.49, timestamp = System.currentTimeMillis())
        ),
        places = curatedShelters,
        shelterLines = confidentialShelterLines
    )
}
