package com.scampy_hippos.deals.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AuthRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()

    fun registerUser(
        email: String,
        username: String, // Added username parameter
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        // Step 1: Clean/lowercase the username to ensure uniqueness checks are case-insensitive
        val normalizedUsername = username.trim().lowercase()

        // Step 2: Query Firestore to see if this username is already claimed
        firestore.collection("usernames").document(normalizedUsername).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // Username is already taken
                    onResult(false, "This username is already taken. Please choose another.")
                } else {
                    // Step 3: Username is free! Proceed with Firebase Auth creation
                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                val userId = task.result?.user?.uid
                                if (userId != null) {
                                    // Step 4: Save the user profile to Firestore
                                    saveUserProfile(userId, email, username, normalizedUsername, onResult)
                                } else {
                                    onResult(false, "User creation succeeded, but user ID was null.")
                                }
                            } else {
                                onResult(false, task.exception?.localizedMessage)
                            }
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
            "username" to username, // Original case for display
            "username_lowercase" to normalizedUsername
        )

        // Write to a 'users' collection using the Auth UID as the document ID
        firestore.collection("users").document(userId).set(userMap)
            .addOnSuccessListener {
                // Reserve the username globally so no one else can take it
                firestore.collection("usernames").document(normalizedUsername).set(hashMapOf("uid" to userId))
                    .addOnSuccessListener {
                        onResult(true, null) // Entire flow succeeded!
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
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, null)
                } else {
                    onResult(false, task.exception?.localizedMessage)
                }
            }
    }
}