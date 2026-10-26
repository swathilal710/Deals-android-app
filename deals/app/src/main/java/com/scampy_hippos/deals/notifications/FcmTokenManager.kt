package com.scampy_hippos.deals.notifications

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.messaging.FirebaseMessaging

/**
 * Keeps this device's push token registered under users/{uid}/fcm_tokens/{token}.
 * That subcollection is private to the owner, unlike the user profile which any signed-in user can read.
 * The server (functions/index.js) sends each new message to every token listed there.
 */
object FcmTokenManager {

    private val firestore: FirebaseFirestore
        get() = try {
            Firebase.firestore("scampiehipposdeals")
        } catch (e: Exception) {
            FirebaseFirestore.getInstance()
        }

    private fun tokensRef(uid: String) =
        firestore.collection("users").document(uid).collection("fcm_tokens")

    /**
     * Registers this device for the signed-in user. Safe to call repeatedly.
     */
    fun registerCurrentToken() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token -> saveToken(uid, token) }
            .addOnFailureListener { e -> Log.w("FCM", "Fetching FCM token failed", e) }
    }

    fun saveToken(uid: String, token: String) {
        tokensRef(uid).document(token)
            .set(mapOf("platform" to "android", "updatedAt" to FieldValue.serverTimestamp()))
            .addOnSuccessListener { Log.d("FCM", "FCM token registered.") }
            .addOnFailureListener { e -> Log.e("FCM", "Failed to register FCM token: ${e.message}") }
    }

    /**
     * Stops pushes reaching this device by invalidating its token with FCM. Doesn't need the user
     * signed in, so logout never waits on it. The server deletes the dead token from the account
     * the next time it tries to use it. If this fails (e.g. offline), the app still ignores pushes
     * addressed to an account that isn't signed in.
     */
    fun invalidateCurrentToken() {
        FirebaseMessaging.getInstance().deleteToken()
            .addOnFailureListener { e -> Log.w("FCM", "Couldn't invalidate FCM token", e) }
    }
}

/**
 * Tracks whether the app is on screen, so pushes only show while the user is away.
 */
object AppVisibility {
    @Volatile
    var isInForeground: Boolean = false
}
