package com.scampy_hippos.deals.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.platform.LocalInspectionMode
import com.scampy_hippos.deals.ui.theme.*
import com.scampy_hippos.deals.viewmodel.PasscodeUiState
import com.scampy_hippos.deals.viewmodel.PasscodeViewModel

@Composable
fun PasscodeLoginScreen(
    onCreationSuccess: () -> Unit,
    onVerificationSuccess: (failedAttempts: Int) -> Unit,
    onSkip: () -> Unit,
    isCartEntry: Boolean = false,
    passcodeViewModel: PasscodeViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    val uiState by passcodeViewModel?.uiState?.collectAsState()
        ?: remember { mutableStateOf(PasscodeUiState()) }

    LaunchedEffect(Unit) {
        passcodeViewModel?.refreshState()
    }

    LaunchedEffect(uiState.isCreationSuccess) {
        if (uiState.isCreationSuccess) {
            passcodeViewModel?.resetCreationState()
            onCreationSuccess()
        }
    }

    LaunchedEffect(uiState.isVerificationSuccess) {
        if (uiState.isVerificationSuccess) {
            val failedAttempts = uiState.failedAttemptsBeforeUnlock
            passcodeViewModel?.resetVerificationState()
            onVerificationSuccess(failedAttempts)
        }
    }

    LaunchedEffect(uiState.isSkipSuccess) {
        if (uiState.isSkipSuccess) {
            passcodeViewModel?.resetSkipState()
            onSkip()
        }
    }

    // Skipping setup only happens after the user confirms it in this pop-up
    var showSkipConfirmation by remember { mutableStateOf(false) }

    if (showSkipConfirmation) {
        AlertDialog(
            onDismissRequest = { showSkipConfirmation = false },
            text = {
                Text(
                    text = "Are you sure you want to proceed without a passcode?",
                    fontSize = 16.sp,
                    color = Navy
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSkipConfirmation = false
                        passcodeViewModel?.skipPasscode()
                    }
                ) {
                    Text("Yes", fontWeight = FontWeight.Bold, color = Purple)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSkipConfirmation = false }) {
                    Text("No", fontWeight = FontWeight.Bold, color = Navy)
                }
            },
            containerColor = White,
            shape = RoundedCornerShape(24.dp)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(White.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Top Header Pill
            Box(
                modifier = Modifier
                    .background(
                        color = MintBackground,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 28.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        uiState.isPasscodeSet -> "Enter Passcode"
                        isCartEntry -> "Create Passcode"
                        else -> "Create Passcode"
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            // 6 Indicator Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 6) {
                    val isFilled = i < uiState.currentInput.length
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(
                                color = if (isFilled) Navy else Color.Transparent,
                                shape = CircleShape
                            )
                            .border(
                                width = 2.dp,
                                color = if (isFilled) Navy else Black,
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Error or Lockout Message
            if (uiState.errorMessage != null) {
                Text(
                    text = uiState.errorMessage ?: "",
                    color = Color.Red,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            } else if (uiState.isLockedOut) {
                Text(
                    text = "Locked out. Try again in ${uiState.lockoutRemainingSeconds}s",
                    color = Color.Red,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Spacer(modifier = Modifier.height(20.dp))
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Numpad Container Card
            Surface(
                modifier = Modifier
                    .width(320.dp)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(32.dp),
                color = Lavender.copy(alpha = 0.35f),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Row 1: 1, 2, 3
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        NumpadButton(digit = '1', onClick = { passcodeViewModel?.onDigitEntered('1') })
                        NumpadButton(digit = '2', onClick = { passcodeViewModel?.onDigitEntered('2') })
                        NumpadButton(digit = '3', onClick = { passcodeViewModel?.onDigitEntered('3') })
                    }

                    // Row 2: 4, 5, 6
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        NumpadButton(digit = '4', onClick = { passcodeViewModel?.onDigitEntered('4') })
                        NumpadButton(digit = '5', onClick = { passcodeViewModel?.onDigitEntered('5') })
                        NumpadButton(digit = '6', onClick = { passcodeViewModel?.onDigitEntered('6') })
                    }

                    // Row 3: 7, 8, 9
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        NumpadButton(digit = '7', onClick = { passcodeViewModel?.onDigitEntered('7') })
                        NumpadButton(digit = '8', onClick = { passcodeViewModel?.onDigitEntered('8') })
                        NumpadButton(digit = '9', onClick = { passcodeViewModel?.onDigitEntered('9') })
                    }

                    // Row 4: Skip/Confirm, 0, Backspace
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        if (!uiState.isPasscodeSet) {
                            Button(
                                onClick = { showSkipConfirmation = true },
                                modifier = Modifier.size(72.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White.copy(alpha = 0.25f),
                                    contentColor = White
                                ),
                                contentPadding = PaddingValues(0.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                            ) {
                                Text(
                                    text = "Skip",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Navy,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(72.dp))
                        }


                        NumpadButton(digit = '0', onClick = { passcodeViewModel?.onDigitEntered('0') })

                        IconButton(
                            onClick = { passcodeViewModel?.onDeleteClicked() },
                            modifier = Modifier
                                .size(72.dp)
                                .background(Color.White.copy(alpha = 0.2f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Delete",
                                tint = Navy,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            /*
                        Spacer(modifier = Modifier.height(16.dp))
                        TextButton(
                            onClick = { passcodeViewModel?.clearAndResetOnLogout() }
                        ) {
                            Text(
                                text = "Reset Passcode",
                                fontSize = 12.sp,
                                color = White.copy(alpha = 0.7f)
                            )
                        }
                        */
        }
    }
}

@Composable
private fun NumpadButton(
    digit: Char,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(72.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = White,
            contentColor = Navy
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
    ) {
        Text(
            text = digit.toString(),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PasscodeLoginScreenPreview() {
    PasscodeLoginScreen(onCreationSuccess = {}, onVerificationSuccess = {}, onSkip = {})
}

// Shown on the secure screen after an unlock that followed wrong passcode attempts
@Composable
fun FailedUnlockAttemptsDialog(
    failedAttempts: Int,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Security Notice", fontWeight = FontWeight.Bold, color = Navy)
        },
        text = {
            Text(
                text = if (failedAttempts == 1) {
                    "There was 1 unsuccessful passcode attempt before you unlocked the app."
                } else {
                    "There were $failedAttempts unsuccessful passcode attempts before you unlocked the app."
                },
                fontSize = 16.sp,
                color = Navy
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK", fontWeight = FontWeight.Bold, color = Purple)
            }
        },
        containerColor = White,
        shape = RoundedCornerShape(24.dp)
    )
}

@Preview(showBackground = true)
@Composable
fun FailedUnlockAttemptsDialogPreview() {
    FailedUnlockAttemptsDialog(failedAttempts = 3, onDismiss = {})
}
