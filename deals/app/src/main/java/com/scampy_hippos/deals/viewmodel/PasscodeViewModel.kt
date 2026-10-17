package com.scampy_hippos.deals.viewmodel

import android.app.Application
import android.os.CountDownTimer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.local.PasscodeManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PasscodeViewModel(application: Application) : AndroidViewModel(application) {

    private val passcodeManager = PasscodeManager(application)
    private var lockoutTimer: CountDownTimer? = null

    private val _uiState = MutableStateFlow(PasscodeUiState())
    val uiState: StateFlow<PasscodeUiState> = _uiState.asStateFlow()

    init {
        checkInitialState()
    }

    fun refreshState() {
        checkInitialState()
    }

    private fun checkInitialState() {
        viewModelScope.launch {
            val isSet = passcodeManager.isPasscodeSet()
            val skipped = passcodeManager.hasSkippedPasscode()
            _uiState.update {
                it.copy(
                    isPasscodeSet = isSet,
                    hasSkipped = skipped,
                    showSkipPrompt = !isSet && skipped
                )
            }

            // FIXED: Using the safe standalone check to prevent accidental failed attempts on startup
            val remainingMs = passcodeManager.getRemainingLockoutTime()
            if (remainingMs > 0) {
                startLockoutCountdown(remainingMs)
            }
        }
    }

    fun skipPasscode() {
        if (_uiState.value.isPasscodeSet) return

        viewModelScope.launch {
            passcodeManager.setSkippedPasscode(true)

            _uiState.update {
                it.copy(
                    hasSkipped = true,
                    showSkipPrompt = false,
                    isSkipSuccess = true,
                    currentInput = "",
                    errorMessage = null
                )
            }
        }
    }

    fun resetSkipState() {
        _uiState.update { it.copy(isSkipSuccess = false) }
    }

    fun resetCreationState() {
        _uiState.update { it.copy(isCreationSuccess = false, currentInput = "") }
    }

    fun resetVerificationState() {
        _uiState.update { it.copy(isVerificationSuccess = false, currentInput = "") }
    }

    /**
     * Call this backend method whenever a digit key (0-9) is clicked in your UI.
     */
    fun onDigitEntered(digit: Char) {
        if (_uiState.value.isLockedOut || _uiState.value.currentInput.length >= 6) return

        val newInput = _uiState.value.currentInput + digit
        _uiState.update { it.copy(currentInput = newInput, errorMessage = null) }

        if (newInput.length == 6) {
            processPasscode(newInput)
        }
    }

    /**
     * Call this backend method when the delete/backspace key is clicked.
     */
    fun onDeleteClicked() {
        if (_uiState.value.isLockedOut || _uiState.value.currentInput.isEmpty()) return

        _uiState.update {
            it.copy(currentInput = it.currentInput.dropLast(1), errorMessage = null)
        }
    }

    /**
     * FIXED: Explicit hook to satisfy "needs to be deleted if the account is logged out from."
     * Call this when your app registers a user logout event.
     */
    fun clearAndResetOnLogout() {
        viewModelScope.launch {
            passcodeManager.clearPasscode()
            passcodeManager.setSkippedPasscode(false)
            lockoutTimer?.cancel()
            _uiState.value = PasscodeUiState() // Fully drops state values back to defaults
        }
    }

    private fun processPasscode(passcode: String) {
        viewModelScope.launch {
            if (!_uiState.value.isPasscodeSet) {
                // SCENARIO A: Setup / Creation Mode
                val registered = passcodeManager.savePasscode(passcode)
                if (registered) {
                    passcodeManager.setSkippedPasscode(false)
                    _uiState.update {
                        it.copy(isPasscodeSet = true, currentInput = "", isCreationSuccess = true)
                    }
                } else {
                    _uiState.update {
                        it.copy(errorMessage = "Invalid setup pin. Use digits only.", currentInput = "")
                    }
                }
            } else {
                // SCENARIO B: Verification / Unlock Mode
                when (val result = passcodeManager.verifyPasscode(passcode)) {
                    is PasscodeManager.VerificationResult.Success -> {
                        // 1. Check if there are any stored failed attempts from an intruder guessing pins
                        // Assuming getFailedAttemptsCount() is available on your PasscodeManager.
                        // If your signature matches another pattern, fetch it via your preferred local storage lookup here.
                        val failedCount = passcodeManager.getFailedAttemptsCount()

                        val alertMsg = if (failedCount > 0) {
                            "Security Notice: There were $failedCount unsuccessful attempts to unlock the secure vault since your last login."
                        } else {
                            null
                        }

                        // 2. Clear out the historical memory counter immediately so it resets for next time
                        passcodeManager.clearFailedAttemptsMemory()

                        _uiState.update {
                            it.copy(
                                isVerificationSuccess = true,
                                currentInput = "",
                                attemptsAlertMessage = alertMsg
                            )
                        }
                    }
                    is PasscodeManager.VerificationResult.InvalidPasscode -> {
                        _uiState.update {
                            it.copy(
                                errorMessage = "Incorrect Passcode. ${result.remainingAttempts} attempts remaining.",
                                currentInput = ""
                            )
                        }
                    }
                    is PasscodeManager.VerificationResult.LockedOut -> {
                        startLockoutCountdown(result.remainingMs)
                    }
                    is PasscodeManager.VerificationResult.NoPasscodeSet -> {
                        _uiState.update { it.copy(isPasscodeSet = false, currentInput = "") }
                    }
                }
            }
        }
    }

    private fun startLockoutCountdown(durationMs: Long) {
        lockoutTimer?.cancel()

        _uiState.update {
            it.copy(
                isLockedOut = true,
                currentInput = "",
                lockoutRemainingSeconds = (durationMs / 1000).coerceAtLeast(1)
            )
        }

        lockoutTimer = object : CountDownTimer(durationMs, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                _uiState.update { it.copy(lockoutRemainingSeconds = millisUntilFinished / 1000) }
            }

            override fun onFinish() {
                _uiState.update { it.copy(isLockedOut = false, lockoutRemainingSeconds = 0L, errorMessage = null) }
            }
        }.start()
    }

    override fun onCleared() {
        super.onCleared()
        lockoutTimer?.cancel()
    }

    fun onQuickExitTriggered() {
        passcodeManager.clearFailedAttemptsMemory()
        _uiState.update {
            it.copy(
                currentInput = "",
                errorMessage = null,
                attemptsAlertMessage = null
            )
        }
    }

    /**
     * Clear active security notification messages from the screen.
     * Call this when the user clicks 'Dismiss' or 'OK' on the warning interface.
     */
    fun clearAlertMessage() {
        _uiState.update { it.copy(attemptsAlertMessage = null) }
    }
}
