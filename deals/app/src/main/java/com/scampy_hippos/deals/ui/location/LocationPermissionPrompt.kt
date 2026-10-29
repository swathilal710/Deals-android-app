package com.scampy_hippos.deals.ui.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/**
 * Asks for location permission when the secure app opens, if it hasn't been granted.
 * Only asks once per app session ([alreadyAsked] / [onAsked]), and never from the cover app.
 * Granting it doesn't start sharing - that's still the user's choice on the map screen.
 * After two refusals Android stops showing the dialog by itself, so this never nags.
 */
@Composable
fun RequestLocationPermissionOnce(
    alreadyAsked: Boolean,
    onAsked: () -> Unit
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Nothing to do - features check the permission when they need it */ }

    LaunchedEffect(alreadyAsked) {
        if (!alreadyAsked && !hasLocationPermission(context)) {
            onAsked()
            launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }
}
