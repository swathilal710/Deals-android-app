package com.scampy_hippos.deals.data.repository

import android.util.Patterns
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.memoryCacheSettings
import com.scampy_hippos.deals.notifications.FcmTokenManager

enum class UserRole {
    USER,
    TRUSTED_USER,
    SUPPORT,
    ADMIN
}

class AuthRepository {
    private val auth: FirebaseAuth = Firebase.auth
    //DO NOT CHANGE THE NEXT LINE UNDER ANY CIRCUMSTANCES
    // (Database name unchanged. `get()` fetches a fresh instance after logout shuts the old one down.)
    private val firestore: FirebaseFirestore get() = Firebase.firestore("scampiehipposdeals")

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
                    saveUserProfile(userId, email, username, normalizedUsername, role, onResult)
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

    private fun saveUserProfile(
        userId: String,
        email: String,
        username: String,
        normalizedUsername: String,
        role: UserRole,
        onResult: (Boolean, String?) -> Unit
    ) {
        val userMap = hashMapOf(
            "uid" to userId,
            "email" to email,
            "username" to username,
            "username_lowercase" to normalizedUsername,
            "role" to role.name
        )

        val usernameMap = hashMapOf(
            "uid" to userId,
            "email" to email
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
                .addOnSuccessListener { onResult(true, null) }
                .addOnFailureListener { exception -> onResult(false, exception.localizedMessage) }
        } else {
            // 2. Username Login -> Retrieve email associated with username
            val normalizedUsername = trimmedInput.lowercase()

            // This collection is PUBLIC read, so it will successfully run while unauthenticated
            firestore.collection("usernames").document(normalizedUsername).get()
                .addOnSuccessListener { usernameDoc ->
                    if (usernameDoc.exists()) {
                        val email = usernameDoc.getString("email")

                        if (email != null) {
                            auth.signInWithEmailAndPassword(email, password)
                                .addOnSuccessListener { onResult(true, null) }
                                .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
                        } else {
                            onResult(false, "The username document exists but contains no email link.")
                        }
                    } else {
                        // Do NOT search the 'users' collection here. It requires auth and will always fail.
                        onResult(false, "No account found with the username '$trimmedInput'.")
                    }
                }
                .addOnFailureListener { e ->
                    onResult(false, "Username lookup failed: ${e.localizedMessage}")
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
            // Username -> email, using the same public lookup as login
            firestore.collection("usernames").document(trimmedInput.lowercase()).get()
                .addOnSuccessListener { usernameDoc ->
                    val email = usernameDoc.getString("email")
                    if (email != null) sendTo(email) else onResult(true, null)
                }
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
