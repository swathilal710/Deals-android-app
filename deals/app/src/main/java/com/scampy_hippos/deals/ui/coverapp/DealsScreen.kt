package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AccountBalance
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.ui.contacts.NavItem
import com.scampy_hippos.deals.ui.theme.Black
import com.scampy_hippos.deals.ui.theme.ExitPink
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.SoftBlue
import com.scampy_hippos.deals.ui.theme.TileBlue
import com.scampy_hippos.deals.ui.theme.White

// Each tile has a label, icon, and click callback.
private data class SecurityFeature(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit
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
    onHomeClick: () -> Unit = {},
    onExitToCover: () -> Unit = {},
    onLogoutClick: () -> Unit = {}
) {
    val features = listOf(
        SecurityFeature("Documents", Icons.Default.Description, onDocumentsClick),
        SecurityFeature("Notes", Icons.Default.EditNote, onNotesClick),
        SecurityFeature("Messages", Icons.AutoMirrored.Filled.Message, onMessagesClick),
        SecurityFeature("Funds", Icons.Default.AccountBalance, onFundsClick),
        SecurityFeature("24/7 Resources", Icons.Default.HealthAndSafety, onResourcesClick),
        SecurityFeature("Safety Net", Icons.Default.PersonPin, onSafetyPlanClick)
    )

    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var showProfileMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBlue.copy(alpha = 0.60f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 60.dp,
                    bottom = 75.dp
                )
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onHomeClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExitPink
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Menu",
                        tint = White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .background(
                            color = Lavender.copy(alpha = 0.30f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "DEALS",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        color = White,
                        letterSpacing = 0.5.sp
                    )
                }

                // Profile button with DropdownMenu
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .clickable { showProfileMenu = !showProfileMenu },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profile",
                            tint = Navy,
                            modifier = Modifier.size(35.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showProfileMenu,
                        onDismissRequest = { showProfileMenu = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = White
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Log Out",
                                    fontWeight = FontWeight.Bold,
                                    color = ExitPink
                                )

                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "Log Out",
                                    tint = ExitPink
                                )
                            },
                            onClick = {
                                showProfileMenu = false
                                onLogoutClick()
                            }
                        )
                    }
                }
            }

            // Space reserved for future AI Search Bar component under DEALS header
            Spacer(modifier = Modifier.height(100.dp))

            // 6 tiles
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    horizontal = 4.dp,
                    vertical = 8.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(
                    items = features,
                    key = { it.title }
                ) { feature ->
                    Button(
                        onClick = feature.onClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TileBlue,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = feature.icon,
                                contentDescription = feature.title,
                                tint = Color.Black,
                                modifier = Modifier.size(48.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = feature.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Black,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }

        // Movable Floating Pink 'X' Close Button
        Button(
            onClick = onExitToCover,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset { IntOffset(offsetX.toInt(), offsetY.toInt()) }
                .padding(end = 24.dp, bottom = 130.dp)
                .size(56.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount.x
                        offsetY += dragAmount.y
                    }
                },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = ExitPink),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Exit",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        // Bottom Navigation Bar (Rounded & Floating Pill Style)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MintBackground.copy(alpha = 0.50f))
                .padding(vertical = 15.dp, horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Call
                NavItem(
                    icon = Icons.Default.Phone,
                    label = "Call",
                    isSelected = false,
                    unselectedColor = Navy.copy(alpha = 0.7f),
                    selectedColor = Navy,
                    selectedContainerColor = PaleLavenderCard,
                    onClick = onResourcesClick
                )

                // Contacts
                NavItem(
                    icon = Icons.Default.People,
                    label = "Contacts",
                    isSelected = false,
                    unselectedColor = Navy.copy(alpha = 0.7f),
                    selectedColor = Navy,
                    selectedContainerColor = PaleLavenderCard,
                    onClick = onTrustedContactsClick
                )

                // Profile
                NavItem(
                    icon = Icons.Default.Person,
                    label = "Profile",
                    isSelected = false,
                    unselectedColor = Navy.copy(alpha = 0.7f),
                    selectedColor = Navy,
                    selectedContainerColor = PaleLavenderCard,
                    onClick = { showProfileMenu = !showProfileMenu }
                )

                // Home (Selected)
                NavItem(
                    icon = Icons.Default.Home,
                    label = "Home",
                    isSelected = true,
                    unselectedColor = Black.copy(alpha = 0.7f),
                    selectedColor = Black,
                    selectedContainerColor = PaleLavenderCard,
                    onClick = onHomeClick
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
