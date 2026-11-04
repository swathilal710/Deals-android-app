package com.scampy_hippos.deals.data

/**
 * The only way into the safety app from the cover app: search for [CODE], then tap the code in
 * "No recipes found for "5432"". The code is never sent to TheMealDB, and it still leads to the
 * passcode or login screen - knowing it isn't enough to get in.
 */
object SecureEntrance {
    const val CODE = "5432"

    fun isCode(query: String): Boolean = query.trim() == CODE
}
