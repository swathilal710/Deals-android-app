package com.scampy_hippos.deals.data.repository

import com.google.firebase.firestore.Source
import com.google.firebase.firestore.QuerySnapshot
import com.google.android.gms.tasks.Tasks
import android.os.Looper
import android.os.Handler
import javax.inject.Inject
import android.util.Patterns
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.functions.functions
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.memoryCacheSettings
import com.scampy_hippos.deals.notifications.FcmTokenManager

enum class UserRole {
    USER,
    TRUSTED_USER,
    SUPPORT,
    ADMIN
}

// Local changes that haven't reached the server yet - logout would delete them.
// Location updates are deliberately not counted: only the latest position matters.
data class UnsyncedChanges(
    val unsentMessages: Int = 0,
    val unsavedContactEdits: Int = 0
) {
    val isEmpty: Boolean get() = unsentMessages == 0 && unsavedContactEdits == 0
}

class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth
) {
    //DO NOT CHANGE THE NEXT LINE UNDER ANY CIRCUMSTANCES
    // (Database name unchanged. `get()` fetches a fresh instance after logout shuts the old one down.)
    private val firestore: FirebaseFirestore get() = Firebase.firestore("scampiehipposdeals")

    // Username login and reset run on the server (functions/index.js) so emails never reach the phone
    private val functions get() = Firebase.functions("us-west1")

    private fun createAuthAccount(
        email: String,
        username: String,
        normalizedUsername: String,
        password: String,
        role: UserRole,
        onResult: (Boolean, String?) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val userId = authResult.user?.uid
                if (userId != null) {
                    saveUserProfile(userId, username, normalizedUsername, role, onResult)
                } else {
                    onResult(false, "User creation succeeded, but user ID was null.")
                }
            }
            .addOnFailureListener { exception ->
                onResult(false, exception.localizedMessage ?: "Authentication registration failed.")
            }
    }
    fun registerUser(
        email: String,
        username: String,
        password: String,
        role: UserRole = UserRole.USER,
        onResult: (Boolean, String?) -> Unit
    ) {
        val normalizedUsername = username.trim().lowercase()

        // Guardrail: Admin and Support roles cannot be created via user registration
        val safeRole = if (role == UserRole.ADMIN || role == UserRole.SUPPORT) {
            UserRole.USER
        } else {
            role
        }

        // STEP 1: Check if username is taken BEFORE touching Authentication
        firestore.collection("usernames").document(normalizedUsername).get()
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val document = task.result
                    if (document != null && document.exists()) {
                        onResult(false, "This username is already taken. Please choose another.")
                    } else {
                        // Username is free! Proceed to create the Authentication account
                        createAuthAccount(email, username, normalizedUsername, password, safeRole, onResult)
                    }
                } else {
                    // If the collection doesn't exist yet, the task might fail or be empty.
                    // In a blank database, this is completely normal and safe to proceed.
                    createAuthAccount(email, username, normalizedUsername, password, safeRole, onResult)
                }
            }
    }

    // Emails are deliberately not saved here: profiles and usernames can be read by other people,
    // and Firebase Auth already keeps the email (the server looks it up there for username login)
    private fun saveUserProfile(
        userId: String,
        username: String,
        normalizedUsername: String,
        role: UserRole,
        onResult: (Boolean, String?) -> Unit
    ) {
        val userMap = hashMapOf(
            "uid" to userId,
            "username" to username,
            "username_lowercase" to normalizedUsername,
            "role" to role.name
        )

        val usernameMap = hashMapOf(
            "uid" to userId
        )

        // 1. Create the batch instance
        val batch = firestore.batch()

        // 2. Define your document references
        val userRef = firestore.collection("users").document(userId)
        val usernameRef = firestore.collection("usernames").document(normalizedUsername)

        // 3. Queue up both writes into the single batch
        batch.set(userRef, userMap)
        batch.set(usernameRef, usernameMap)

        // 4. Commit the batch to the database all at once
        batch.commit()
            .addOnSuccessListener {
                onResult(true, null) // BOTH writes succeeded cleanly
            }
            .addOnFailureListener { e ->
                // BOTH writes failed/rolled back cleanly to prevent corrupted accounts
                onResult(false, "Auth created, but profile database generation failed: ${e.localizedMessage}")
            }
    }

    /**
     * Logs in the user accepting either their Email OR Username along with their password.
     */
    fun loginUser(input: String, password: String, onResult: (Boolean, String?) -> Unit) {
        val trimmedInput = input.trim()
        val isEmail = Patterns.EMAIL_ADDRESS.matcher(trimmedInput).matches()

        if (isEmail) {
            // 1. Direct Email Login
            auth.signInWithEmailAndPassword(trimmedInput, password)
                .addOnSuccessListener {
                    removeStoredEmail()
                    onResult(true, null)
                }
                .addOnFailureListener { exception -> onResult(false, exception.localizedMessage) }
        } else {
            // 2. Username Login - the server checks the password and returns a one-time sign-in token,
            // so the account's email is never sent to this phone
            functions.getHttpsCallable("signInWithUsername")
                .call(mapOf("username" to trimmedInput, "password" to password))
                .addOnSuccessListener { result ->
                    val token = (result.getData() as? Map<*, *>)?.get("token") as? String
                    if (token == null) {
                        onResult(false, "Login failed. Please try again.")
                        return@addOnSuccessListener
                    }
                    auth.signInWithCustomToken(token)
                        .addOnSuccessListener { onResult(true, null) }
                        .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
                }
                .addOnFailureListener { e -> onResult(false, loginErrorMessage(e)) }
        }
    }

    private fun loginErrorMessage(e: Exception): String {
        if (e !is FirebaseFunctionsException) return "Login failed. Please try again."
        return when (e.code) {
            // The errors signInWithUsername words for people ("Incorrect username or password.")
            FirebaseFunctionsException.Code.UNAUTHENTICATED,
            FirebaseFunctionsException.Code.INVALID_ARGUMENT,
            FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED,
            FirebaseFunctionsException.Code.PERMISSION_DENIED -> e.message ?: "Incorrect username or password."
            FirebaseFunctionsException.Code.UNAVAILABLE -> "Can't reach the server. Check your connection and try again."
            else -> "Login failed. Please try again."
        }
    }

    /**
     * Removes an email that older app versions saved in this user's profile and username record.
     * Firebase Auth keeps the email, so nothing is lost. Runs quietly after login.
     */
    private fun removeStoredEmail() {
        val uid = auth.currentUser?.uid ?: return
        val userRef = firestore.collection("users").document(uid)
        userRef.get().addOnSuccessListener { profile ->
            if (!profile.contains("email")) return@addOnSuccessListener
            val batch = firestore.batch()
            batch.update(userRef, "email", FieldValue.delete())
            profile.getString("username_lowercase")?.takeIf { it.isNotBlank() }?.let { name ->
                batch.set(firestore.collection("usernames").document(name), mapOf("uid" to uid))
            }
            batch.commit().addOnFailureListener { e ->
                android.util.Log.w("AuthRepository", "Couldn't remove stored email: ${e.message}")
            }
        }
    }

    /**
     * Emails a password reset link (Firebase Auth's built-in flow - no server or Blaze plan needed).
     * Accepts an email or a username, like login.
     *
     * Reports success even when no account matches, so this can't be used to discover which
     * emails or usernames have accounts. Only real problems (bad email format, no network) fail.
     */
    fun sendPasswordReset(input: String, onResult: (Boolean, String?) -> Unit) {
        val trimmedInput = input.trim()
        if (trimmedInput.isEmpty()) {
            onResult(false, "Please enter your email or username.")
            return
        }

        fun sendTo(email: String) {
            auth.sendPasswordResetEmail(email)
                .addOnSuccessListener { onResult(true, null) }
                .addOnFailureListener { e ->
                    when (e) {
                        // No account with that email - answer the same as success
                        is FirebaseAuthInvalidUserException -> onResult(true, null)
                        is FirebaseAuthInvalidCredentialsException -> onResult(false, "Please enter a valid email address.")
                        else -> onResult(false, e.localizedMessage ?: "Couldn't send the reset email. Please try again.")
                    }
                }
        }

        if (Patterns.EMAIL_ADDRESS.matcher(trimmedInput).matches()) {
            sendTo(trimmedInput)
        } else {
            // Username: the server finds the email and sends the reset link, so the email stays private.
            // It answers the same whether or not the username exists.
            functions.getHttpsCallable("sendPasswordResetForUsername")
                .call(mapOf("username" to trimmedInput))
                .addOnSuccessListener { onResult(true, null) }
                .addOnFailureListener { e ->
                    onResult(false, e.localizedMessage ?: "Couldn't send the reset email. Please try again.")
                }
        }
    }

    // Helper function to fetch user's role after login (defaults existing users with missing role field to USER)
    fun getUserRole(userId: String, onResult: (UserRole, String?) -> Unit) {
        firestore.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                if (!document.exists()) {
                    onResult(UserRole.USER, null)
                    return@addOnSuccessListener
                }
                val roleString = document.getString("role")
                val role = try {
                    if (roleString != null) UserRole.valueOf(roleString) else UserRole.USER
                } catch (e: IllegalArgumentException) {
                    UserRole.USER
                }

                // Automatically backfill the missing "role" field in Firestore for existing users
                if (roleString == null) {
                    firestore.collection("users").document(userId)
                        .update("role", UserRole.USER.name)
                }

                onResult(role, null)
            }
            .addOnFailureListener { e ->
                onResult(UserRole.USER, e.localizedMessage)
            }
    }

    /**
     * Stops push notifications to this phone, signs out, and wipes Firestore's on-device cache,
     * so no chats, contacts or support conversations are left on the phone.
     * [onComplete] runs once the wipe finishes.
     * Note: any writes made offline that haven't synced yet are discarded.
     */
    fun logoutUser(onComplete: () -> Unit = {}) {
        FcmTokenManager.invalidateCurrentToken()
        auth.signOut()
        wipeOfflineCache(onComplete)
    }

    /**
     * Counts the signed-in user's messages and contact edits that haven't reached the server.
     * First gives pending writes up to [graceMillis] to finish (so a quick sync while online doesn't
     * cause a warning), then reads only the on-device cache - works offline, and skips locations.
     * Covers messages queued in earlier sessions too, since Firestore keeps them across restarts.
     */
    fun checkForUnsyncedChanges(graceMillis: Long = 1_500, onResult: (UnsyncedChanges) -> Unit) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onResult(UnsyncedChanges())
            return
        }

        val handler = Handler(Looper.getMainLooper())
        var started = false
        fun countPendingInCache() {
            if (started) return
            started = true
            handler.removeCallbacksAndMessages(null)

            val db = firestore
            // Chat messages and the requester's own support messages (sent as ANONYMOUS)
            val messagesTask = db.collectionGroup("messages")
                .whereIn("senderId", listOf(uid, SupportChatRepository.ANONYMOUS_SENDER_ID))
                .get(Source.CACHE)
            // Contact info (name, phone, notes) lives in users/{me}/notes
            val contactEditsTask = db.collection("users").document(uid).collection("notes")
                .get(Source.CACHE)

            Tasks.whenAllComplete(messagesTask, contactEditsTask).addOnCompleteListener {
                fun pendingCount(task: com.google.android.gms.tasks.Task<QuerySnapshot>) =
                    if (task.isSuccessful) task.result.documents.count { it.metadata.hasPendingWrites() } else 0

                onResult(UnsyncedChanges(pendingCount(messagesTask), pendingCount(contactEditsTask)))
            }
        }

        handler.postDelayed({ countPendingInCache() }, graceMillis)
        firestore.waitForPendingWrites().addOnCompleteListener { countPendingInCache() }
    }

    private fun wipeOfflineCache(onComplete: () -> Unit) {
        // The cache can only be cleared once the Firestore client is shut down. Repositories
        // fetch the instance on every use, so they pick up a fresh one automatically afterwards.
        val db = firestore
        db.terminate()
            .continueWithTask { db.clearPersistence() }
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    android.util.Log.e("FIRESTORE", "Failed to wipe offline cache: ${task.exception?.message}")
                }
                onComplete()
            }
    }
    fun getCurrentUser() = auth.currentUser
}
