package com.scampy_hippos.deals.ui.secureapp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.scampy_hippos.deals.ui.documents.DocumentUploadScreen
import com.scampy_hippos.deals.ui.resources.CanadaResourcesScreen
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple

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
fun SecureApp(
    onExitClick: () -> Unit = {} // Added parameter with default lambda
) {
    var currentScreen by remember {
        mutableStateOf(SecureScreen.HOME)
    }

    when (currentScreen) {
        SecureScreen.HOME -> {
            SecureHomeContent(
                onDocsClick = {
                    currentScreen = SecureScreen.DOCS
                },
                onLocationClick = {
                    currentScreen = SecureScreen.LOCATION
                },
                onResClick = {
                    currentScreen = SecureScreen.RESOURCES
                },
                onFundsClick = {
                    currentScreen = SecureScreen.FUNDS
                },
                onReportClick = {
                    currentScreen = SecureScreen.REPORT
                },
                onSettingsClick = {
                    currentScreen = SecureScreen.SETTINGS
                },
                onMessagesClick = {
                    currentScreen = SecureScreen.MESSAGES
                },
                onEmergencyClick = {
                    currentScreen = SecureScreen.EMERGENCY
                },
                onExitClick = onExitClick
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

// Actual UI implementation

@Composable
fun SecureHomeContent(
    onDocsClick: () -> Unit,
    onLocationClick: () -> Unit,
    onResClick: () -> Unit,
    onFundsClick: () -> Unit,
    onReportClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onEmergencyClick: () -> Unit,
    onExitClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(30.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "DEALS Secure",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onDocsClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Navy,
                contentColor = Color.White
            )
        ) {
            Text("Documents")
        }

        Button(
            onClick = onLocationClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Navy,
                contentColor = Color.White
            )
        ) {
            Text("Location")
        }

        Button(
            onClick = onResClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Navy,
                contentColor = Color.White
            )
        ) {
            Text("Resources")
        }

        Button(
            onClick = onFundsClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Navy,
                contentColor = Color.White
            )
        ) {
            Text("Funds")
        }

        Button(
            onClick = onReportClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Navy,
                contentColor = Color.White
            )
        ) {
            Text("Report")
        }

        Button(
            onClick = onSettingsClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Navy,
                contentColor = Color.White
            )
        ) {
            Text("Settings")
        }

        Button(
            onClick = onMessagesClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Navy,
                contentColor = Color.White
            )
        ) {
            Text("Messages")
        }

        Button(
            onClick = onEmergencyClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Navy,
                contentColor = Color.White
            )
        ) {
            Text("Emergency")
        }

        Button(
            onClick = onExitClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Purple,
                contentColor = Color.White
            )
        ) {
            Text("** QUICK EXIT **")
        }
    }
}

// DOCUMENTS
@Composable
fun DocsScreen(
    onBack: () -> Unit
) {
    DocumentUploadScreen(
        onBack = onBack
    )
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
    CanadaResourcesScreen(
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
            Text("Back to Secure Home")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SecureAppPreview() {
    SecureApp(onExitClick = {})
}