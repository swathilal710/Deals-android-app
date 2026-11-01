package com.scampy_hippos.deals.ui.location

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberMarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.ui.messaging.ContactInfoBottomBar
import com.scampy_hippos.deals.ui.theme.LightGrayBorder
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.LocationViewModel

// Edmonton - only used until the contact's location arrives
private val DEFAULT_MAP_CENTER = LatLng(53.5461, -113.4938)
private const val CONTACT_ZOOM = 15f

/**
 * Shows a trusted contact's shared location on Google Maps, plus a switch to share your own.
 * The contact's pin only appears if they're sharing AND have ticked you in their Safety Net
 * (enforced by the active_locations Firestore rule).
 */
@Composable
fun ContactMapScreen(
    contact: ContactItem,
    onBack: () -> Unit,
    onExitToCover: () -> Unit,
    locationViewModel: LocationViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val contactLocation by locationViewModel.trackedUserLocation.collectAsState()
    val timeStatus by locationViewModel.locationTimeStatus.collectAsState()
    val isSharing by locationViewModel.isSharingLocation.collectAsState()
    val errorMessage by locationViewModel.errorMessage.collectAsState()

    // Follow this contact only while the map is open
    DisposableEffect(contact.id) {
        locationViewModel.startTrackingFriend(contact.id)
        onDispose { locationViewModel.stopTrackingFriend() }
    }

    // Asked only when the user turns sharing on, never on screen open
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) locationViewModel.startSharingMyLocation()
    }

    val displayName = contact.name.ifBlank { contact.username }
    val contactLatLng = contactLocation?.let { LatLng(it.latitude, it.longitude) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(DEFAULT_MAP_CENTER, 10f)
    }

    // One pin, remembered across redraws and moved when the contact's location changes
    val markerState = rememberMarkerState()

    // Jump to the contact when their location first arrives, then follow it as it moves
    LaunchedEffect(contactLatLng) {
        contactLatLng?.let {
            markerState.position = it
            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(it, CONTACT_ZOOM))
        }
    }

    Scaffold(
        bottomBar = { ContactInfoBottomBar(onClose = onExitToCover) },
        containerColor = White
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                // Your own blue dot, only once you've granted location permission
                properties = MapProperties(isMyLocationEnabled = isSharing && hasLocationPermission(context)),
                uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false)
            ) {
                if (contactLatLng != null) {
                    Marker(
                        state = markerState,
                        title = displayName,
                        snippet = timeStatus
                    )
                }
            }

            // Header: back, contact name, live / last seen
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
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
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
                        Text(displayName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
                        Text(
                            text = if (contactLatLng != null) timeStatus else "Not sharing a location",
                            fontSize = 13.sp,
                            color = Navy.copy(alpha = 0.75f)
                        )
                    }
                }
            }

            // Shown until there's a pin to look at
            if (contactLatLng == null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = White.copy(alpha = 0.95f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.LocationOff,
                            contentDescription = null,
                            tint = Navy,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = errorMessage ?: "$displayName hasn't shared a location with you yet.",
                            fontSize = 14.sp,
                            color = Navy
                        )
                    }
                }
            }

            // Share my own location with my trusted contacts
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = White,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .shadow(4.dp, RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Share my location", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Navy)
                        Text(
                            text = if (isSharing) "Contacts you've chosen in Safety Net can see you while the app is open"
                                else "Off - your location isn't shared",
                            fontSize = 11.sp,
                            color = Navy.copy(alpha = 0.7f)
                        )
                    }
                    Switch(
                        checked = isSharing,
                        onCheckedChange = { turnOn ->
                            if (!turnOn) {
                                // Also removes the last shared location, so contacts stop seeing it
                                locationViewModel.stopSharingMyLocation()
                            } else if (hasLocationPermission(context)) {
                                locationViewModel.startSharingMyLocation()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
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
    }
}
