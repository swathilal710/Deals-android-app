package com.scampy_hippos.deals.notifications

import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.scampy_hippos.deals.MainActivity

class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        FirebaseAuth.getInstance().currentUser?.uid?.let { FcmTokenManager.saveToken(it, token) }
    }

    // Called for every push, even when the app is closed (pushes are data-only, see functions/index.js)
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val data = remoteMessage.data

        // Drop pushes addressed to a different account than the one signed in on this phone
        val signedInUid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (data["recipientId"] != signedInUid) return

        // Only notify while the user is away from the app
        if (AppVisibility.isInForeground) return

        val (title, body) = buildNotificationText(data)
        showNotification(title, body)
    }

    /**
     * What the notification says for each kind of message.
     * Edit the wording here (e.g. to add cover text) - the server only sends the raw details.
     */
    private fun buildNotificationText(data: Map<String, String>): Pair<String, String> {
        val senderName = data["senderName"].orEmpty()
        val text = data["text"].orEmpty()

        return when (data["type"]) {
            "chat_message" -> Pair(senderName.ifBlank { "New Message" }, text)
            "support_message" -> Pair("Support request from $senderName", text)
            "support_reply" -> Pair("Support replied", text)
            else -> Pair("New Message", text)
        }
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "chat_messages_channel"
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        // Create the NotificationChannel for Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Chat & Social Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for incoming messages and friend updates"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Define what happens when the user taps the notification
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)

        notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }
}
