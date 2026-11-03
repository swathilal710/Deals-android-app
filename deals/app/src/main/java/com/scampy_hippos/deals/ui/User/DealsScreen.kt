package com.scampy_hippos.deals.ui.User

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.scampy_hippos.deals.ui.components.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.data.voice.VoiceCommand
import com.scampy_hippos.deals.ui.contacts.NavItem
import com.scampy_hippos.deals.ui.voice.VoiceCommandButton
import com.scampy_hippos.deals.ui.theme.Black
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.PaleMint
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.SoftBlue
import com.scampy_hippos.deals.ui.theme.TileBlue
import com.scampy_hippos.deals.ui.theme.White

private val LavenderHeader = Color(0xFFE2D5F8)
private val SoftPurple = Color(0xFFE5CEF7)

// Each tile has a label, icon, and click callback.
private data class SecurityFeature(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

// Accepts callbacks for all features/interactions
@Composable
fun DealsSecurityScreen(
    onDocumentsClick: () -> Unit = {},
    onNotesClick: () -> Unit = {},
    onMessagesClick: () -> Unit = {},
    onFundsClick: () -> Unit = {},
    onTrustedContactsClick: () -> Unit = {},
    onResourcesClick: () -> Unit = {},
    onSafetyPlanClick: () -> Unit = {},
    onAlertsClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onExitToCover: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onHelperClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    // Only passed for admin accounts - adds "Admin Dashboard" to the profile menu
    onAdminClick: (() -> Unit)? = null
) {
    val features = listOf(
        SecurityFeature("Documents", Icons.Default.Description, onDocumentsClick),
        SecurityFeature("Notes", Icons.Default.EditNote, onNotesClick),
        SecurityFeature("Messages", Icons.AutoMirrored.Filled.Message, onMessagesClick),
        SecurityFeature("Funds", Icons.Default.AccountBalance, onFundsClick),
        SecurityFeature("24/7 Resources", Icons.Default.HealthAndSafety, onResourcesClick),
        SecurityFeature("Safety Net", Icons.Default.PersonPin, onSafetyPlanClick)
    )

    val scrollState = rememberScrollState()
    var isMenuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Header Bar matching DocumentUploadScreen, NotesScreen, and CanadaResourcesScreen
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .shadow(elevation = 2.dp),
                color = PaleMint,
                //shape = RoundedCornerShape(bottomEnd = 120.dp)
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
                        text = "DEALS",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Navy,
                        letterSpacing = 0.5.sp
                    )

                    // Profile / Logout Menu Button in top right
                    var isProfileMenuExpanded by remember { mutableStateOf(false) }

                    Box {
                        IconButton(
                            onClick = { isProfileMenuExpanded = true },
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(12.dp, CircleShape)
                                .background(SoftPurple, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Profile",
                                tint = Navy,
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

            // 6 Security Feature Tiles Grid inside scrollable container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 60.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                features.chunked(2).forEach { rowFeatures ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        rowFeatures.forEach { feature ->
                            Card(
                                onClick = feature.onClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(140.dp),
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = Lavender)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .background(White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = feature.icon,
                                            contentDescription = feature.title,
                                            tint = Navy,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text(
                                        text = feature.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Navy,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Scripted helper chat - answers questions about the app and where to get help
                Card(
                    onClick = onHelperClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = PaleLavenderCard)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                tint = Navy,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Need help?", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Navy)
                            Text("Ask the helper", fontSize = 13.sp, color = Navy.copy(alpha = 0.75f))
                        }
                    }
                }

                // Room to scroll the last card clear of the mic button and bottom bar
                Spacer(modifier = Modifier.height(150.dp))
            }
        }

        // Scrollbar Indicator
        VerticalScrollbar(
            scrollState = scrollState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(top = 115.dp, bottom = 95.dp, end = 2.dp)
        )

        // Voice commands - reaches everything on this screen, sits just above the bottom bar on the left
        VoiceCommandButton(
            onCommand = { command ->
                when (command) {
                    VoiceCommand.DOCUMENTS -> onDocumentsClick()
                    VoiceCommand.NOTES -> onNotesClick()
                    VoiceCommand.MESSAGES -> onMessagesClick()
                    VoiceCommand.FUNDS -> onFundsClick()
                    VoiceCommand.RESOURCES -> onResourcesClick()
                    VoiceCommand.SAFETY_NET -> onSafetyPlanClick()
                    VoiceCommand.HELPER -> onHelperClick()
                    VoiceCommand.CONTACTS -> onTrustedContactsClick()
                    VoiceCommand.TUTORIAL -> onTutorialClick()
                    VoiceCommand.LOG_OUT -> onLogoutClick()
                    VoiceCommand.QUICK_EXIT -> onExitToCover()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 112.dp)
        )

        // Bottom Navigation Bar with centered Exit Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Pill background bar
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
                    // Left group: Home and Contacts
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

                    // Spacer in middle for centered Exit button
                    Spacer(modifier = Modifier.width(56.dp))

                    // Right group: Call and Profile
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
                            onClick = onResourcesClick
                        )
                        NavItem(
                            icon = Icons.Default.Person,
                            label = "Profile",
                            isSelected = false,
                            unselectedColor = Navy,
                            selectedColor = Navy,
                            selectedContainerColor = PaleLavenderCard,
                            onClick = {}
                        )
                    }
                }
            }

            // Fixed Center Quick Exit Button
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

@Preview(showBackground = true)
@Composable
fun DealsScreenPreview() {
    DealsSecurityScreen()
}

