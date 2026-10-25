package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.local.PasscodeManager
import com.scampy_hippos.deals.data.repository.AuthRepository
import javax.inject.Inject
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.scampy_hippos.deals.ui.DealsApp
import com.scampy_hippos.deals.ui.theme.DEALSTheme
import com.scampy_hippos.deals.notifications.AppVisibility
import com.scampy_hippos.deals.notifications.NotificationPermissionHandler
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // Injected here rather than in a ViewModel: logout clears the ViewModel store
    @Inject lateinit var authRepository: AuthRepository
    @Inject lateinit var passcodeManager: PasscodeManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DEALSTheme {
                // ADD THIS LINE: It will handle permissions cleanly in the background
                NotificationPermissionHandler()

                DealsApp(authRepository = authRepository, passcodeManager = passcodeManager)
            }
        }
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

