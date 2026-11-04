package com.scampy_hippos.deals.ui

import android.widget.Toast

import com.scampy_hippos.deals.data.repository.SharedFilesRepository
import com.scampy_hippos.deals.ui.notes.SharedNotesScreen
import com.scampy_hippos.deals.ui.location.RequestLocationPermissionOnce
import com.scampy_hippos.deals.ui.browser.BrowserLink
import com.scampy_hippos.deals.ui.browser.PrivateBrowserScreen
import com.scampy_hippos.deals.ui.browser.edmontonShelterDirectoryLink
import com.scampy_hippos.deals.data.helper.HelperDestination
import com.scampy_hippos.deals.ui.helper.HelperChatScreen
import com.scampy_hippos.deals.ui.location.SafetyMapScreen
import com.scampy_hippos.deals.ui.location.SafetyNetScreen
import com.scampy_hippos.deals.ui.location.ContactMapScreen
import com.scampy_hippos.deals.viewmodel.LogoutViewModel
import com.scampy_hippos.deals.ui.components.LogoutConfirmationDialog
import androidx.compose.runtime.collectAsState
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.data.local.OnboardingManager
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.toFavoriteEntity
import com.scampy_hippos.deals.data.local.PasscodeManager
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.data.repository.UserRole
import com.scampy_hippos.deals.ui.admin.AdminDashboardScreen
import com.scampy_hippos.deals.ui.contacts.TrustedContactsScreen
import com.scampy_hippos.deals.ui.coverapp.CartScreen
import com.scampy_hippos.deals.ui.coverapp.FavoritesScreen
import com.scampy_hippos.deals.ui.User.DealsSecurityScreen
import com.scampy_hippos.deals.ui.coverapp.CoverHomeScreen
import com.scampy_hippos.deals.ui.coverapp.NotificationsScreen
import com.scampy_hippos.deals.ui.coverapp.MyRecipeEditorScreen
import com.scampy_hippos.deals.ui.coverapp.MyRecipesScreen
import com.scampy_hippos.deals.ui.coverapp.RecipeScreen2
import com.scampy_hippos.deals.ui.coverapp.PantryScreen
import com.scampy_hippos.deals.ui.coverapp.RecipeScreen
import com.scampy_hippos.deals.ui.coverapp.SearchScreen
import com.scampy_hippos.deals.ui.TrustedUser.TrustedUserHomeScreen
import com.scampy_hippos.deals.ui.documents.DocumentUploadScreen
import com.scampy_hippos.deals.ui.funds.FundsScreen
import com.scampy_hippos.deals.ui.safetyplanning.CreateSafetyPlanScreen
import com.scampy_hippos.deals.ui.safetyplanning.SafetyPlanningScreen
import com.scampy_hippos.deals.ui.login.LoginScreen
import com.scampy_hippos.deals.ui.login.FailedUnlockAttemptsDialog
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
import com.scampy_hippos.deals.viewmodel.SocialViewModel
import com.scampy_hippos.deals.viewmodel.coverVM.HomeViewModel
import kotlinx.coroutines.launch

enum class AppNavScreen {
    COVER_TUTORIAL,
    DEALS_TUTORIAL,
    COVER,
    CART,
    FAVORITES,
    NOTIFICATIONS,
    MY_RECIPES,
    MY_RECIPE_EDITOR,
    RECIPE,
    SEARCH,
    RECIPES,
    PANTRY,
    LOGIN,
    CREATE_ACCOUNT,
    PASSCODE_SETUP,
    PASSCODE_CART,
    SECURE_APP,
    TRUSTED_USER_HOME,
    DOCUMENT_UPLOAD,
    FUNDS,
    SAFETY_PLANNING,
    CREATE_SAFETY_PLAN,
    ALERTS,
    TRUSTED_CONTACTS,
    RESOURCES,
    NOTES,
    MESSAGING_HOME,
    MESSAGING_CHAT,
    ANONYMOUS_SUPPORT_CHAT,
    CONTACT_INFO,
    CONTACT_MAP,
    SAFETY_NET,
    SAFETY_MAP,
    PRIVATE_BROWSER,
    HELPER_CHAT,
    SHARED_NOTES,
    ADMIN_DASHBOARD
}

