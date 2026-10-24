package com.scampy_hippos.deals

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.scampy_hippos.deals.ui.DealsApp
import com.scampy_hippos.deals.ui.theme.DEALSTheme
import com.scampy_hippos.deals.notifications.AppVisibility
import com.scampy_hippos.deals.notifications.NotificationPermissionHandler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DEALSTheme {
                // ADD THIS LINE: It will handle permissions cleanly in the background
                NotificationPermissionHandler()

                DealsApp()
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

