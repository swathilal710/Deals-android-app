package com.scampy_hippos.deals.notifications

import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.scampy_hippos.deals.MainActivity

class MyFirebaseMessagingService : FirebaseMessagingService() {

    private val firestore: FirebaseFirestore
        get() = try {
            Firebase.firestore("scampiehipposdeals")
        } catch (e: Exception) {
            FirebaseFirestore.getInstance()
        }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        sendTokenToFirestore(token)
    }

    // Called when a message or notification packet is received
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        // Handle both notification payloads and data payloads
        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "New Message"

        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: remoteMessage.data["message"]
            ?: ""

        if (body.isNotBlank() || remoteMessage.data.isNotEmpty()) {
            showNotification(title, body)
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

    private fun sendTokenToFirestore(token: String) {
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
        if (currentUserId != null) {
            val data = mapOf(
                "fcmToken" to token,
                "lastTokenUpdate" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(currentUserId)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    Log.d("FCM", "Refreshed token successfully updated in Firestore.")
                }
                .addOnFailureListener { e ->
                    Log.e("FCM", "Failed to update refreshed token: ${e.message}")
                }
        }
    }
}