@Composable
fun DealsApp(
    authRepository: AuthRepository,
    passcodeManager: PasscodeManager,
    // A push notification was tapped - show the cover app's Notifications screen
    openNotifications: Boolean = false,
    onOpenNotificationsHandled: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val viewModelStoreOwner = LocalViewModelStoreOwner.current

    // Initialize the OnboardingManager to read first-time access state
    val onboardingManager = remember {
        OnboardingManager(context)
    }

    var selectedContactId by remember { mutableStateOf("") }
    var selectedContactName by remember { mutableStateOf("Name") }

    // Wrong passcode attempts before the latest unlock - shown once as a pop-up on the secure screen
    var failedUnlockAttempts by remember { mutableIntStateOf(0) }

    // Location permission is requested once per app session, the first time the secure app opens
    var askedForLocationPermission by remember { mutableStateOf(false) }

    // Only used to show the admin menu entry. The dashboard re-checks, and the Firestore rules enforce it.
    var signedInRole by remember { mutableStateOf<UserRole?>(null) }

    // Contact Info can be opened from Contacts or from a chat, so remember where to go back to
    var contactInfoContact by remember { mutableStateOf<ContactItem?>(null) }
    var contactInfoReturnScreen by remember { mutableStateOf(AppNavScreen.TRUSTED_CONTACTS) }

    // The recipe the Recipe screen shows, and where its back button returns to
    var selectedRecipe by remember { mutableStateOf<FavoriteRecipeEntity?>(null) }
    var recipeReturnScreen by remember { mutableStateOf(AppNavScreen.FAVORITES) }

    // The My Recipes editor: which recipe (null = a new one), and where Back returns to
    var editingMyRecipeId by remember { mutableStateOf<Long?>(null) }
    var myRecipeEditorReturnScreen by remember { mutableStateOf(AppNavScreen.MY_RECIPES) }

    // A search typed into the home screen's search bar, run once when the Search screen opens
    var pendingSearchQuery by remember { mutableStateOf<String?>(null) }

    // The page the private browser shows, and where closing it returns to
    var browserLink by remember { mutableStateOf<BrowserLink?>(null) }
    var browserReturnScreen by remember { mutableStateOf(AppNavScreen.SECURE_APP) }

    // Resources can also be opened from Safety Planning ("Find help"), so remember where to go back to
    var resourcesReturnScreen by remember { mutableStateOf(AppNavScreen.SECURE_APP) }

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
        signedInRole = null
        SharedFilesRepository.clearDownloads(context)   // files other people shared with this account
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

    // A tapped notification always lands in the cover app, even if the secure app was open when the
    // phone was put down - same as a quick exit (no passcode -> signed out), then Notifications
    LaunchedEffect(openNotifications) {
        if (openNotifications) {
            if (authRepository.getCurrentUser() != null && !passcodeManager.isPasscodeSet()) {
                passcodeManager.clearPasscode()
                signOutAndWipe()
            }
            currentScreen = AppNavScreen.NOTIFICATIONS
            onOpenNotificationsHandled()
        }
    }

    // Profile and Checkout used to open the safety app; now they're ordinary "not yet" buttons
    fun showComingSoon(whatIs: String) {
        Toast.makeText(context, "$whatIs coming soon", Toast.LENGTH_SHORT).show()
    }

    // The only entrance to the safety app: search for SecureEntrance.CODE ("5432"), then tap the
    // code in "No recipes found for ...".
    // Always requires a fresh password or passcode:
    //  - signed in with a passcode    -> must enter it (PASSCODE_CART)
    //  - signed in without a passcode -> sign out and log in again. Doesn't rely on the startup
    //    sign-out having finished, so a quick tap after relaunch can't reach Skip.
    //  - signed out                   -> login
    fun openSecureEntrance() {
        scope.launch {
            val isLoggedIn = authRepository.getCurrentUser() != null

            if (isLoggedIn && passcodeManager.isPasscodeSet()) {
                currentScreen = AppNavScreen.PASSCODE_CART
            } else {
                if (isLoggedIn) {
                    passcodeManager.clearPasscode()
                    signOutAndWipe()
                }
                currentScreen = AppNavScreen.LOGIN
            }
        }
    }

    // Where a signed-in user goes next. Every route ends in the secure app - the cover app is
    // only for someone who can't confirm a passcode they already created.
    //  - passcode exists -> must enter it (PASSCODE_CART)
    //  - no passcode yet -> create one, or confirm skipping (PASSCODE_SETUP)
    fun routeSignedInUser() {
        scope.launch {
            currentScreen = if (passcodeManager.isPasscodeSet()) {
                AppNavScreen.PASSCODE_CART
            } else {
                AppNavScreen.PASSCODE_SETUP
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
            CoverHomeScreen(
                onSearchClick = {
                    currentScreen = AppNavScreen.SEARCH
                },
                onSearch = { query ->
                    pendingSearchQuery = query
                    currentScreen = AppNavScreen.SEARCH
                },
                onRecipesClick = {
                    currentScreen = AppNavScreen.RECIPES
                },
                onPantryClick = {
                    currentScreen = AppNavScreen.PANTRY
                },
                // The cart (Grocery List)
                onGroceryListClick = {
                    currentScreen = AppNavScreen.CART
                },
                onProfileClick = {
                    showComingSoon("Profiles are")
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.COVER_TUTORIAL
                },
                onNotificationsClick = {
                    currentScreen = AppNavScreen.NOTIFICATIONS
                },
                // A "You can make..." recipe - back returns home
                onSuggestedRecipeClick = { recipe ->
                    selectedRecipe = recipe
                    recipeReturnScreen = AppNavScreen.COVER
                    currentScreen = AppNavScreen.RECIPE
                }
            )
        }

        // GROCERY COVER APP - RECIPES HUB (Favorites, My Recipes, folders)
        AppNavScreen.RECIPES -> {
            RecipeScreen2(
                onHomeClick = {
                    currentScreen = AppNavScreen.COVER
                },
                onSearchClick = {
                    currentScreen = AppNavScreen.SEARCH
                },
                onPantryClick = {
                    currentScreen = AppNavScreen.PANTRY
                },
                onProfileClick = {
                    showComingSoon("Profiles are")
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.COVER_TUTORIAL
                },
                onNotificationsClick = {
                    currentScreen = AppNavScreen.NOTIFICATIONS
                },
                onFavoritesClick = {
                    currentScreen = AppNavScreen.FAVORITES
                },
                onMyRecipesClick = {
                    currentScreen = AppNavScreen.MY_RECIPES
                }
            )
        }

        // GROCERY COVER APP - PANTRY (Pantry tab and the "My Pantry" card on the home screen)
        AppNavScreen.PANTRY -> {
            PantryScreen(
                onHomeClick = {
                    currentScreen = AppNavScreen.COVER
                },
                onSearchClick = {
                    currentScreen = AppNavScreen.SEARCH
                },
                onRecipesClick = {
                    currentScreen = AppNavScreen.RECIPES
                },
                onProfileClick = {
                    showComingSoon("Profiles are")
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.COVER_TUTORIAL
                },
                onNotificationsClick = {
                    currentScreen = AppNavScreen.NOTIFICATIONS
                }
            )
        }

        // GROCERY COVER APP - RECIPE SEARCH
        AppNavScreen.SEARCH -> {
            SearchScreen(
                onRecipeClick = { meal ->
                    selectedRecipe = meal.toFavoriteEntity()
                    recipeReturnScreen = AppNavScreen.SEARCH
                    currentScreen = AppNavScreen.RECIPE
                },
                // One of My Recipes - Back returns to these results too
                onMyRecipeClick = { myRecipe ->
                    selectedRecipe = myRecipe.toFavoriteEntity()
                    recipeReturnScreen = AppNavScreen.SEARCH
                    currentScreen = AppNavScreen.RECIPE
                },
                onSecureCodeClick = {
                    openSecureEntrance()
                },
                onHomeClick = {
                    currentScreen = AppNavScreen.COVER
                },
                onRecipesClick = {
                    currentScreen = AppNavScreen.RECIPES
                },
                onPantryClick = {
                    currentScreen = AppNavScreen.PANTRY
                },
                onProfileClick = {
                    showComingSoon("Profiles are")
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.COVER_TUTORIAL
                },
                onNotificationsClick = {
                    currentScreen = AppNavScreen.NOTIFICATIONS
                },
                initialQuery = pendingSearchQuery,
                onInitialQueryHandled = {
                    pendingSearchQuery = null
                }
            )
        }

        // GROCERY COVER APP - SHOPPING CART ("Grocery List" on home)
        AppNavScreen.CART -> {
            CartScreen(
                onHomeClick = {
                    currentScreen = AppNavScreen.COVER
                },
                onSearchClick = {
                    currentScreen = AppNavScreen.SEARCH
                },
                onRecipesClick = {
                    currentScreen = AppNavScreen.RECIPES
                },
                onPantryClick = {
                    currentScreen = AppNavScreen.PANTRY
                },
                onProfileClick = {
                    showComingSoon("Profiles are")
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.COVER_TUTORIAL
                },
                onNotificationsClick = {
                    currentScreen = AppNavScreen.NOTIFICATIONS
                },
                onCheckoutClick = {
                    showComingSoon("Online checkout is")
                }
            )
        }

        // GROCERY COVER APP - FAVOURITE RECIPES
        AppNavScreen.FAVORITES -> {
            FavoritesScreen(
                onHomeClick = {
                    currentScreen = AppNavScreen.COVER
                },
                onSearchClick = {
                    currentScreen = AppNavScreen.SEARCH
                },
                onRecipesClick = {
                    currentScreen = AppNavScreen.RECIPES
                },
                onPantryClick = {
                    currentScreen = AppNavScreen.PANTRY
                },
                onProfileClick = {
                    showComingSoon("Profiles are")
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.COVER_TUTORIAL
                },
                onNotificationsClick = {
                    currentScreen = AppNavScreen.NOTIFICATIONS
                },
                onRecipeClick = { recipe ->
                    selectedRecipe = recipe
                    recipeReturnScreen = AppNavScreen.FAVORITES
                    currentScreen = AppNavScreen.RECIPE
                }
            )
        }

        // GROCERY COVER APP - NOTIFICATIONS (the bell; one random recipe per push notification)
        AppNavScreen.NOTIFICATIONS -> {
            NotificationsScreen(
                onHomeClick = {
                    currentScreen = AppNavScreen.COVER
                },
                onSearchClick = {
                    currentScreen = AppNavScreen.SEARCH
                },
                onRecipesClick = {
                    currentScreen = AppNavScreen.RECIPES
                },
                onPantryClick = {
                    currentScreen = AppNavScreen.PANTRY
                },
                onProfileClick = {
                    showComingSoon("Profiles are")
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.COVER_TUTORIAL
                },
                onRecipeClick = { recipe ->
                    selectedRecipe = recipe
                    recipeReturnScreen = AppNavScreen.NOTIFICATIONS
                    currentScreen = AppNavScreen.RECIPE
                }
            )
        }

        // GROCERY COVER APP - ONE RECIPE
        AppNavScreen.RECIPE -> {
            val recipe = selectedRecipe
            if (recipe == null) {
                LaunchedEffect(Unit) { currentScreen = recipeReturnScreen }
            } else {
                // Opened from Search, the results were kept for Back; going anywhere but Search wipes them
                val searchViewModel: HomeViewModel = hiltViewModel()
                fun leaveRecipe(destination: AppNavScreen) {
                    if (recipeReturnScreen == AppNavScreen.SEARCH && destination != AppNavScreen.SEARCH) {
                        searchViewModel.clearSearch()
                    }
                    currentScreen = destination
                }

                RecipeScreen(
                    recipe = recipe,
                    onBack = {
                        leaveRecipe(recipeReturnScreen)
                    },
                    onHomeClick = {
                        leaveRecipe(AppNavScreen.COVER)
                    },
                    onSearchClick = {
                        leaveRecipe(AppNavScreen.SEARCH)
                    },
                    onRecipesClick = {
                        leaveRecipe(AppNavScreen.RECIPES)
                    },
                    onPantryClick = {
                        leaveRecipe(AppNavScreen.PANTRY)
                    },
                    onProfileClick = {
                        showComingSoon("Profiles are")
                    },
                    // Only shown on one of My Recipes
                    onEditMyRecipe = { id ->
                        // Saving shows the recipe with Back to My Recipes, so the search is left behind
                        if (recipeReturnScreen == AppNavScreen.SEARCH) searchViewModel.clearSearch()
                        editingMyRecipeId = id
                        myRecipeEditorReturnScreen = AppNavScreen.RECIPE
                        currentScreen = AppNavScreen.MY_RECIPE_EDITOR
                    }
                )
            }
        }

        // GROCERY COVER APP - MY RECIPES (the user's own recipes, phone only; from the Recipes hub)
        AppNavScreen.MY_RECIPES -> {
            MyRecipesScreen(
                onHomeClick = {
                    currentScreen = AppNavScreen.COVER
                },
                onSearchClick = {
                    currentScreen = AppNavScreen.SEARCH
                },
                onRecipesClick = {
                    currentScreen = AppNavScreen.RECIPES
                },
                onPantryClick = {
                    currentScreen = AppNavScreen.PANTRY
                },
                onProfileClick = {
                    showComingSoon("Profiles are")
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.COVER_TUTORIAL
                },
                onNotificationsClick = {
                    currentScreen = AppNavScreen.NOTIFICATIONS
                },
                onRecipeClick = { myRecipe ->
                    selectedRecipe = myRecipe.toFavoriteEntity()
                    recipeReturnScreen = AppNavScreen.MY_RECIPES
                    currentScreen = AppNavScreen.RECIPE
                },
                onAddClick = {
                    editingMyRecipeId = null
                    myRecipeEditorReturnScreen = AppNavScreen.MY_RECIPES
                    currentScreen = AppNavScreen.MY_RECIPE_EDITOR
                },
                onEditClick = { myRecipe ->
                    editingMyRecipeId = myRecipe.id
                    myRecipeEditorReturnScreen = AppNavScreen.MY_RECIPES
                    currentScreen = AppNavScreen.MY_RECIPE_EDITOR
                }
            )
        }

        // GROCERY COVER APP - ADD / EDIT ONE OF MY RECIPES
        AppNavScreen.MY_RECIPE_EDITOR -> {
            MyRecipeEditorScreen(
                recipeId = editingMyRecipeId,
                onBack = {
                    currentScreen = myRecipeEditorReturnScreen
                },
                // Show the saved recipe; its Back goes to My Recipes
                onSaved = { saved ->
                    selectedRecipe = saved.toFavoriteEntity()
                    recipeReturnScreen = AppNavScreen.MY_RECIPES
                    currentScreen = AppNavScreen.RECIPE
                },
                onDeleted = {
                    selectedRecipe = null
                    currentScreen = AppNavScreen.MY_RECIPES
                }
            )
        }

        // LOGIN
        AppNavScreen.LOGIN -> {
            val localLoginViewModel: LoginViewModel = hiltViewModel()

            LaunchedEffect(Unit) {
                if (authRepository.getCurrentUser() != null) {
                    routeSignedInUser()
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
                    if (authRepository.getCurrentUser() == null) {
                        localLoginViewModel.resetState()
                    } else {
                        routeSignedInUser()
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
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onVerificationSuccess = { failedAttempts ->
                    failedUnlockAttempts = failedAttempts
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onSkip = {
                    //Confirmed in the skip pop-up
                    scope.launch {
                        passcodeManager.setSkippedPasscode(true) //Mark the passcode as skipped
                        //take user back to cover screen
                        currentScreen = AppNavScreen.COVER
                    }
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
                onVerificationSuccess = { failedAttempts ->
                    failedUnlockAttempts = failedAttempts
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onSkip = {
                    // Confirmed in the skip pop-up - same as skipping during setup
                    currentScreen = AppNavScreen.SECURE_APP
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
            val logoutViewModel: LogoutViewModel = hiltViewModel()
            val logoutState by logoutViewModel.uiState.collectAsState()

            logoutState.warning?.let { warning ->
                LogoutConfirmationDialog(
                    warning = warning,
                    onConfirm = {
                        logoutViewModel.dismiss()
                        scope.launch {
                            passcodeManager.clearPasscode()
                            passcodeManager.setSkippedPasscode(false)
                            signOutAndWipe()

                            currentScreen = AppNavScreen.COVER
                        }
                    },
                    onDismiss = logoutViewModel::dismiss
                )
            }

            LaunchedEffect(Unit) {
                val uid = authRepository.getCurrentUser()?.uid
                if (uid != null && signedInRole == null) {
                    authRepository.getUserRole(uid) { role, _ -> signedInRole = role }
                }
            }

            RequestLocationPermissionOnce(
                alreadyAsked = askedForLocationPermission,
                onAsked = { askedForLocationPermission = true }
            )

            if (failedUnlockAttempts > 0) {
                FailedUnlockAttemptsDialog(
                    failedAttempts = failedUnlockAttempts,
                    onDismiss = { failedUnlockAttempts = 0 }
                )
            }

            //View all contacts
            val socialViewModel: SocialViewModel = hiltViewModel() //Initialize the ViewModel
            val contacts by socialViewModel.contacts.collectAsState() //View the contacts
            val currentUserId = authRepository.getCurrentUser()?.uid //Get the current user's ID

            LaunchedEffect(currentUserId) {
                if (currentUserId != null) {
                    socialViewModel.startListeningForContacts(currentUserId)
                }
            }

            if (signedInRole == UserRole.TRUSTED_USER) {
                TrustedUserHomeScreen(
                    connectedContacts = contacts.filter { it.isTrusted },
                    onContactClick = { contact ->
                        contactInfoContact = contact
                        contactInfoReturnScreen = AppNavScreen.TRUSTED_USER_HOME
                        currentScreen = AppNavScreen.CONTACT_INFO
                    },
                    onTrustedContactsClick = {
                        currentScreen = AppNavScreen.TRUSTED_CONTACTS
                    },
                    onHomeClick = {
                        currentScreen = AppNavScreen.TRUSTED_USER_HOME
                    },
                    //location should show a map screen of the users location
                    onLocationClick = {
                        currentScreen = AppNavScreen.TRUSTED_CONTACTS
                    },
                    //checkins should show a list of checkins of the trusted user
                    //tab in Alerts screen
                    onCheckInsClick = {
                        currentScreen = AppNavScreen.ALERTS
                    },
                    onAlertsClick = {
                        currentScreen = AppNavScreen.ALERTS
                    },
                    //should also show articles about how to handle the user + scenarios
                    onSafetyGuideClick = {
                        currentScreen = AppNavScreen.RESOURCES
                    },
                    //should open the emergency contact screen
                    onCallClick = {
                        currentScreen = AppNavScreen.TRUSTED_CONTACTS
                    },
                    onExitToCover = {
                        handleExitToCover()
                    },
                    /*
                    onTutorialClick = {
                        currentScreen = AppNavScreen.DEALS_TUTORIAL
                    },


                    onAdminClick = if (signedInRole == UserRole.ADMIN) {
                        { currentScreen = AppNavScreen.ADMIN_DASHBOARD }
                    } else null,
                     */
                    onLogoutClick = {
                        logoutViewModel.requestLogout()
                    }
                )
            } else {
                DealsSecurityScreen(
                    onHomeClick = {
                        currentScreen = AppNavScreen.SECURE_APP
                    },
                    onExitToCover = {
                        handleExitToCover()
                    },
                    onDocumentsClick = {
                        currentScreen = AppNavScreen.DOCUMENT_UPLOAD
                    },
                    onFundsClick = {
                        currentScreen = AppNavScreen.FUNDS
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
                    onSafetyPlanClick = {
                        currentScreen = AppNavScreen.SAFETY_NET
                    },
                    onAlertsClick = {
                        currentScreen = AppNavScreen.ALERTS
                    },
                    onTutorialClick = {
                        currentScreen = AppNavScreen.DEALS_TUTORIAL
                    },
                    onHelperClick = {
                        currentScreen = AppNavScreen.HELPER_CHAT
                    },
                    /*
                    onAdminClick = if (signedInRole == UserRole.ADMIN) {
                        { currentScreen = AppNavScreen.ADMIN_DASHBOARD }
                    } else null,

                     */
                    onLogoutClick = {
                        // Confirms first, warning about unsent messages the wipe would delete
                        logoutViewModel.requestLogout()
                    }
                )
            }
        }

        // TRUSTED USER HOMESCREEN
        AppNavScreen.TRUSTED_USER_HOME -> {
            val logoutViewModel: LogoutViewModel = hiltViewModel()
            val logoutState by logoutViewModel.uiState.collectAsState()

            logoutState.warning?.let { warning ->
                LogoutConfirmationDialog(
                    warning = warning,
                    onConfirm = {
                        logoutViewModel.dismiss()
                        scope.launch {
                            passcodeManager.clearPasscode()
                            passcodeManager.setSkippedPasscode(false)
                            signOutAndWipe()

                            currentScreen = AppNavScreen.COVER
                        }
                    },
                    onDismiss = logoutViewModel::dismiss
                )
            }

            val socialViewModel: SocialViewModel = hiltViewModel()
            val contacts by socialViewModel.contacts.collectAsState()
            val currentUserId = authRepository.getCurrentUser()?.uid

            LaunchedEffect(currentUserId) {
                if (currentUserId != null) {
                    socialViewModel.startListeningForContacts(currentUserId)
                }
            }

            TrustedUserHomeScreen(
                connectedContacts = contacts.filter { it.isTrusted }, //Filter out non-trusted contacts
                onContactClick = { contact ->
                    contactInfoContact = contact
                    contactInfoReturnScreen = AppNavScreen.TRUSTED_USER_HOME
                    currentScreen = AppNavScreen.CONTACT_INFO
                },
                onTrustedContactsClick = {
                    currentScreen = AppNavScreen.TRUSTED_CONTACTS
                },
                onHomeClick = {
                    currentScreen = AppNavScreen.TRUSTED_USER_HOME
                },
                onLocationClick = {
                    currentScreen = AppNavScreen.TRUSTED_CONTACTS
                },
                onCheckInsClick = {
                    currentScreen = AppNavScreen.ALERTS
                },
                onAlertsClick = {
                    currentScreen = AppNavScreen.ALERTS
                },
                onSafetyGuideClick = {
                    currentScreen = AppNavScreen.RESOURCES
                },
                onCallClick = {
                    currentScreen = AppNavScreen.RESOURCES
                },
                onExitToCover = {
                    handleExitToCover()
                },
                onTutorialClick = {
                    currentScreen = AppNavScreen.DEALS_TUTORIAL
                },
                /*
                onAdminClick = if (signedInRole == UserRole.ADMIN) {
                    { currentScreen = AppNavScreen.ADMIN_DASHBOARD }
                } else null,

                 */
                onLogoutClick = {
                    //Confirms first, warning about unsent messages the wipe would delete
                    logoutViewModel.requestLogout()
                }
            )
        }

        // FUNDS
        AppNavScreen.FUNDS -> {
            FundsScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onCoverBack = {
                    handleExitToCover()
                }
            )
        }

        // SAFETY PLANNING
        AppNavScreen.SAFETY_PLANNING -> {
            SafetyPlanningScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onFindHelpClick = {
                    resourcesReturnScreen = AppNavScreen.SAFETY_PLANNING
                    currentScreen = AppNavScreen.RESOURCES
                },
                onAddChecklistClick = {
                    currentScreen = AppNavScreen.CREATE_SAFETY_PLAN
                },
                // TODO(safety planning): no checklist detail screen yet
                onChecklistClick = {},
                onExitToCover = {
                    handleExitToCover()
                }
            )
        }

        // CREATE SAFETY PLAN
        AppNavScreen.CREATE_SAFETY_PLAN -> {
            CreateSafetyPlanScreen(
                onBack = {
                    currentScreen = AppNavScreen.SAFETY_PLANNING
                },
                // TODO(safety planning): plans aren't saved anywhere yet, so this only returns to the list
                onSave = { _, _, _ ->
                    currentScreen = AppNavScreen.SAFETY_PLANNING
                },
                onExitToCover = {
                    handleExitToCover()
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
                onHomeClick = {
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
                    currentScreen = resourcesReturnScreen
                    resourcesReturnScreen = AppNavScreen.SECURE_APP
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
                },
                onHomeClick = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onContactsClick = {
                    currentScreen = AppNavScreen.TRUSTED_CONTACTS
                },
                // Call and Profile have no screens yet
                onExitToCover = {
                    handleExitToCover()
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
                val socialViewModel: SocialViewModel = hiltViewModel()
                ChatContactInfoScreen(
                    contact = contact,
                    onBack = {
                        currentScreen = contactInfoReturnScreen
                    },
                    // Back to Contacts afterwards - even if opened from their chat, which is now closed
                    onRemoveContact = {
                        socialViewModel.removeContact(friendId = contact.id) {
                            contactInfoContact = null
                            currentScreen = AppNavScreen.TRUSTED_CONTACTS
                        }
                    },
                    onLocationClick = {
                        currentScreen = AppNavScreen.CONTACT_MAP
                    },
                    onSharedNotesClick = {
                        currentScreen = AppNavScreen.SHARED_NOTES
                    },
                    onExitToCover = {
                        handleExitToCover()
                    }
                )
            }
        }

        // Contact's shared location on Google Maps (from Contact Info)
        AppNavScreen.CONTACT_MAP -> {
            val contact = contactInfoContact
            if (contact == null) {
                LaunchedEffect(Unit) { currentScreen = AppNavScreen.TRUSTED_CONTACTS }
            } else {
                ContactMapScreen(
                    contact = contact,
                    onBack = {
                        currentScreen = AppNavScreen.CONTACT_INFO
                    },
                    onExitToCover = {
                        handleExitToCover()
                    }
                )
            }
        }

        // Safety Net: share my location and choose which contacts can see it (from the home screen)
        AppNavScreen.SAFETY_NET -> {
            val socialViewModel: SocialViewModel = hiltViewModel()
            val contacts by socialViewModel.contacts.collectAsState()
            val currentUserId = authRepository.getCurrentUser()?.uid

            LaunchedEffect(currentUserId) {
                if (currentUserId != null) socialViewModel.startListeningForContacts(currentUserId)
            }

            SafetyNetScreen(
                contacts = contacts,
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onViewMapClick = {
                    currentScreen = AppNavScreen.SAFETY_MAP
                },
                onFindShelterClick = {
                    browserLink = edmontonShelterDirectoryLink
                    browserReturnScreen = AppNavScreen.SAFETY_NET
                    currentScreen = AppNavScreen.PRIVATE_BROWSER
                },
                onExitToCover = {
                    handleExitToCover()
                }
            )
        }

        // Scripted helper chat (from the secure home screen). Its buttons open other screens.
        AppNavScreen.HELPER_CHAT -> {
            HelperChatScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                },
                onOpen = { destination ->
                    currentScreen = when (destination) {
                        HelperDestination.SAFETY_NET -> AppNavScreen.SAFETY_NET
                        HelperDestination.SAFETY_MAP -> AppNavScreen.SAFETY_MAP
                        HelperDestination.FIND_SHELTER -> {
                            browserLink = edmontonShelterDirectoryLink
                            browserReturnScreen = AppNavScreen.SECURE_APP
                            AppNavScreen.PRIVATE_BROWSER
                        }
                        HelperDestination.RESOURCES -> AppNavScreen.RESOURCES
                        HelperDestination.TRUSTED_CONTACTS -> AppNavScreen.TRUSTED_CONTACTS
                        HelperDestination.MESSAGES -> AppNavScreen.MESSAGING_HOME
                        HelperDestination.DOCUMENTS -> AppNavScreen.DOCUMENT_UPLOAD
                        HelperDestination.NOTES -> AppNavScreen.NOTES
                        HelperDestination.FUNDS -> AppNavScreen.FUNDS
                        HelperDestination.SAFETY_PLANNING -> AppNavScreen.SAFETY_PLANNING
                        HelperDestination.TUTORIAL -> AppNavScreen.DEALS_TUTORIAL
                    }
                },
                onExitToCover = {
                    handleExitToCover()
                }
            )
        }

        // Private in-app browser (wipes everything on close) - e.g. Safety Net's Find a shelter
        AppNavScreen.PRIVATE_BROWSER -> {
            val link = browserLink
            if (link == null) {
                LaunchedEffect(Unit) { currentScreen = browserReturnScreen }
            } else {
                PrivateBrowserScreen(
                    startUrl = link.url,
                    title = link.name,
                    onClose = {
                        browserLink = null
                        currentScreen = browserReturnScreen
                    }
                )
            }
        }

        // Map of every contact sharing their location with me (Safety Net's View map)
        AppNavScreen.SAFETY_MAP -> {
            val socialViewModel: SocialViewModel = hiltViewModel()
            val contacts by socialViewModel.contacts.collectAsState()
            val currentUserId = authRepository.getCurrentUser()?.uid

            LaunchedEffect(currentUserId) {
                if (currentUserId != null) socialViewModel.startListeningForContacts(currentUserId)
            }

            SafetyMapScreen(
                contacts = contacts,
                onBack = {
                    currentScreen = AppNavScreen.SAFETY_NET
                },
                onExitToCover = {
                    handleExitToCover()
                }
            )
        }

        // Notes a contact has shared with me (Trusted Users, from Contact Info)
        AppNavScreen.SHARED_NOTES -> {
            val contact = contactInfoContact
            if (contact == null) {
                LaunchedEffect(Unit) { currentScreen = AppNavScreen.TRUSTED_CONTACTS }
            } else {
                SharedNotesScreen(
                    contact = contact,
                    onBack = {
                        currentScreen = AppNavScreen.CONTACT_INFO
                    },
                    onExitToCover = {
                        handleExitToCover()
                    }
                )
            }
        }

        // Admin Dashboard (admin accounts only)
        AppNavScreen.ADMIN_DASHBOARD -> {
            AdminDashboardScreen(
                onBack = {
                    currentScreen = AppNavScreen.SECURE_APP
                }
            )
        }
    }
}
