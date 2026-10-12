package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.data.repository.UserRole

data class LoginUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val userRole: UserRole? = null,
    val isLoggedIn: Boolean = false
)

class LoginViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableLiveData(LoginUiState())
    val uiState: LiveData<LoginUiState> = _uiState

    fun login(emailOrUsername: String, password: String) {
        if (emailOrUsername.isBlank()) {
            _uiState.value = LoginUiState(error = "Please enter your email or username.")
            return
        }
        if (password.isBlank()) {
            _uiState.value = LoginUiState(error = "Please enter your password.")
            return
        }

        _uiState.value = LoginUiState(isLoading = true)

        authRepository.loginUser(emailOrUsername.trim(), password) { success, errorMessage ->
            if (success) {
                val userId = FirebaseAuth.getInstance().currentUser?.uid
                if (userId != null) {
                    authRepository.getUserRole(userId) { role, roleError ->
                        // FIX: Use postValue for background thread callbacks
                        _uiState.postValue(
                            LoginUiState(
                                isLoggedIn = true,
                                userRole = role,
                                error = roleError
                            )
                        )
                    }
                } else {
                    // FIX: Use postValue here as well
                    _uiState.postValue(
                        LoginUiState(
                            isLoggedIn = true,
                            userRole = UserRole.USER
                        )
                    )
                }
            } else {
                // FIX: Use postValue to push the actual error message safely to the UI
                _uiState.postValue(
                    LoginUiState(
                        isLoading = false,
                        error = errorMessage ?: "Login failed. Please try again."
                    )
                )
            }
        }
    }

    fun resetState() {
        _uiState.value = LoginUiState()
    }
    fun logout() {
        // 1. Tell Firebase to destroy the session token
        authRepository.logoutUser()

        // 2. Clear out the UI state completely and reset isLoggedIn to FALSE
        _uiState.value = LoginUiState(
            isLoggedIn = false,
            userRole = null,
            error = null,
            isLoading = false
        )
    }
}
