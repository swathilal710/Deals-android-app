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
import kotlinx.coroutines.withContext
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
import com.scampy_hippos.deals.viewmodel.LoginViewModel // Added missing ViewModel import
import com.scampy_hippos.deals.ui.resources.CanadaResourcesScreen
import com.scampy_hippos.deals.ui.notes.NotesScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.ViewModel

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

    var currentScreen by remember {
        mutableStateOf(AppNavScreen.COVER_TUTORIAL)
    }
    var isLoggingOut by remember { mutableStateOf(false) }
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
            println("NAV_DEBUG: Entered LOGIN branch in DealsApp")
            val localLoginViewModel: LoginViewModel = viewModel(
                factory = remember {
                    object : androidx.lifecycle.ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return LoginViewModel(authRepository) as T
                        }
                    }
                }
            )

            LoginScreen(
                authRepository = authRepository,
                loginViewModel = localLoginViewModel,
                onCreateAccount = { currentScreen = AppNavScreen.CREATE_ACCOUNT },
                onForgotPassword = {},
                onBypass = {
                    println("NAV_DEBUG: LoginScreen triggered onBypass!")
                    currentScreen = AppNavScreen.PASSCODE
                },
                onLoginSuccess = { userRole ->
                    // 2. Intercept and block the redirection loop if a logout action is currently running
                    if (isLoggingOut) {
                        println("NAV_DEBUG: Blocked an automated onLoginSuccess loop during logout!")
                        // Safely reset the lock once the initial UI rendering frame clears out
                        isLoggingOut = false
                    } else {
                        println("NAV_DEBUG: LoginScreen triggered legitimate onLoginSuccess!")
                        currentScreen = AppNavScreen.PASSCODE
                    }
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
            println("NAV_DEBUG: Entered PASSCODE branch in DealsApp")
            // Local instantiation ensures passcode attempt states and indicators are empty
            val localPasscodeViewModel: PasscodeViewModel = viewModel()

            PasscodeLoginScreen(
                passcodeViewModel = localPasscodeViewModel,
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
                onExitToCover = { currentScreen = AppNavScreen.COVER },
                onDocumentsClick = { currentScreen = AppNavScreen.DOCUMENT_UPLOAD },
                onNotesClick = { currentScreen = AppNavScreen.NOTES },
                onMessagesClick = {},
                onTrustedContactsClick = { currentScreen = AppNavScreen.TRUSTED_CONTACTS },
                onResourcesClick = { currentScreen = AppNavScreen.RESOURCES },
                onSafetyPlanClick = {},
                onAlertsClick = { currentScreen = AppNavScreen.ALERTS },
                onTutorialClick = { currentScreen = AppNavScreen.DEALS_TUTORIAL },
                onLogoutClick = {
                    // 3. Activate the navigation transition lock immediately
                    isLoggingOut = true

                    scope.launch {
                        val manager = PasscodeManager(context)
                        manager.clearPasscode()
                        manager.setSkippedPasscode(false)
                        manager.clearFailedAttemptsMemory()

                        authRepository.logoutUser()

                        withContext(kotlinx.coroutines.Dispatchers.Main) {
                            currentScreen = AppNavScreen.LOGIN
                        }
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
