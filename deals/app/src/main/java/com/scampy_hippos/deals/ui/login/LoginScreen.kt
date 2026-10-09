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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.scampy_hippos.deals.R
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White

@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    onCreateAccount: () -> Unit,
    onForgotPassword: () -> Unit = {},
    onBypass: () -> Unit // TEMP **************************************************************************************************************
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoggingIn by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }
    var loginSuccess by remember { mutableStateOf(false) }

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
            Text("Let's Get Shopping!")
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
                        onValueChange = { email = it },
                        label = { Text("Email/Username") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp),
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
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
                                    }
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Forgot Password?",
                        color = Navy,
                        modifier = Modifier.clickable { onForgotPassword() }
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            if (email.isBlank()) {
                                loginError = "Please enter your email."
                                return@Button
                            }
                            if (password.isBlank()) {
                                loginError = "Please enter your password."
                                return@Button
                            }

                            isLoggingIn = true
                            loginError = null
                            loginSuccess = false

                            authRepository.loginUser(
                                email = email.trim(),
                                password = password
                            ) { success, message ->
                                isLoggingIn = false
                                if (success) {
                                    loginSuccess = true
                                } else {
                                    loginError = message ?: "Login failed. Please try again."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Navy
                        ),
                        shape = RoundedCornerShape(35.dp)
                    ) {
                        Text(
                            text = if (isLoggingIn) {
                                "Logging in..."
                            } else {
                                "Log in"
                            }
                        )
                    }

                    if (loginError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = loginError ?: "",
                            color = Color.Red
                        )
                    }

                    if (loginSuccess) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Login successful!",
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

                    BypassButton(onBypass = onBypass) // TEMP *********************************************************************************
                }
            }
        }
    }
}

// TEMPORARY - FOR TESTING PURPOSES *********************************************************************************************
@Composable
fun BypassButton(onBypass: () -> Unit) {
    Button(
        onClick = onBypass,
        colors = ButtonDefaults.buttonColors(
            containerColor = Purple
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text("Testing Bypass", color = Color.White)
    }
}
