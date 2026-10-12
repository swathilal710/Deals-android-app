package com.scampy_hippos.deals.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.scampy_hippos.deals.data.local.PasscodeManager
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.ui.contacts.TrustedContactsScreen
import com.scampy_hippos.deals.ui.coverapp.DealsSecurityScreen
import com.scampy_hippos.deals.ui.coverapp.HomeScreen
import com.scampy_hippos.deals.ui.documents.DocumentUploadScreen
import com.scampy_hippos.deals.ui.login.LoginScreen
import com.scampy_hippos.deals.ui.login.PasscodeLoginScreen
import com.scampy_hippos.deals.ui.signup.CreateAccountScreen
import com.scampy_hippos.deals.ui.tutorial.CoverTutorialPages
import com.scampy_hippos.deals.ui.tutorial.DealsTutorialPages
import com.scampy_hippos.deals.ui.tutorial.TutorialScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scampy_hippos.deals.viewmodel.PasscodeViewModel
import com.scampy_hippos.deals.ui.resources.CanadaResourcesScreen
import com.scampy_hippos.deals.ui.notes.NotesScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

enum class AppNavScreen {
    COVER_TUTORIAL,
    DEALS_TUTORIAL,
    COVER,
    LOGIN,
    CREATE_ACCOUNT,
    PASSCODE,
    SECURE_APP,
    DOCUMENT_UPLOAD,
    ALERTS,
    TRUSTED_CONTACTS,
    RESOURCES,
    NOTES
}

@Composable
fun DealsApp() {
    val authRepository = remember { AuthRepository() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Shared ViewModel instance to clear UI cache alongside database values
    val passcodeViewModel: PasscodeViewModel = viewModel()

    var currentScreen by remember {
        mutableStateOf(AppNavScreen.COVER_TUTORIAL)
    }

    when (currentScreen) {
        AppNavScreen.COVER_TUTORIAL -> {
            TutorialScreen(
                pages = CoverTutorialPages,
                onLoginClick = {
                    currentScreen = AppNavScreen.LOGIN
                },
                onGetStartedClick = {
                    currentScreen = AppNavScreen.CREATE_ACCOUNT
                },
                onCloseClick = {
                    currentScreen = AppNavScreen.COVER
                }
            )
        }

        AppNavScreen.DEALS_TUTORIAL -> {
            TutorialScreen(
                pages = DealsTutorialPages,
                showAuthButtons = false,
                onGetStartedClick = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onCloseClick = {
                    currentScreen = AppNavScreen.SECURE_APP
                }
            )
        }

        AppNavScreen.COVER -> {
            HomeScreen(
                onCartClick = {
                    currentScreen = AppNavScreen.PASSCODE
                },
                onProfileClick = {
                    currentScreen = AppNavScreen.LOGIN
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.COVER_TUTORIAL
                }
            )
        }

        AppNavScreen.LOGIN -> {
            LoginScreen(
                authRepository = authRepository,
                onCreateAccount = {
                    currentScreen = AppNavScreen.CREATE_ACCOUNT
                },
                onForgotPassword = {
                },
                onBypass = {
                    currentScreen = AppNavScreen.PASSCODE
                },
                onLoginSuccess = { _ ->
                    currentScreen = AppNavScreen.PASSCODE
                }
            )
        }

        AppNavScreen.CREATE_ACCOUNT -> {
            CreateAccountScreen(
                onBack = {
                    currentScreen = AppNavScreen.LOGIN
                }
            )
        }

        AppNavScreen.PASSCODE -> {
            PasscodeLoginScreen(
                passcodeViewModel = passcodeViewModel,
                onSuccess = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onSkip = {
                    currentScreen = AppNavScreen.COVER
                }
            )
        }

        AppNavScreen.DOCUMENT_UPLOAD -> {
            DocumentUploadScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onCoverBack = {
                    currentScreen = AppNavScreen.COVER
                }
            )
        }

        AppNavScreen.SECURE_APP -> {
            DealsSecurityScreen(
                onExitToCover = {
                    currentScreen = AppNavScreen.COVER
                },
                onDocumentsClick = {
                    currentScreen = AppNavScreen.DOCUMENT_UPLOAD
                },
                onNotesClick = {
                    currentScreen = AppNavScreen.NOTES
                },
                onMessagesClick = {
                },
                onTrustedContactsClick = {
                    currentScreen = AppNavScreen.TRUSTED_CONTACTS
                },
                onResourcesClick = {
                    currentScreen = AppNavScreen.RESOURCES
                },
                onSafetyPlanClick = {
                },
                onAlertsClick = {
                    currentScreen = AppNavScreen.ALERTS
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.DEALS_TUTORIAL
                },
                onLogoutClick = {
                    // Synchronously schedules disk wipe and UI model state reset before navigation
                    scope.launch {
                        PasscodeManager(context).clearPasscode()
                        passcodeViewModel.clearAndResetOnLogout()
                        currentScreen = AppNavScreen.LOGIN
                    }
                }
            )
        }

        AppNavScreen.ALERTS -> {
            Surface(
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Alerts Screen",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Button(
                            onClick = { currentScreen = AppNavScreen.SECURE_APP }
                        ) {
                            Text("Back to Security")
                        }
                    }
                }
            }
        }

        AppNavScreen.TRUSTED_CONTACTS -> {
            TrustedContactsScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onExitToCover = {
                    currentScreen = AppNavScreen.COVER
                }
            )
        }

        AppNavScreen.NOTES -> {
            NotesScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                }
            )
        }

        AppNavScreen.RESOURCES -> {
            CanadaResourcesScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                }
            )
        }
    }
}



