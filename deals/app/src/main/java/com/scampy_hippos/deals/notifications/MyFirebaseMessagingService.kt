package com.scampy_hippos.deals.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.util.Log
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.scampy_hippos.deals.MainActivity
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.data.repository.RecipeNotificationRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@AndroidEntryPoint
class MyFirebaseMessagingService : FirebaseMessagingService() {

    @Inject lateinit var recipeNotifications: RecipeNotificationRepository

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        FirebaseAuth.getInstance().currentUser?.uid?.let { FcmTokenManager.saveToken(it, token) }
    }

    // Called for every push, even when the app is closed (pushes are data-only, see functions/index.js)
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val data = remoteMessage.data
        Log.d("FCM", "Push received: type=${data["type"]}")

        // Drop pushes addressed to a different account than the one signed in on this phone
        val signedInUid = FirebaseAuth.getInstance().currentUser?.uid
        if (signedInUid == null || data["recipientId"] != signedInUid) {
            Log.d("FCM", "Push ignored: addressed to a different account than the one signed in")
            return
        }

        // Only notify while the user is away from the app
        if (AppVisibility.isInForeground) {
            Log.d("FCM", "Push ignored: app is on screen")
            return
        }

        val type = data["type"].orEmpty()
        showNotification(type, coverText(type))
        addRecipeSuggestion()
    }

    /**
     * Backs up the cover story: the Notifications screen in the cover app gets a real random recipe
     * for this notification. onMessageReceived already runs off the main thread, so blocking briefly
     * is fine. If the recipe can't be fetched in time (offline), the screen fetches it when opened.
     */
    private fun addRecipeSuggestion() {
        runCatching {
            runBlocking {
                recipeNotifications.addPending()
                withTimeoutOrNull(RECIPE_FETCH_TIMEOUT_MS) { recipeNotifications.fillPending() }
            }
        }.onFailure { Log.w("FCM", "Couldn't add a recipe suggestion: ${it.message}") }
    }

    /**
     * Every push is worded as the grocery cover app - never a sender, message text or anything
     * that hints at messaging, since notifications show on the lock screen. The server doesn't
     * even send the message details (see functions/index.js).
     */
    private fun coverText(type: String): String = when (type) {
        "support_reply" -> "Your order has an update"
        "support_message" -> "You have a new order to review"
        else -> "You have a new recipe suggestion"   // chat_message and anything new
    }

    private fun showNotification(type: String, message: String) {
        // Channel id is unchanged so existing installs keep the user's settings; the visible
        // name/description (shown in system settings) are updated to cover wording.
        val channelId = "chat_messages_channel"
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        // Create the NotificationChannel for Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Deals & order updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "New deals and updates to your orders"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Tapping opens the cover app's Notifications screen, where this notification's recipe is
        val intent = NotificationIntents.openNotifications(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        )
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification_cart)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)

        // One notification per kind, replaced rather than stacked - a pile of identical
        // "new deals" notifications would look odd for a grocery app
        notificationManager.notify(type.hashCode(), notificationBuilder.build())
    }

    private companion object {
        const val RECIPE_FETCH_TIMEOUT_MS = 8_000L
    }
}
