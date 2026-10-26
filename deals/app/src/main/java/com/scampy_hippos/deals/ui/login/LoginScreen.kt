package com.scampy_hippos.deals.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.data.repository.UserRole
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.LoginUiState
import com.scampy_hippos.deals.viewmodel.LoginViewModel
import com.scampy_hippos.deals.viewmodel.PasswordResetUiState

@Composable
fun LoginScreen(
    authRepository: AuthRepository? = null,
    onCreateAccount: () -> Unit,
    onForgotPassword: () -> Unit = {},
    onBypass: () -> Unit,
    onLoginSuccess: ((UserRole) -> Unit)? = null,
    loginViewModel: LoginViewModel? = if (LocalInspectionMode.current) null else hiltViewModel()
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val loginButtonFocusRequester = remember { FocusRequester() }

    val uiState by (loginViewModel?.uiState ?: MutableLiveData(LoginUiState())).observeAsState(LoginUiState())
    val resetState by (loginViewModel?.passwordResetState ?: MutableLiveData(PasswordResetUiState()))
        .observeAsState(PasswordResetUiState())
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        PasswordResetDialog(
            initialInput = email,
            state = resetState,
            onSend = { input -> loginViewModel?.sendPasswordReset(input) },
            onDismiss = {
                showResetDialog = false
                loginViewModel?.resetPasswordResetState()
            }
        )
    }

    LaunchedEffect(uiState.isLoggedIn) {
        if (uiState.isLoggedIn && !uiState.isLoading) {
            onLoginSuccess?.invoke(uiState.userRole ?: UserRole.USER)
            loginViewModel?.resetState()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MintBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .background(
                        color = Color.White,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hippo_mascot),
                    contentDescription = "Hippo mascot",
                    modifier = Modifier.size(300.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text("Access EXCLUSIVE DEALS Member Deals!")
            Spacer(modifier = Modifier.height(60.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .border(
                        width = 1.dp,
                        color = White.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(35.dp)
                    ),
                shape = RoundedCornerShape(35.dp),
                color = White.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(30.dp)
                ) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.replace("\n", "").replace("\r", "") },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Email/Username",
                                color = Navy
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Navy,
                            unfocusedTextColor = Navy,
                            focusedBorderColor = Navy,
                            unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.replace("\n", "").replace("\r", "") },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Password",
                                color = Navy
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                keyboardController?.hide()
                                loginButtonFocusRequester.requestFocus()
                                loginViewModel?.login(email, password)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp),
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Navy,
                            unfocusedTextColor = Navy,
                            focusedBorderColor = Navy,
                            unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible }
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Filled.VisibilityOff
                                    } else {
                                        Icons.Filled.Visibility
                                    },
                                    contentDescription = if (passwordVisible) {
                                        "Hide password"
                                    } else {
                                        "Show password"
                                    },
                                    tint = Navy
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Forgot Password?",
                        color = Navy,
                        modifier = Modifier.clickable {
                            showResetDialog = true
                            onForgotPassword()
                        }
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            loginViewModel?.login(email, password)
                        },
                        enabled = !uiState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(loginButtonFocusRequester),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Navy
                        ),
                        shape = RoundedCornerShape(35.dp)
                    ) {
                        Text(
                            text = if (uiState.isLoading) {
                                "Logging in..."
                            } else {
                                "Log in"
                            }
                        )
                    }

                    if (uiState.error != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = uiState.error ?: "",
                            color = Color.Red
                        )
                    }

                    if (uiState.isLoggedIn) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val roleText = when (uiState.userRole) {
                            UserRole.ADMIN -> "Admin"
                            UserRole.SUPPORT -> "Support"
                            UserRole.TRUSTED_USER -> "Trusted User"
                            else -> "Standard User"
                        }
                        Text(
                            text = "Login successful! ($roleText)",
                            color = Navy
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            onCreateAccount()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Navy.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text("Create New Account")
                    }
                }
            }
        }
    }
}

// "Forgot Password?" - emails a reset link via Firebase Auth. Prefilled with whatever was typed in the login field.
@Composable
private fun PasswordResetDialog(
    initialInput: String,
    state: PasswordResetUiState,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf(initialInput) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Reset Password", fontWeight = FontWeight.Bold, color = Navy)
        },
        text = {
            Column {
                if (state.isSent) {
                    Text(
                        text = "If an account exists for that email or username, we've sent it a link to reset your password.",
                        color = Navy
                    )
                } else {
                    Text(
                        text = "Enter your email or username and we'll email you a link to reset your password.",
                        color = Navy
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text(text = "Email/Username", color = Navy) },
                        singleLine = true,
                        enabled = !state.isSending,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Navy,
                            unfocusedTextColor = Navy,
                            focusedBorderColor = Navy,
                            unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        )
                    )
                    if (state.error != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = state.error, color = Color.Red)
                    }
                }
            }
        },
        confirmButton = {
            if (state.isSent) {
                TextButton(onClick = onDismiss) {
                    Text("OK", fontWeight = FontWeight.Bold, color = Purple)
                }
            } else {
                TextButton(
                    onClick = { onSend(input) },
                    enabled = !state.isSending && input.isNotBlank()
                ) {
                    Text(
                        text = if (state.isSending) "Sending..." else "Send Link",
                        fontWeight = FontWeight.Bold,
                        color = Purple
                    )
                }
            }
        },
        dismissButton = {
            if (!state.isSent) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", fontWeight = FontWeight.Bold, color = Navy)
                }
            }
        },
        containerColor = White,
        shape = RoundedCornerShape(24.dp)
    )
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    LoginScreen(
        onCreateAccount = {},
        onForgotPassword = {},
        onBypass = {}
    )
}
