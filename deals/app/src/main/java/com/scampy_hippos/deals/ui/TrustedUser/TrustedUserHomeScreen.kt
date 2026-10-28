package com.scampy_hippos.deals.ui.TrustedUser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.ui.components.VerticalScrollbar
import com.scampy_hippos.deals.ui.contacts.NavItem
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White

private data class DashboardCardData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun TrustedUserHomeScreen(
    connectedContacts: List<ContactItem> = emptyList(),
    onContactClick: (ContactItem) -> Unit = {},
    onTrustedContactsClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onLocationClick: () -> Unit = {},
    onCheckInsClick: () -> Unit = {},
    onAlertsClick: () -> Unit = {},
    onSafetyGuideClick: () -> Unit = {},
    onCallClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onExitToCover: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onAdminClick: (() -> Unit)? = null
) {
    val scrollState = rememberScrollState()
    var isMenuExpanded by remember { mutableStateOf(false) }
    var isProfileMenuExpanded by remember { mutableStateOf(false) }

    val cards = listOf(
        DashboardCardData(
            title = "Shared Location",
            subtitle = "View an explicitly shared location",
            icon = Icons.Outlined.LocationOn,
            onClick = onLocationClick
        ),
        DashboardCardData(
            title = "Check-ins",
            subtitle = "See scheduled check-ins and their statuses",
            icon = Icons.Outlined.EventAvailable,
            onClick = onCheckInsClick
        ),
        DashboardCardData(
            title = "Alerts",
            subtitle = "Review notifications that need attention",
            icon = Icons.Outlined.NotificationsNone,
            onClick = onAlertsClick
        ),
        DashboardCardData(
            title = "Safety Guide",
            subtitle = "Learn how to respond safely",
            icon = Icons.AutoMirrored.Outlined.MenuBook,
            onClick = onSafetyGuideClick
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // Header Bar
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
                        .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box {
                        IconButton(
                            onClick = { isMenuExpanded = true },
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(12.dp, RoundedCornerShape(14.dp))
                                .background(Purple, RoundedCornerShape(14.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Menu",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = isMenuExpanded,
                            onDismissRequest = { isMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("DEALS Tutorial") },
                                onClick = {
                                    isMenuExpanded = false
                                    onTutorialClick()
                                }
                            )
                        }
                    }

                    Text(
                        text = "Dashboard",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = Navy,
                        letterSpacing = 0.5.sp
                    )

                    Box {
                        IconButton(
                            onClick = { isProfileMenuExpanded = true },
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(12.dp, CircleShape)
                                .background(Purple, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonOutline,
                                contentDescription = "Profile",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = isProfileMenuExpanded,
                            onDismissRequest = { isProfileMenuExpanded = false }
                        ) {
                            if (onAdminClick != null) {
                                DropdownMenuItem(
                                    text = { Text("Admin Dashboard") },
                                    onClick = {
                                        isProfileMenuExpanded = false
                                        onAdminClick()
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.AdminPanelSettings,
                                            contentDescription = "Admin Dashboard"
                                        )
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Log Out") },
                                onClick = {
                                    isProfileMenuExpanded = false
                                    onLogoutClick()
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "Log Out"
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Scrollable Body Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // Subheader
                Text(
                    text = "Stay connected with your trusted contacts",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Navy.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                // Connected People Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Lavender.copy(alpha = 0.8f), RoundedCornerShape(22.dp)),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        // Header Row inside Card
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onTrustedContactsClick() }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.People,
                                contentDescription = null,
                                tint = Navy,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Connected People",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Navy
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val displayContacts = if (connectedContacts.isNotEmpty()) {
                            connectedContacts
                        } else {
                            listOf(
                                ContactItem(id = "1", username = "Name", name = "Name"),
                                ContactItem(id = "2", username = "Name", name = "Name")
                            )
                        }

                        displayContacts.forEachIndexed { index, contact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onContactClick(contact) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(PaleMint, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = Color(0xFF388E3C),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name.ifBlank { contact.username.ifBlank { "Name" } },
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Navy
                                    )
                                    Text(
                                        text = "Connected · Last check-in: time AM/PM",
                                        fontSize = 12.sp,
                                        color = Navy.copy(alpha = 0.65f)
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Details",
                                    tint = Navy.copy(alpha = 0.5f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            //this is a horizontal divider between the contacts
                            if (index < displayContacts.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    color = Color(0xFFEDF2F7)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 2x2 Grid Layout for Quick Actions
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DashboardTile(
                            data = cards[0],
                            modifier = Modifier.weight(1f)
                        )
                        DashboardTile(
                            data = cards[1],
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DashboardTile(
                            data = cards[2],
                            modifier = Modifier.weight(1f)
                        )
                        DashboardTile(
                            data = cards[3],
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(120.dp))
            }
        }

        // Scrollbar Indicator on Right Margin
        VerticalScrollbar(
            scrollState = scrollState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(top = 115.dp, bottom = 95.dp, end = 2.dp)
        )

        // Bottom Navigation Bar with Centered Floating Exit Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(PaleMint)
                    .padding(vertical = 12.dp, horizontal = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Group: Home & Contacts
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NavItem(
                            icon = Icons.Default.Home,
                            label = "Home",
                            isSelected = true,
                            unselectedColor = Navy.copy(alpha = 0.7f),
                            selectedColor = Navy,
                            selectedContainerColor = White,
                            onClick = onHomeClick
                        )
                        NavItem(
                            icon = Icons.Default.People,
                            label = "Contacts",
                            isSelected = false,
                            unselectedColor = Navy,
                            selectedColor = Navy,
                            selectedContainerColor = PaleLavenderCard,
                            onClick = onTrustedContactsClick
                        )
                    }

                    Spacer(modifier = Modifier.width(56.dp))

                    // Right Group: Call & Profile
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NavItem(
                            icon = Icons.Default.Phone,
                            label = "Call",
                            isSelected = false,
                            unselectedColor = Navy,
                            selectedColor = Navy,
                            selectedContainerColor = PaleLavenderCard,
                            onClick = onCallClick
                        )
                        NavItem(
                            icon = Icons.Default.Person,
                            label = "Profile",
                            isSelected = false,
                            unselectedColor = Navy,
                            selectedColor = Navy,
                            selectedContainerColor = PaleLavenderCard,
                            onClick = onProfileClick
                        )
                    }
                }
            }

            // Center Quick Exit FAB
            FloatingActionButton(
                onClick = onExitToCover,
                containerColor = Purple,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-10).dp)
                    .size(56.dp)
                    .shadow(elevation = 8.dp, shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Quick Exit to Cover",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun DashboardTile(
    data: DashboardCardData,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = data.onClick,
        modifier = modifier.height(150.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Lavender)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(15.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = data.icon,
                contentDescription = data.title,
                tint = Navy,
                modifier = Modifier.size(28.dp)
            )

            Column {
                Text(
                    text = data.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = data.subtitle,
                    fontSize = 12.sp,
                    color = Navy.copy(alpha = 0.7f),
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TrustedUserHomeScreenPreview() {
    TrustedUserHomeScreen()
}