// ============================================================================
// DEALS TUTORIAL PREVIEW
// Reuses DEALS security screen components and highlights one feature per page.
// ============================================================================

enum class DealsTutorialHighlight {
    DOCUMENTS,
    CONTACTS,
    ALERTS,
    QUICK_EXIT
}

@Composable
fun DealsTutorialPreview(
    highlight: DealsTutorialHighlight,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SoftBlue.copy(alpha = 0.60f))
            .border(
                2.dp,
                Lavender.copy(alpha = 0.8f),
                RoundedCornerShape(18.dp)
            )
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Header Row
            DealsPreviewSpotlight(
                highlighted = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                DealsHeaderRowPreview()
            }

            // 2. Center Feature Tiles Grid (All 6 actual DEALS tiles)
            DealsTilesGridPreview(
                highlightedTitle = if (highlight == DealsTutorialHighlight.DOCUMENTS) "Documents" else null
            )

            // 3. Bottom Navigation Bar
            val isNavHighlighted = (highlight == DealsTutorialHighlight.CONTACTS)
            DealsPreviewSpotlight(
                highlighted = isNavHighlighted,
                badgeText = "TAP HERE",
                badgeAlignment = Alignment.TopStart,
                badgeOffsetX = 72.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                DealsBottomNavPreview(selectedTab = if (isNavHighlighted) "Contacts" else "Home")
            }
        }

        // 4. Floating Movable Exit Button
        val isExitHighlighted = (highlight == DealsTutorialHighlight.QUICK_EXIT)
        DealsPreviewSpotlight(
            highlighted = isExitHighlighted,
            badgeText = "DRAG OR TAP",
            badgeAlignment = Alignment.TopEnd,
            badgeOffsetX = (-2).dp,
            badgeOffsetY = (-6).dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(y = (-45).dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(Purple, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Exit",
                    tint = White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun DealsTilesGridPreview(highlightedTitle: String?) {
    val tiles = listOf(
        Triple("Documents", Icons.Default.Description, "Documents"),
        Triple("Notes", Icons.Default.EditNote, "Notes"),
        Triple("Messages", Icons.AutoMirrored.Filled.Message, "Messages"),
        Triple("Funds", Icons.Default.AccountBalance, "Funds"),
        Triple("24/7 Resources", Icons.Default.HealthAndSafety, "24/7 Resources"),
        Triple("Safety Net", Icons.Default.PersonPin, "Safety Net")
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tiles.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { (title, icon, _) ->
                    val isHighlighted = (title == highlightedTitle)
                    Box(
                        modifier = Modifier.weight(1f)
                    ) {
                        DealsPreviewSpotlight(
                            highlighted = isHighlighted,
                            badgeText = "TAP HERE",
                            badgeAlignment = Alignment.TopEnd,
                            badgeOffsetX = (-2).dp,
                            badgeOffsetY = (-6).dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .background(TileBlue, RoundedCornerShape(12.dp))
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = title,
                                        tint = Black,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = title,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Black
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DealsPreviewSpotlight(
    highlighted: Boolean,
    badgeText: String = "TAP HERE",
    badgeAlignment: Alignment = Alignment.TopEnd,
    badgeOffsetX: Dp = (-4).dp,
    badgeOffsetY: Dp = (-6).dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier.then(
                if (highlighted) {
                    Modifier.border(
                        width = 2.dp,
                        color = Purple,
                        shape = RoundedCornerShape(12.dp)
                    )
                } else {
                    Modifier
                        .blur(3.dp)
                        .alpha(0.4f)
                }
            ),
            content = content
        )

        if (highlighted) {
            Row(
                modifier = Modifier
                    .align(badgeAlignment)
                    .offset(x = badgeOffsetX, y = badgeOffsetY)
                    .background(
                        Purple,
                        RoundedCornerShape(6.dp)
                    )
                    .padding(
                        horizontal = 5.dp,
                        vertical = 2.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowDownward,
                    contentDescription = null,
                    tint = White,
                    modifier = Modifier.size(10.dp)
                )

                Text(
                    text = badgeText,
                    color = White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DealsHeaderRowPreview() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(Purple, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Menu, contentDescription = null, tint = White, modifier = Modifier.size(16.dp))
        }

        Box(
            modifier = Modifier
                .background(Lavender.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 2.dp)
        ) {
            Text("DEALS", fontSize = 18.sp, fontWeight = FontWeight.Black, color = White)
        }

        Icon(Icons.Default.Person, contentDescription = null, tint = Navy, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun DealsBottomNavPreview(selectedTab: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MintBackground)
            .padding(vertical = 8.dp, horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItemPreview(icon = Icons.Default.Home, label = "Home", isSelected = selectedTab == "Home")
            NavTabItemPreview(icon = Icons.Default.People, label = "Contacts", isSelected = selectedTab == "Contacts")
            NavTabItemPreview(icon = Icons.Default.Phone, label = "Call", isSelected = selectedTab == "Call")
            NavTabItemPreview(icon = Icons.Default.Person, label = "Profile", isSelected = selectedTab == "Profile")
        }
    }
}

@Composable
private fun NavTabItemPreview(icon: ImageVector, label: String, isSelected: Boolean) {
    Box(
        modifier = Modifier
            .then(
                if (isSelected) {
                    Modifier
                        .background(PaleLavenderCard, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) Navy else Navy.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
            if (isSelected) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Navy)
            }
        }
    }
}
