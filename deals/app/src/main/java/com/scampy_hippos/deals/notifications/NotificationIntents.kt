package com.scampy_hippos.deals.notifications

import android.content.Intent

/** How a tapped push notification tells MainActivity to open the cover app's Notifications screen. */
object NotificationIntents {
    private const val EXTRA_OPEN_SCREEN = "open_screen"
    private const val NOTIFICATIONS = "notifications"

    fun openNotifications(intent: Intent): Intent = intent.putExtra(EXTRA_OPEN_SCREEN, NOTIFICATIONS)

    /** True once per tap: the extra is removed so a rotation or relaunch doesn't reopen the screen. */
    fun consumeOpenNotifications(intent: Intent?): Boolean {
        if (intent?.getStringExtra(EXTRA_OPEN_SCREEN) != NOTIFICATIONS) return false
        intent.removeExtra(EXTRA_OPEN_SCREEN)
        return true
    }
}
