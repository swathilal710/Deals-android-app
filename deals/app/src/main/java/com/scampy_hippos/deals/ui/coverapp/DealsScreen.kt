package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.ui.secureapp.DocsScreen
import com.scampy_hippos.deals.ui.secureapp.EmergencyScreen
import com.scampy_hippos.deals.ui.secureapp.FundsScreen
import com.scampy_hippos.deals.ui.secureapp.LocationScreen
import com.scampy_hippos.deals.ui.secureapp.MessagesScreen
import com.scampy_hippos.deals.ui.secureapp.ReportScreen
import com.scampy_hippos.deals.ui.secureapp.ResourcesScreen
import com.scampy_hippos.deals.ui.secureapp.SecureScreen
import com.scampy_hippos.deals.ui.secureapp.SettingsScreen
import com.scampy_hippos.deals.ui.theme.Black
import com.scampy_hippos.deals.ui.theme.ExitPink
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.SoftBlue
import com.scampy_hippos.deals.ui.theme.TileBlue

private val HomeLavender = Color(0xFFC4A8F2)
private val White = Color(0xFFFFFFFF)

// Each tile has a label, icon, and click callback.
private data class SecurityFeature(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

enum class DealsAppScreens {
    HOME,
    DOCS,
    LOCATION,
    RESOURCES,
    FUNDS,
    REPORT,
    SETTINGS,
    MESSAGES,
    EMERGENCY
}

@Composable
fun SecureApp(
    onExitToCover: () -> Unit = {}
) {
    var currentScreen by remember {
        mutableStateOf(SecureScreen.HOME)
    }

    when (currentScreen) {
        SecureScreen.HOME -> {
            DealsSecurityScreen(
                onDocumentsClick = {
                    currentScreen = SecureScreen.DOCS
                },
                onNotesClick = {
                    currentScreen = SecureScreen.REPORT
                },
                onMessagesClick = {
                    currentScreen = SecureScreen.MESSAGES
                },
                onTrustedContactsClick = {
                    currentScreen = SecureScreen.LOCATION
                },
                onResourcesClick = {
                    currentScreen = SecureScreen.RESOURCES
                },
                onSafetyPlanClick = {
                    currentScreen = SecureScreen.FUNDS
                },
                onHomeClick = {
                    currentScreen = SecureScreen.HOME
                },
                onExitToCover = onExitToCover
            )
        }

        // And once on that screen, can click to return to the homepage.
        SecureScreen.DOCS -> {
            DocsScreen(
                onBack = {
                    currentScreen = SecureScreen.HOME
                }
            )
        }

        SecureScreen.LOCATION -> {
            LocationScreen(
                onBack = {
                    currentScreen = SecureScreen.HOME
                }
            )
        }

        SecureScreen.RESOURCES -> {
            ResourcesScreen(
                onBack = {
                    currentScreen = SecureScreen.HOME
                }
            )
        }

        SecureScreen.FUNDS -> {
            FundsScreen(
                onBack = {
                    currentScreen = SecureScreen.HOME
                }
            )
        }

        SecureScreen.REPORT -> {
            ReportScreen(
                onBack = {
                    currentScreen = SecureScreen.HOME
                }
            )
        }

        SecureScreen.SETTINGS -> {
            SettingsScreen(
                onBack = {
                    currentScreen = SecureScreen.HOME
                }
            )
        }

        SecureScreen.MESSAGES -> {
            MessagesScreen(
                onBack = {
                    currentScreen = SecureScreen.HOME
                }
            )
        }

        SecureScreen.EMERGENCY -> {
            EmergencyScreen(
                onBack = {
                    currentScreen = SecureScreen.HOME
                }
            )
        }
    }
}

// Accepts callbacks for all features/interactions
@Composable
fun DealsSecurityScreen(
    onDocumentsClick: () -> Unit = {},
    onNotesClick: () -> Unit = {},
    onMessagesClick: () -> Unit = {},
    onTrustedContactsClick: () -> Unit = {},
    onResourcesClick: () -> Unit = {},
    onSafetyPlanClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onExitToCover: () -> Unit = {}
) {
    val features = listOf(
        SecurityFeature("Documents", Icons.Default.Description, onDocumentsClick),
        SecurityFeature("Notes", Icons.Default.EditNote, onNotesClick),
        SecurityFeature("Messages", Icons.AutoMirrored.Filled.Message, onMessagesClick),
        SecurityFeature("Trusted Contacts", Icons.Default.People, onTrustedContactsClick),
        SecurityFeature("24/7 Resources", Icons.Default.HealthAndSafety, onResourcesClick),
        SecurityFeature("Safety Net", Icons.Default.PersonPin, onSafetyPlanClick)
    )

    // Softblue Background, screen padding
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBlue.copy(alpha = 0.70f))
            .padding(
                start = 20.dp,
                end = 20.dp,
                top = 60.dp,
                bottom = 15.dp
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
                        color = HomeLavender.copy(alpha = 0.30f),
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
                    color = Color(0xFFDCE5F8),
                    letterSpacing = 0.5.sp
                )
            }

            // Profile button
            Box(
                modifier = Modifier.size(42.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = Navy,
                    modifier = Modifier.size(35.dp)
                )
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

        // Bottom navigation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = Navy,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(
                    horizontal = 14.dp,
                    vertical = 10.dp
                ),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onResourcesClick,
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExitPink
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = "Resources",
                    tint = White,
                    modifier = Modifier.size(25.dp)
                )
            }

            Button(
                onClick = onHomeClick,
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HomeLavender
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Home",
                    tint = Navy,
                    modifier = Modifier.size(28.dp)
                )
            }

            Button(
                onClick = onExitToCover,
                modifier = Modifier.size(58.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExitPink
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Exit",
                    tint = White,
                    modifier = Modifier.size(32.dp)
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