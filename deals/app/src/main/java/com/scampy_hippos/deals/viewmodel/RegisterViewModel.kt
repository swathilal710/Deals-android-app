package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.scampy_hippos.deals.data.repository.AuthRepository

// Serves as a link between the UI and the repository
class RegisterViewModel : ViewModel() {
    private val repository = AuthRepository()

    // UI elements will observe these states to know what to display
    private val _registrationResult = MutableLiveData<Pair<Boolean, String?>>()
    val registrationResult: LiveData<Pair<Boolean, String?>> = _registrationResult

    // Added username parameter to the register function
    fun register(email: String, username: String, password: String) {
        // 1. Check if username is blank
        if (username.isBlank()) {
            _registrationResult.value = Pair(false, "Username cannot be empty")
            return
        }

        // 2. Check if email is blank (Fixes your crash)
        if (email.isBlank()) {
            _registrationResult.value = Pair(false, "Email cannot be empty")
            return
        }
        // Optional: You could also add a basic pattern check here to ensure it looks like an email
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _registrationResult.value = Pair(false, "Please enter a valid email address")
            return
        }

        // 3. Check if password is blank
        if (password.isBlank()) {
            _registrationResult.value = Pair(false, "Password cannot be empty")
            return
        }

        repository.registerUser(email, username, password) { success, errorMessage ->
            _registrationResult.value = Pair(success, errorMessage)
        }
    }
}