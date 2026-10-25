package com.scampy_hippos.deals.viewmodel

data class PasscodeUiState(
    val isPasscodeSet: Boolean = false,
    val currentInput: String = "",
    val errorMessage: String? = null,
    val isLockedOut: Boolean = false,
    val lockoutRemainingSeconds: Long = 0L,
    val isCreationSuccess: Boolean = false,
    val isVerificationSuccess: Boolean = false,
    val hasSkipped: Boolean = false,
    val showSkipPrompt: Boolean = false,
    val isSkipSuccess: Boolean = false,
    // Wrong passcode attempts before the latest successful unlock (shown on the secure screen)
    val failedAttemptsBeforeUnlock: Int = 0
)
