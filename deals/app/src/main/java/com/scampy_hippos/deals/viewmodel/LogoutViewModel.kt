package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.ViewModel
import com.scampy_hippos.deals.data.network.ConnectivityObserver
import com.scampy_hippos.deals.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

// What the logout confirmation should warn about
data class LogoutWarning(
    val unsentMessageCount: Int = 0,
    val unsavedContactEditCount: Int = 0,
    val isOffline: Boolean = false
) {
    val hasUnsentWork: Boolean get() = unsentMessageCount > 0 || unsavedContactEditCount > 0
}

data class LogoutUiState(
    val isChecking: Boolean = false,
    val warning: LogoutWarning? = null   // non-null = show the confirmation dialog
)

@HiltViewModel
class LogoutViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val connectivityObserver: ConnectivityObserver
) : ViewModel() {

    private val _uiState = MutableStateFlow(LogoutUiState())
    val uiState: StateFlow<LogoutUiState> = _uiState.asStateFlow()

    /** Checks for anything logout would throw away, then shows the confirmation. */
    fun requestLogout() {
        if (_uiState.value.isChecking || _uiState.value.warning != null) return
        _uiState.value = LogoutUiState(isChecking = true)

        authRepository.checkForUnsyncedChanges { changes ->
            _uiState.value = LogoutUiState(
                warning = LogoutWarning(
                    unsentMessageCount = changes.unsentMessages,
                    unsavedContactEditCount = changes.unsavedContactEdits,
                    isOffline = !connectivityObserver.isOnlineNow()
                )
            )
        }
    }

    fun dismiss() {
        _uiState.value = LogoutUiState()
    }
}
