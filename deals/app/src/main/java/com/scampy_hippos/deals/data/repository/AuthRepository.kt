package com.scampy_hippos.deals.data.repository

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore


class AuthRepository {
    // Cleaner initialization using KTX extension properties
    private val auth: FirebaseAuth = Firebase.auth
    private val firestore: FirebaseFirestore = Firebase.firestore("scampiehipposdeals")

    fun registerUser(
        email: String,
        username: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val normalizedUsername = username.trim().lowercase()

        // This whole section is awesome. Leaving it exactly as you wrote it,
        // just modernizing the task listeners to matching success/failure patterns.
        firestore.collection("usernames").document(normalizedUsername).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    onResult(false, "This username is already taken. Please choose another.")
                } else {
                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnSuccessListener { authResult ->
                            val userId = authResult.user?.uid
                            if (userId != null) {
                                saveUserProfile(userId, email, username, normalizedUsername, onResult)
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
        onResult: (Boolean, String?) -> Unit
    ) {
        val userMap = hashMapOf(
            "uid" to userId,
            "email" to email,
            "username" to username,
            "username_lowercase" to normalizedUsername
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
}