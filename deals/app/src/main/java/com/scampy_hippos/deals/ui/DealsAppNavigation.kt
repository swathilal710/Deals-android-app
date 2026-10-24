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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scampy_hippos.deals.data.local.OnboardingManager
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.local.PasscodeManager
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.ui.contacts.TrustedContactsScreen
import com.scampy_hippos.deals.ui.coverapp.CartScreen
import com.scampy_hippos.deals.ui.coverapp.DealsSecurityScreen
import com.scampy_hippos.deals.ui.coverapp.HomeScreen
import com.scampy_hippos.deals.ui.documents.DocumentUploadScreen
import com.scampy_hippos.deals.ui.login.LoginScreen
import com.scampy_hippos.deals.ui.login.PasscodeLoginScreen
import com.scampy_hippos.deals.ui.messaging.AnonymousSupportChatScreen
import com.scampy_hippos.deals.ui.messaging.ChatContactInfoScreen
import com.scampy_hippos.deals.ui.messaging.ChatDetailScreen
import com.scampy_hippos.deals.ui.messaging.MessagesEmptyScreen
import com.scampy_hippos.deals.ui.notes.NotesScreen
import com.scampy_hippos.deals.ui.resources.CanadaResourcesScreen
import com.scampy_hippos.deals.ui.signup.CreateAccountScreen
import com.scampy_hippos.deals.ui.tutorial.CoverTutorialPages
import com.scampy_hippos.deals.ui.tutorial.DealsTutorialPages
import com.scampy_hippos.deals.ui.tutorial.TutorialScreen
import com.scampy_hippos.deals.viewmodel.LoginViewModel
import kotlinx.coroutines.launch

enum class AppNavScreen {
    COVER_TUTORIAL,
    DEALS_TUTORIAL,
    COVER,
    CART,
    LOGIN,
    CREATE_ACCOUNT,
    PASSCODE_SETUP,
    PASSCODE_CART,
    SECURE_APP,
    DOCUMENT_UPLOAD,
    ALERTS,
    TRUSTED_CONTACTS,
    RESOURCES,
    NOTES,
    MESSAGING_HOME,
    MESSAGING_CHAT,
    ANONYMOUS_SUPPORT_CHAT,
    CONTACT_INFO
}

