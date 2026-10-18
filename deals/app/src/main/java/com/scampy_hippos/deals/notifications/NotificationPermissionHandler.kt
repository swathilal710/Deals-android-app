package com.scampy_hippos.deals.notifications

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.google.firebase.messaging.FirebaseMessaging

@Composable
fun NotificationPermissionHandler() {
    val context = LocalContext.current

    // Set up the permission request launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            getAndSaveFcmToken()
        } else {
            Log.d("FCM", "Notification permission denied by user.")
        }
    }

    // Trigger the check once when this composable enters the screen composition
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (hasPermission) {
                getAndSaveFcmToken()
            } else {
                // Ask the user for permission
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            // Android 12 and below don't need runtime notification permissions
            getAndSaveFcmToken()
        }
    }
}

// Separate helper function to handle the token generation and Firestore saving
private fun getAndSaveFcmToken() {
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

    if (currentUserId == null) {
        Log.d("FCM", "User not logged in yet. Skipping token registration.")
        return
    }

    FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
        if (!task.isSuccessful) {
            Log.w("FCM", "Fetching FCM token failed", task.exception)
            return@addOnCompleteListener
        }

        val token = task.result

        val db = try {
            Firebase.firestore("scampiehipposdeals")
        } catch (e: Exception) {
            FirebaseFirestore.getInstance()
        }

        // Save or merge token into the user's Firestore document
        val data = mapOf(
            "fcmToken" to token,
            "lastTokenUpdate" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(currentUserId)
            .set(data, SetOptions.merge())
            .addOnSuccessListener {
                Log.d("FCM", "FCM Token successfully synced to Firestore!")
            }
            .addOnFailureListener { e ->
                Log.e("FCM", "Failed to sync FCM token: ${e.message}")
            }
    }
}
