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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

enum class AppNavScreen {
    COVER_TUTORIAL,
    DEALS_TUTORIAL,
    COVER,
    LOGIN,
    CREATE_ACCOUNT,
    PASSCODE_SETUP,
    PASSCODE_CART,
    SECURE_APP,
    DOCUMENT_UPLOAD,
    ALERTS,
    TRUSTED_CONTACTS
}

@Composable
fun DealsApp() {
    val authRepository = remember { AuthRepository() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val passcodeManager = remember {
        PasscodeManager(context)
    }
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
                    currentScreen = AppNavScreen.PASSCODE_CART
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
                onForgotPassword = {},
                onLoginSuccess = { _ ->
                    coroutineScope.launch {
                        val passcodeSet = passcodeManager.isPasscodeSet()
                        val passcodeSkipped = passcodeManager.hasSkippedPasscode()

                        currentScreen = if (passcodeSet || passcodeSkipped) {
                            AppNavScreen.COVER
                        } else {
                            AppNavScreen.PASSCODE_SETUP
                        }
                    }
                }
            )
        }

        AppNavScreen.CREATE_ACCOUNT -> {
            CreateAccountScreen(
                onBack = {
                    currentScreen = AppNavScreen.LOGIN
                },
                onAccountCreated = {
                    currentScreen = AppNavScreen.LOGIN
                }
            )
        }

        AppNavScreen.PASSCODE_SETUP -> {
            PasscodeLoginScreen(
                onCreationSuccess = {
                    currentScreen = AppNavScreen.COVER
                },
                onVerificationSuccess = {
                    currentScreen = AppNavScreen.COVER
                },
                onSkip = {
                    currentScreen = AppNavScreen.COVER
                }
            )
        }


        AppNavScreen.PASSCODE_CART -> {
            PasscodeLoginScreen(
                isCartEntry = true,

                onCreationSuccess = {
                    currentScreen = AppNavScreen.SECURE_APP
                },

                onVerificationSuccess = {
                    currentScreen = AppNavScreen.SECURE_APP
                },

                onSkip = {
                    // Do not allow skipping passcode entry into DEALS.
                    currentScreen = AppNavScreen.PASSCODE_CART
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
                },
                onMessagesClick = {
                },
                onTrustedContactsClick = {
                    currentScreen = AppNavScreen.TRUSTED_CONTACTS
                },
                onResourcesClick = {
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
                    CoroutineScope(Dispatchers.IO).launch {
                        PasscodeManager(context).clearPasscode()
                    }
                    currentScreen = AppNavScreen.LOGIN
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
    }
}