@Composable
fun DealsApp() {
    val authRepository = remember { AuthRepository() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val viewModelStoreOwner = LocalViewModelStoreOwner.current

    val passcodeManager = remember {
        PasscodeManager(context)
    }

    // Initialize the OnboardingManager to read first-time access state
    val onboardingManager = remember {
        OnboardingManager(context)
    }

    var isCartFlow by remember { mutableStateOf(false) }
    var selectedContactId by remember { mutableStateOf("") }
    var selectedContactName by remember { mutableStateOf("Name") }

    // Contact Info can be opened from Contacts or from a chat, so remember where to go back to
    var contactInfoContact by remember { mutableStateOf<ContactItem?>(null) }
    var contactInfoReturnScreen by remember { mutableStateOf(AppNavScreen.TRUSTED_CONTACTS) }

    // Set the initial starting screen dynamically based on local device persistence
    var currentScreen by remember {
        mutableStateOf(
            if (onboardingManager.isFirstTimeLaunch()) {
                AppNavScreen.COVER_TUTORIAL //First time launch -> show Tutorial
            } else {
                AppNavScreen.COVER //Returning launch -> go straight to Home Cover Screen

            }
        )
    }

    // Every logout goes through here. Drops all ViewModels first (stopping their listeners and
    // discarding in-memory chats/contacts), then signs out and wipes the on-device Firestore cache.
    fun signOutAndWipe() {
        viewModelStoreOwner?.viewModelStore?.clear()
        authRepository.logoutUser()
    }

    // If a user has not created a passcode upon opening the app, log them out
    LaunchedEffect(Unit) {
        if (authRepository.getCurrentUser() != null && !passcodeManager.isPasscodeSet()) {
            passcodeManager.clearPasscode()
            signOutAndWipe()
        }
    }

    fun handleExitToCover() {
        scope.launch {
            if (authRepository.getCurrentUser() != null && !passcodeManager.isPasscodeSet()) {
                passcodeManager.clearPasscode()
                signOutAndWipe()
            }
            currentScreen = AppNavScreen.COVER
        }
    }

    // Hidden entrance to the safety app (cart Checkout, and Profile on the cover screens):
    // signed in -> passcode gate, signed out -> login
    fun openSecureEntrance() {
        scope.launch {
            val isLoggedIn = authRepository.getCurrentUser() != null

            if (isLoggedIn) {
                currentScreen = AppNavScreen.PASSCODE_CART
            } else {
                isCartFlow = true
                currentScreen = AppNavScreen.LOGIN
            }
        }
    }

    when (currentScreen) {

        // COVER TUTORIAL
        AppNavScreen.COVER_TUTORIAL -> {
            TutorialScreen(
                pages = CoverTutorialPages,
                onLoginClick = {
                    onboardingManager.markOnboardingComplete()
                    currentScreen = AppNavScreen.LOGIN
                },
                onGetStartedClick = {
                    onboardingManager.markOnboardingComplete()
                    currentScreen = AppNavScreen.CREATE_ACCOUNT
                },
                onCloseClick = {
                    onboardingManager.markOnboardingComplete()
                    currentScreen = AppNavScreen.COVER
                }
            )
        }

        // DEALS TUTORIAL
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

        // GROCERY COVER APP
        AppNavScreen.COVER -> {
            HomeScreen(
                onCartClick = {
                    currentScreen = AppNavScreen.CART
                },
                onProfileClick = {
                    openSecureEntrance()
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.COVER_TUTORIAL
                }
            )
        }

        // GROCERY COVER APP - SHOPPING CART (Checkout is the hidden entrance)
        AppNavScreen.CART -> {
            CartScreen(
                onHomeClick = {
                    currentScreen = AppNavScreen.COVER
                },
                onProfileClick = {
                    openSecureEntrance()
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.COVER_TUTORIAL
                },
                onCheckoutClick = {
                    openSecureEntrance()
                }
            )
        }

        // LOGIN
        AppNavScreen.LOGIN -> {
            val localLoginViewModel: LoginViewModel = viewModel(
                factory = remember {
                    object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            if (!modelClass.isAssignableFrom(LoginViewModel::class.java)) {
                                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                            }
                            // Pass passcodeManager alongside authRepository here:
                            return LoginViewModel(authRepository, passcodeManager) as T
                        }
                    }
                }
            )

            LaunchedEffect(Unit) {
                if (authRepository.getCurrentUser() != null) {
                    val passcodeSet = passcodeManager.isPasscodeSet()
                    val passcodeSkipped = passcodeManager.hasSkippedPasscode()
                    if (passcodeSet || passcodeSkipped) {
                        if (isCartFlow) {
                            isCartFlow = false
                            currentScreen = AppNavScreen.PASSCODE_CART
                        } else {
                            currentScreen = AppNavScreen.COVER
                        }
                    } else {
                        currentScreen = AppNavScreen.PASSCODE_SETUP
                    }
                } else {
                    localLoginViewModel.resetState()
                }
            }

            LoginScreen(
                authRepository = authRepository,
                loginViewModel = localLoginViewModel,
                onForgotPassword = {},
                // 1. ADDED: Handlers for your mandatory click events
                onCreateAccount = {
                    currentScreen = AppNavScreen.CREATE_ACCOUNT
                },
                onBypass = {
                    // Handle what happens when bypassing login (e.g., skip to home/cover)
                    currentScreen = AppNavScreen.COVER
                },
                // 2. FIXED: Added 'role ->' to accept the UserRole parameter passed by LoginScreen
                onLoginSuccess = { role ->
                    scope.launch {
                        if (authRepository.getCurrentUser() == null) {
                            localLoginViewModel.resetState()
                            return@launch
                        }

                        val passcodeSet = passcodeManager.isPasscodeSet()
                        val passcodeSkipped = passcodeManager.hasSkippedPasscode()

                        if (passcodeSet || passcodeSkipped) {
                            if (isCartFlow) {
                                isCartFlow = false
                                currentScreen = AppNavScreen.PASSCODE_CART
                            } else {
                                currentScreen = AppNavScreen.COVER
                            }
                        } else {
                            currentScreen = AppNavScreen.PASSCODE_SETUP
                        }
                    }
                }
            )
        }


        // CREATE ACCOUNT
        AppNavScreen.CREATE_ACCOUNT -> {
            CreateAccountScreen(
                onBack = {
                    currentScreen = AppNavScreen.LOGIN
                },
                onAccountCreated = {
                    signOutAndWipe() //clear Firebase session so redirect to login right away after account creation
                    currentScreen = AppNavScreen.LOGIN
                }
            )
        }

        // INITIAL PASSCODE SETUP
        AppNavScreen.PASSCODE_SETUP -> {
            PasscodeLoginScreen(
                onCreationSuccess = {
                    //when user clicks cart while logged out, isCartFlow becomes True
                    //Takes them directly to DEALS
                    if (isCartFlow) {
                        isCartFlow = false
                        currentScreen = AppNavScreen.SECURE_APP
                    } else {
                        currentScreen = AppNavScreen.COVER
                    }
                },
                onVerificationSuccess = {
                    if (isCartFlow) {
                        isCartFlow = false
                        currentScreen = AppNavScreen.SECURE_APP
                    } else {
                        currentScreen = AppNavScreen.COVER
                    }
                },
                onSkip = {
                    scope.launch {
                        passcodeManager.setSkippedPasscode(true)
                    }
                    isCartFlow = false
                    currentScreen = AppNavScreen.SECURE_APP
                }
            )
        }

        // CART -> DEALS PASSCODE GATE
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
                    handleExitToCover() //Should not be able to skip
                }
            )
        }

        // DOCUMENT UPLOAD
        AppNavScreen.DOCUMENT_UPLOAD -> {
            DocumentUploadScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onCoverBack = {
                    handleExitToCover()
                }
            )
        }

        // SECURE DEALS APP
        AppNavScreen.SECURE_APP -> {
            DealsSecurityScreen(
                onExitToCover = {
                    handleExitToCover()
                },
                onDocumentsClick = {
                    currentScreen = AppNavScreen.DOCUMENT_UPLOAD
                },
                onNotesClick = {
                    currentScreen = AppNavScreen.NOTES
                },
                onMessagesClick = {
                    currentScreen = AppNavScreen.MESSAGING_HOME
                },
                onTrustedContactsClick = {
                    currentScreen = AppNavScreen.TRUSTED_CONTACTS
                },
                onResourcesClick = {
                    currentScreen = AppNavScreen.RESOURCES
                },
                onSafetyPlanClick = {},
                onAlertsClick = {
                    currentScreen = AppNavScreen.ALERTS
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.DEALS_TUTORIAL
                },
                onLogoutClick = {
                    scope.launch {
                        passcodeManager.clearPasscode()
                        passcodeManager.setSkippedPasscode(false)
                        signOutAndWipe()
                        isCartFlow = false

                        currentScreen = AppNavScreen.COVER
                    }
                }
            )
        }

        // ALERTS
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
                            onClick = {
                                currentScreen = AppNavScreen.SECURE_APP
                            }
                        ) {
                            Text("Back to Security")
                        }
                    }
                }
            }
        }

        // TRUSTED CONTACTS
        AppNavScreen.TRUSTED_CONTACTS -> {
            TrustedContactsScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onContactClick = { contact ->
                    contactInfoContact = contact
                    contactInfoReturnScreen = AppNavScreen.TRUSTED_CONTACTS
                    currentScreen = AppNavScreen.CONTACT_INFO
                },
                onExitToCover = {
                    handleExitToCover()
                }
            )
        }

        // NOTES
        AppNavScreen.NOTES -> {
            NotesScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onCoverBack = {
                    handleExitToCover()
                }
            )
        }

        // CANADA RESOURCES
        AppNavScreen.RESOURCES -> {
            CanadaResourcesScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                }
            )
        }

        // Messaging Home
        AppNavScreen.MESSAGING_HOME -> {
            MessagesEmptyScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onSupportClick = {
                    currentScreen = AppNavScreen.ANONYMOUS_SUPPORT_CHAT
                },
                onContactSelect = { contact ->
                    contactInfoContact = contact
                    selectedContactId = contact.id
                    selectedContactName = contact.name.ifBlank { contact.username }
                    currentScreen = AppNavScreen.MESSAGING_CHAT
                }
            )
        }

        // Messaging Chat
        AppNavScreen.MESSAGING_CHAT -> {
            ChatDetailScreen(
                friendUserId = selectedContactId,
                contactName = selectedContactName,
                onBack = {
                    currentScreen = AppNavScreen.MESSAGING_HOME
                },
                onProfileClick = {
                    // Fall back to the basics we have if the full contact wasn't passed in
                    if (contactInfoContact?.id != selectedContactId) {
                        contactInfoContact = ContactItem(
                            id = selectedContactId,
                            username = "",
                            name = selectedContactName
                        )
                    }
                    contactInfoReturnScreen = AppNavScreen.MESSAGING_CHAT
                    currentScreen = AppNavScreen.CONTACT_INFO
                },
                onExitToCover = {
                    handleExitToCover()
                }
            )
        }

        // Anonymous Support Chat
        AppNavScreen.ANONYMOUS_SUPPORT_CHAT -> {
            AnonymousSupportChatScreen(
                onBack = {
                    currentScreen = AppNavScreen.MESSAGING_HOME
                },
                onExitToCover = {
                    handleExitToCover()
                }
            )
        }

        // Contact Info (from Contacts or the chat header)
        AppNavScreen.CONTACT_INFO -> {
            val contact = contactInfoContact
            if (contact == null) {
                LaunchedEffect(Unit) { currentScreen = contactInfoReturnScreen }
            } else {
                ChatContactInfoScreen(
                    contact = contact,
                    onBack = {
                        currentScreen = contactInfoReturnScreen
                    },
                    onExitToCover = {
                        handleExitToCover()
                    }
                )
            }
        }
    }
}
