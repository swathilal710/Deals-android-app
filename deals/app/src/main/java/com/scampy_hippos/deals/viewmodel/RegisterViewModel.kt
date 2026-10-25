package com.scampy_hippos.deals.viewmodel

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import android.util.Patterns
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.data.repository.UserRole

// Serves as a link between the UI and the repository
@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {

    // UI elements will observe these states to know what to display
    private val _registrationResult = MutableLiveData<Pair<Boolean, String?>?>()
    val registrationResult: LiveData<Pair<Boolean, String?>?> = _registrationResult

    fun register(
        email: String,
        username: String,
        password: String,
        confirmPassword: String = password,
        role: UserRole = UserRole.USER
    ) {
        // 1. Check if username is blank
        if (username.isBlank()) {
            _registrationResult.value = Pair(false, "Username cannot be empty")
            return
        }

        // 2. Check if email is blank
        if (email.isBlank()) {
            _registrationResult.value = Pair(false, "Email cannot be empty")
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _registrationResult.value = Pair(false, "Please enter a valid email address")
            return
        }

        // 3. Check if password is blank
        if (password.isBlank()) {
            _registrationResult.value = Pair(false, "Password cannot be empty")
            return
        }

        // 4. Check if passwords match
        if (password != confirmPassword) {
            _registrationResult.value = Pair(false, "Passwords do not match")
            return
        }

        // 5. Guardrail: Admin and Support roles cannot be assigned during account creation
        if (role == UserRole.ADMIN || role == UserRole.SUPPORT) {
            _registrationResult.value = Pair(false, "Admin and Support roles cannot be selected during account creation.")
            return
        }

        repository.registerUser(email, username, password, role) { success, errorMessage ->
            _registrationResult.value = Pair(success, errorMessage)
        }
    }

    fun resetRegistrationResult() {
        _registrationResult.value = null
    }
}
