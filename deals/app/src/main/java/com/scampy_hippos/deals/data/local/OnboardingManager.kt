package com.scampy_hippos.deals.data.local

import android.content.Context
import android.content.SharedPreferences

class OnboardingManager(context: Context) {
    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("deals_app_preferences", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_IS_FIRST_TIME = "is_first_time_user"
    }

    /**
     * Returns true if the user has never completed the tutorial onboarding.
     * Defaults to true if the key doesn't exist yet.
     */
    fun isFirstTimeLaunch(): Boolean {
        return sharedPreferences.getBoolean(KEY_IS_FIRST_TIME, true)
    }

    /**
     * Call this when the user finishes or skips the tutorial to lock it out forever.
     */
    fun markOnboardingComplete() {
        sharedPreferences.edit().putBoolean(KEY_IS_FIRST_TIME, false).apply()
    }
}