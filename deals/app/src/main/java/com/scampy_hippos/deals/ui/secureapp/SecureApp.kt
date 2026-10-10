package com.scampy_hippos.deals.ui.secureapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.ui.components.DocumentUploadSection
import com.scampy_hippos.deals.ui.components.UploadedFilesSection
import com.scampy_hippos.deals.ui.coverapp.DealsSecurityScreen


// All screens/tabs within the secure app:
enum class SecureScreen {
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

// Make button functionality - click button to go to screen.
@Composable
fun SecureApp() {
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
                    // Navigate to notes if needed
                },
                onMessagesClick = {
                    currentScreen = SecureScreen.MESSAGES
                },
                onTrustedContactsClick = {
                    // Navigate to trusted contacts
                },
                onResourcesClick = {
                    currentScreen = SecureScreen.RESOURCES
                },
                onSafetyPlanClick = {
                    // Navigate to safety plan
                },
                onHomeClick = {
                    // Home action
                },
                onExitToCover = {
                    // Exit action
                }
            )
        }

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

// DOCUMENTS

@Composable
fun DocsScreen(
    onBack: () -> Unit
) {
    val ScreenBlue = Color(0xFFC3CEE3)
    val ExitPink = Color(0xFFA7479F)
    val White = Color(0xFFFFFFFF)
    val DarkNavy = Color(0xFF17294B)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBlue)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ExitPink),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Text("←", fontSize = 22.sp, color = White)
            }

            Text(
                text = "DOCUMENTS",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DarkNavy,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.size(42.dp))
        }

        DocumentUploadSection()
        UploadedFilesSection()
    }
}

// LOCATION

@Composable
fun LocationScreen(
    onBack: () -> Unit
) {
    SimpleSecureScreen(
        title = "Location",
        onBack = onBack
    )
}

// RESOURCES

@Composable
fun ResourcesScreen(
    onBack: () -> Unit
) {
    SimpleSecureScreen(
        title = "Resources",
        onBack = onBack
    )
}

// FUNDS

@Composable
fun FundsScreen(
    onBack: () -> Unit
) {
    SimpleSecureScreen(
        title = "Funds",
        onBack = onBack
    )
}

// REPORT

@Composable
fun ReportScreen(
    onBack: () -> Unit
) {
    SimpleSecureScreen(
        title = "Report",
        onBack = onBack
    )
}

// SETTINGS

@Composable
fun SettingsScreen(
    onBack: () -> Unit
) {
    SimpleSecureScreen(
        title = "Settings",
        onBack = onBack
    )
}


// MESSAGES

@Composable
fun MessagesScreen(
    onBack: () -> Unit
) {
    SimpleSecureScreen(
        title = "Messages",
        onBack = onBack
    )
}

// EMERGENCY

@Composable
fun EmergencyScreen(
    onBack: () -> Unit
) {
    SimpleSecureScreen(
        title = "Emergency",
        onBack = onBack
    )
}


// BASIC PLACEHOLDER

@Composable
fun SimpleSecureScreen(
    title: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(30.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(30.dp))
        Button(
            onClick = onBack
        ) {
            Text("Back")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SecureAppPreview() {
    SecureApp()
}
