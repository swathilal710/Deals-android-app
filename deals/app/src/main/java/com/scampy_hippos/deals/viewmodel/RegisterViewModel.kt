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
        // Simple input validation before hitting the repository
        if (username.isBlank()) {
            _registrationResult.value = Pair(false, "Username cannot be empty")
            return
        }

        repository.registerUser(email, username, password) { success, errorMessage ->
            _registrationResult.value = Pair(success, errorMessage)
        }
    }
}