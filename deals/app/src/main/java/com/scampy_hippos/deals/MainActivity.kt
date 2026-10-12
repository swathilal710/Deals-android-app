package com.scampy_hippos.deals

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.data.local.PasscodeManager
import com.scampy_hippos.deals.ui.coverapp.DealsSecurityScreen
import com.scampy_hippos.deals.ui.coverapp.HomeScreen
import com.scampy_hippos.deals.ui.documents.DocumentUploadScreen
import com.scampy_hippos.deals.ui.login.LoginScreen
import com.scampy_hippos.deals.ui.login.PasscodeLoginScreen
import com.scampy_hippos.deals.ui.signup.CreateAccountScreen
import com.scampy_hippos.deals.ui.theme.DEALSTheme
import com.scampy_hippos.deals.ui.tutorial.TutorialScreen
import com.scampy_hippos.deals.ui.tutorial.CoverTutorialPages
import com.scampy_hippos.deals.ui.tutorial.DealsTutorialPages
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

enum class AppNavScreen {
    COVER_TUTORIAL,
    DEALS_TUTORIAL,
    COVER,
    LOGIN,
    CREATE_ACCOUNT,
    PASSCODE,
    SECURE_APP,
    DOCUMENT_UPLOAD,
    ALERTS
}

class MainActivity : ComponentActivity() {
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DEALSTheme {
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
                            },
                            onMessagesClick = {
                            },
                            onTrustedContactsClick = {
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
                                    PasscodeManager(applicationContext).clearPasscode()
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
                }
            }
        }
    }
}
