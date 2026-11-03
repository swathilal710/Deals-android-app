package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.local.PasscodeManager
import com.scampy_hippos.deals.data.repository.AuthRepository
import javax.inject.Inject
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.scampy_hippos.deals.ui.DealsApp
import com.scampy_hippos.deals.ui.theme.DEALSTheme
import com.scampy_hippos.deals.notifications.AppVisibility
import com.scampy_hippos.deals.notifications.NotificationIntents
import com.scampy_hippos.deals.notifications.NotificationPermissionHandler
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // Injected here rather than in a ViewModel: logout clears the ViewModel store
    @Inject lateinit var authRepository: AuthRepository
    @Inject lateinit var passcodeManager: PasscodeManager

    // Set when a push notification is tapped; DealsApp opens the Notifications screen and clears it
    private var openNotifications by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Only on a real launch - after a rotation the tap has already been handled
        if (savedInstanceState == null) {
            openNotifications = NotificationIntents.consumeOpenNotifications(intent)
        }
        enableEdgeToEdge()
        setContent {
            DEALSTheme {
                // ADD THIS LINE: It will handle permissions cleanly in the background
                NotificationPermissionHandler()

                DealsApp(
                    authRepository = authRepository,
                    passcodeManager = passcodeManager,
                    openNotifications = openNotifications,
                    onOpenNotificationsHandled = { openNotifications = false }
                )
            }
        }
    }

    // A notification tapped while the app is already running in the background
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (NotificationIntents.consumeOpenNotifications(intent)) openNotifications = true
    }

    // Push notifications only show while the app is off screen
    override fun onStart() {
        super.onStart()
        AppVisibility.isInForeground = true
    }

    override fun onStop() {
        AppVisibility.isInForeground = false
        super.onStop()
    }
}

