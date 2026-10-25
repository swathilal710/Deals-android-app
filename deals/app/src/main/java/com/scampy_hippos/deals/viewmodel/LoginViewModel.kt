package com.scampy_hippos.deals.viewmodel

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.data.repository.UserRole
import com.scampy_hippos.deals.data.local.PasscodeManager
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

data class LoginUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val userRole: UserRole? = null,
    val isLoggedIn: Boolean = false
)

data class PasswordResetUiState(
    val isSending: Boolean = false,
    val isSent: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val passcodeManager: PasscodeManager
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
                        _uiState.postValue(
                            LoginUiState(
                                isLoggedIn = true,
                                userRole = role ?: UserRole.USER, // Default if role lookup fails but auth worked
                                error = roleError
                            )
                        )
                    }
                } else {
                    _uiState.postValue(
                        LoginUiState(
                            isLoggedIn = true,
                            userRole = UserRole.USER
                        )
                    )
                }
            } else {
                _uiState.postValue(
                    LoginUiState(
                        isLoading = false,
                        error = errorMessage ?: "Login failed. Please try again."
                    )
                )
            }
        }
    }

    // "Forgot password?" dialog state, kept apart from the login state
    private val _passwordResetState = MutableLiveData(PasswordResetUiState())
    val passwordResetState: LiveData<PasswordResetUiState> = _passwordResetState

    fun sendPasswordReset(emailOrUsername: String) {
        if (_passwordResetState.value?.isSending == true) return
        _passwordResetState.value = PasswordResetUiState(isSending = true)

        authRepository.sendPasswordReset(emailOrUsername) { success, errorMessage ->
            _passwordResetState.postValue(
                if (success) PasswordResetUiState(isSent = true)
                else PasswordResetUiState(error = errorMessage)
            )
        }
    }

    fun resetPasswordResetState() {
        _passwordResetState.value = PasswordResetUiState()
    }

    /**
     * Call this inside your UI tier right after performing navigation
     * to clear out cached successful authentication states.
     */
    fun resetState() {
        _uiState.value = LoginUiState()
    }

    suspend fun logout() {
        authRepository.logoutUser()
        viewModelScope.launch {
            passcodeManager.clearPasscode()
        }
        resetState() // Reused resetState to cleanly wipe the state on logout
    }
}