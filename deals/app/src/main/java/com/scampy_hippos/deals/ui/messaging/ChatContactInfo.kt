// This file implements the Contact Info screen matched exactly to the reference design.

package com.scampy_hippos.deals.ui.messaging

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PermContactCalendar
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.ui.theme.*

@Composable
fun ChatDetailScreen(
    contact: ContactItem,
    onBack: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onCallClick: () -> Unit = {},
    onContactCardClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onSafetyNetClick: () -> Unit = {}
) {
    Scaffold(
        bottomBar = { ContactInfoBottomBar() },
        containerColor = White
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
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
                    onClick = onBack,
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
                text = contact.name.ifBlank { "Stacy" },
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

            // Location + SafetyNet Pink Banner
            Surface(
                onClick = onSafetyNetClick,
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
                            text = "Edmonton, AB",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Navy
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "SafetyNet",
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
                    // Phone Field
                    Column {
                        Text(
                            text = "Phone",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Navy.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "780 - 123 - 4567",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Navy
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(
                            color = Color(0xFFA8D5B5),
                            thickness = 1.dp
                        )
                    }

                    // Name Field
                    Column {
                        Text(
                            text = "Name",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Navy.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = contact.name.ifBlank { "Stacy Anderson" },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Navy
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(
                            color = Color(0xFFA8D5B5),
                            thickness = 1.dp
                        )
                    }

                    // Notes Field
                    Column {
                        Text(
                            text = "Notes",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Navy.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Door code is 1726",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Navy
                        )
                        Text(
                            text = "Out of town til November",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Navy
                        )
                    }
                }
            }
        }
    }
}

// --- Bottom Action Navigation Bar ---
@Composable
fun ContactInfoBottomBar() {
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
                    onClick = { /* Close action */ },
                    shape = CircleShape,
                    containerColor = Purple,
                    contentColor = White,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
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
    name = "Chat Detail - Exact Design Preview",
    device = "spec:width=411dp,height=891dp"
)
@Composable
fun ChatContactInfoScreenPreview() {
    MaterialTheme {
        ChatDetailScreen(
            contact = ContactItem(
                id = "1",
                name = "Stacy",
                username = "stacy_anderson",
                initials = "S"
            )
        )
    }
}