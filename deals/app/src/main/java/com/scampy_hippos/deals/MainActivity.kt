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
import com.scampy_hippos.deals.ui.coverapp.DealsSecurityScreen
import com.scampy_hippos.deals.ui.coverapp.HomeScreen
import com.scampy_hippos.deals.ui.documents.DocumentUploadScreen
import com.scampy_hippos.deals.ui.login.LoginScreen
import com.scampy_hippos.deals.ui.signup.CreateAccountScreen
import com.scampy_hippos.deals.ui.theme.DEALSTheme
import com.scampy_hippos.deals.ui.tutorial.TutorialScreen
import com.scampy_hippos.deals.ui.contacts.TrustedContactsScreen
import com.scampy_hippos.deals.ui.tutorial.CoverTutorialPages
import com.scampy_hippos.deals.ui.tutorial.DealsTutorialPages
import com.scampy_hippos.deals.ui.resources.ResourcesScreen
import androidx.activity.viewModels
import com.scampy_hippos.deals.viewmodel.LoginViewModel

enum class AppNavScreen {
    COVER_TUTORIAL,
    DEALS_TUTORIAL,
    COVER,
    LOGIN,
    CREATE_ACCOUNT,
    SECURE_APP,
    DOCUMENT_UPLOAD,
    RESOURCES,
    TRUSTED_CONTACTS
}

class MainActivity : ComponentActivity() {
    private val authRepository = AuthRepository()
    val loginViewModel: LoginViewModel by viewModels()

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
                                // Handle cart action or navigation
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
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            loginViewModel.resetState()
                        }
                        LoginScreen(
                            authRepository = authRepository,
                            onCreateAccount = {
                                currentScreen = AppNavScreen.CREATE_ACCOUNT
                            },
                            onForgotPassword = {
                                currentScreen = AppNavScreen.DOCUMENT_UPLOAD
                            },
                            onBypass = {
                                currentScreen = AppNavScreen.SECURE_APP
                            },
                            onLoginSuccess = {
                                currentScreen = AppNavScreen.SECURE_APP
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
                            //onLogoutClick = {
                            //    loginViewModel.logout()
                            //    currentScreen = AppNavScreen.COVER
                            //},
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
                                currentScreen = AppNavScreen.RESOURCES
                            },
                            onSafetyPlanClick = {
                            },
                            onTutorialClick = {
                                currentScreen = AppNavScreen.DEALS_TUTORIAL
                            }
                        )
                    }

                    AppNavScreen.RESOURCES -> {
                        ResourcesScreen(
                            onBack = {
                                currentScreen = AppNavScreen.SECURE_APP
                            },
                            onCloseClick = {
                                currentScreen = AppNavScreen.COVER
                            }
                        )
                    }

                    AppNavScreen.TRUSTED_CONTACTS -> {
                        TrustedContactsScreen(
                            onBack = {
                                currentScreen = AppNavScreen.SECURE_APP
                            },
                            onHomeClick = {
                                currentScreen = AppNavScreen.SECURE_APP
                            },
                            onExitToCover = {
                                currentScreen = AppNavScreen.COVER
                            }
                        )
                    }
                }
            }
        }
    }
}
