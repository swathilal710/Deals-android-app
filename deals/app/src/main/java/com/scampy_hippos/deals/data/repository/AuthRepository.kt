package com.scampy_hippos.deals.data.repository

import android.util.Patterns
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore

enum class UserRole {
    USER,
    TRUSTED_USER
}
class AuthRepository {
    private val auth: FirebaseAuth = Firebase.auth
    private val firestore: FirebaseFirestore = Firebase.firestore

    fun registerUser(
        email: String,
        username: String,
        password: String,
        role: UserRole = UserRole.USER, // Defaults to standard user
        onResult: (Boolean, String?) -> Unit
    ) {
        val normalizedUsername = username.trim().lowercase()

        // 1. Create Firebase Auth account first (authenticates client for Firestore rules)
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val userId = authResult.user?.uid
                if (userId != null) {
                    // 2. Now authenticated, check if username is reserved in Firestore
                    firestore.collection("usernames").document(normalizedUsername).get()
                        .addOnSuccessListener { document ->
                            if (document.exists()) {
                                // Username is taken: clean up created Auth account and return error
                                authResult.user?.delete()
                                onResult(false, "This username is already taken. Please choose another.")
                            } else {
                                saveUserProfile(userId, email, username, normalizedUsername, role, onResult)
                            }
                        }
                        .addOnFailureListener {
                            // Fallback if Firestore query is unreachable: proceed to save user profile
                            saveUserProfile(userId, email, username, normalizedUsername, role, onResult)
                        }
                } else {
                    onResult(false, "User creation succeeded, but user ID was null.")
                }
            }
            .addOnFailureListener { exception ->
                onResult(false, exception.localizedMessage ?: "Registration failed.")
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

        firestore.collection("users").document(userId).set(userMap)
            .addOnSuccessListener {
                firestore.collection("usernames").document(normalizedUsername).set(usernameMap)
                    .addOnSuccessListener {
                        onResult(true, null)
                    }
                    .addOnFailureListener {
                        onResult(true, null)
                    }
            }
            .addOnFailureListener {
                onResult(true, null)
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

            firestore.collection("usernames").document(normalizedUsername).get()
                .addOnSuccessListener { usernameDoc ->
                    if (usernameDoc.exists()) {
                        val email = usernameDoc.getString("email")
                        val uid = usernameDoc.getString("uid")

                        if (email != null) {
                            auth.signInWithEmailAndPassword(email, password)
                                .addOnSuccessListener { onResult(true, null) }
                                .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
                        } else if (uid != null) {
                            // Fallback for older accounts where email wasn't in usernames document
                            firestore.collection("users").document(uid).get()
                                .addOnSuccessListener { userDoc ->
                                    val userEmail = userDoc.getString("email")
                                    if (userEmail != null) {
                                        auth.signInWithEmailAndPassword(userEmail, password)
                                            .addOnSuccessListener { onResult(true, null) }
                                            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
                                    } else {
                                        onResult(false, "Could not find email for this username.")
                                    }
                                }
                                .addOnFailureListener { e ->
                                    onResult(false, "Error fetching user record: ${e.localizedMessage}")
                                }
                        } else {
                            onResult(false, "Invalid username record.")
                        }
                    } else {
                        // Fallback: search users collection directly by username_lowercase
                        searchUsersByUsername(normalizedUsername, password, onResult)
                    }
                }
                .addOnFailureListener { e ->
                    // Fallback: try searching users collection directly if usernames read failed
                    searchUsersByUsername(normalizedUsername, password, onResult, fallbackError = e.localizedMessage)
                }
        }
    }

    private fun searchUsersByUsername(
        normalizedUsername: String,
        password: String,
        onResult: (Boolean, String?) -> Unit,
        fallbackError: String? = null
    ) {
        firestore.collection("users")
            .whereEqualTo("username_lowercase", normalizedUsername)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    val userEmail = querySnapshot.documents[0].getString("email")
                    if (userEmail != null) {
                        auth.signInWithEmailAndPassword(userEmail, password)
                            .addOnSuccessListener { onResult(true, null) }
                            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
                    } else {
                        onResult(false, "Could not find email associated with this username.")
                    }
                } else {
                    onResult(false, "No account found with username '$normalizedUsername'.")
                }
            }
            .addOnFailureListener { e ->
                val err = fallbackError ?: e.localizedMessage
                onResult(false, "Username lookup failed ($err). Please publish updated Firestore rules in Firebase Console or log in with email.")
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
                // Default to USER role if network request fails
                onResult(UserRole.USER, e.localizedMessage)
            }
    }
}
