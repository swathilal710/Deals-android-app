package com.scampy_hippos.deals.data.repository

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
    // Initializing custom database instance
    private val firestore: FirebaseFirestore = Firebase.firestore("scampiehipposdeals")

    fun registerUser(
        email: String,
        username: String,
        password: String,
        role: UserRole = UserRole.USER, // Defaults to standard user
        onResult: (Boolean, String?) -> Unit
    ) {
        val normalizedUsername = username.trim().lowercase()

        firestore.collection("usernames").document(normalizedUsername).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    onResult(false, "This username is already taken. Please choose another.")
                } else {
                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnSuccessListener { authResult ->
                            val userId = authResult.user?.uid
                            if (userId != null) {
                                // Pass the role down to the save function
                                saveUserProfile(userId, email, username, normalizedUsername, role, onResult)
                            } else {
                                onResult(false, "User creation succeeded, but user ID was null.")
                            }
                        }
                        .addOnFailureListener { exception ->
                            onResult(false, exception.localizedMessage)
                        }
                }
            }
            .addOnFailureListener { exception ->
                onResult(false, "Network error checking username: ${exception.localizedMessage}")
            }
    }

    private fun saveUserProfile(
        userId: String,
        email: String,
        username: String,
        normalizedUsername: String,
        role: UserRole, // Added role parameter
        onResult: (Boolean, String?) -> Unit
    ) {
        val userMap = hashMapOf(
            "uid" to userId,
            "email" to email,
            "username" to username,
            "username_lowercase" to normalizedUsername,
            "role" to role.name // Saves as "USER" or "TRUSTED_USER"
        )

        firestore.collection("users").document(userId).set(userMap)
            .addOnSuccessListener {
                firestore.collection("usernames").document(normalizedUsername).set(hashMapOf("uid" to userId))
                    .addOnSuccessListener {
                        onResult(true, null)
                    }
                    .addOnFailureListener { e ->
                        onResult(false, "Failed to reserve username: ${e.localizedMessage}")
                    }
            }
            .addOnFailureListener { exception ->
                onResult(false, "Failed to save profile: ${exception.localizedMessage}")
            }
    }

    fun loginUser(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                onResult(true, null)
            }
            .addOnFailureListener { exception ->
                onResult(false, exception.localizedMessage)
            }
    }

    // New helper function to fetch the user's role after they log in
    fun getUserRole(userId: String, onResult: (UserRole?, String?) -> Unit) {
        firestore.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                val roleString = document.getString("role")
                val role = try {
                    UserRole.valueOf(roleString ?: "USER")
                } catch (e: IllegalArgumentException) {
                    UserRole.USER
                }
                onResult(role, null)
            }
            .addOnFailureListener { e ->
                onResult(null, e.localizedMessage)
            }
    }
}
