package com.scampy_hippos.deals.ui.signup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.data.repository.UserRole
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.RegisterViewModel

@Composable
fun CreateAccountScreen(
    onBack: () -> Unit,
    onAccountCreated: () -> Unit = {},
    registerViewModel: RegisterViewModel = hiltViewModel()
) {
    val registrationResult by registerViewModel.registrationResult.observeAsState()

    CreateAccountScreenContent(
        onBack = onBack,
        onAccountCreated = onAccountCreated,
        registrationResult = registrationResult,
        onRegister = { email, username, password, confirmPassword, role ->
            registerViewModel.register(
                email = email,
                username = username,
                password = password,
                confirmPassword = confirmPassword,
                role = role
            )
        },
        onResetResult = {
            registerViewModel.resetRegistrationResult()
        }
    )
}

@Composable
fun CreateAccountScreenContent(
    onBack: () -> Unit,
    onAccountCreated: () -> Unit = {},
    registrationResult: Pair<Boolean, String?>? = null,
    onRegister: (String, String, String, String, UserRole) -> Unit = { _, _, _, _, _ -> },
    onResetResult: () -> Unit = {}
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.USER) }
    var roleDropdownExpanded by remember { mutableStateOf(false) }

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    // Clear fields when registration succeeds
    LaunchedEffect(registrationResult) {
        if (registrationResult?.first == true) {
            username = ""
            email = ""
            password = ""
            confirmPassword = ""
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
                .verticalScroll(rememberScrollState())
                .padding(
                    top = 60.dp,
                    bottom = 40.dp,
                    start = 24.dp,
                    end = 24.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Create New Account",
                color = Navy
            )

            Spacer(
                modifier = Modifier.height(24.dp)
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = White.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(35.dp)
                    ),
                shape = RoundedCornerShape(35.dp),
                color = White.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text("Account Type", color = Navy)

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { roleDropdownExpanded = !roleDropdownExpanded },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PaleLavenderCard.copy(alpha = 1.0f)
                            ),
                            shape = RoundedCornerShape(15.dp)
                        ) {
                            Text(
                                text = if (selectedRole == UserRole.TRUSTED_USER) "Trusted User" else "Standard User",
                                color = Navy
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Dropdown menu",
                                tint = Navy
                            )
                        }

                        DropdownMenu(
                            expanded = roleDropdownExpanded,
                            onDismissRequest = { roleDropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Standard User") },
                                onClick = {
                                    selectedRole = UserRole.USER
                                    roleDropdownExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Trusted User") },
                                onClick = {
                                    selectedRole = UserRole.TRUSTED_USER
                                    roleDropdownExpanded = false
                                }
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = {
                            Text("Username", color = Navy)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Navy,
                            unfocusedTextColor = Navy,
                            focusedLabelColor = Navy,
                            unfocusedLabelColor = Navy.copy(alpha = 0.6f),
                            focusedBorderColor = Navy,
                            unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        )
                    )

                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = {
                            Text("Email", color = Navy)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Navy,
                            unfocusedTextColor = Navy,
                            focusedLabelColor = Navy,
                            unfocusedLabelColor = Navy.copy(alpha = 0.6f),
                            focusedBorderColor = Navy,
                            unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        )
                    )

                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = {
                            Text("Password", color = Navy)
                        },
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
                            focusedLabelColor = Navy,
                            unfocusedLabelColor = Navy.copy(alpha = 0.6f),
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
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = Navy
                                )
                            }
                        }
                    )

                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = {
                            Text("Confirm Password", color = Navy)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp),
                        visualTransformation = if (confirmPasswordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Navy,
                            unfocusedTextColor = Navy,
                            focusedLabelColor = Navy,
                            unfocusedLabelColor = Navy.copy(alpha = 0.6f),
                            focusedBorderColor = Navy,
                            unfocusedBorderColor = Navy.copy(alpha = 0.4f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        trailingIcon = {
                            IconButton(
                                onClick = { confirmPasswordVisible = !confirmPasswordVisible }
                            ) {
                                Icon(
                                    imageVector = if (confirmPasswordVisible) {
                                        Icons.Filled.VisibilityOff
                                    } else {
                                        Icons.Filled.Visibility
                                    },
                                    contentDescription = if (confirmPasswordVisible) "Hide password" else "Show password",
                                    tint = Navy
                                )
                            }
                        }
                    )

                    Spacer(
                        modifier = Modifier.height(20.dp)
                    )

                    Button(
                        onClick = {
                            onRegister(email, username, password, confirmPassword, selectedRole)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Navy
                        ),
                        shape = RoundedCornerShape(35.dp)
                    ) {
                        Text("Create Account")
                    }

                    registrationResult?.let { (success, message) ->
                        Spacer(modifier = Modifier.height(12.dp))
                        if (success) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = Color(0xFFD4EDDA),
                                shape = RoundedCornerShape(15.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Success",
                                        tint = Color(0xFF155724)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Account created successfully!",
                                        color = Color(0xFF155724),
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onResetResult()
                                            onAccountCreated()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Navy),
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Continue to Login", color = White)
                                    }
                                }
                            }
                        } else if (!message.isNullOrBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = Color(0xFFF8D7DA),
                                shape = RoundedCornerShape(15.dp)
                            ) {
                                Text(
                                    text = message,
                                    color = Color(0xFF721C24),
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(14.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    val isSuccess = registrationResult?.first == true
                    if (!isSuccess) {
                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )

                        Button(
                            onClick = {
                                onResetResult()
                                onBack()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent
                            )
                        ) {
                            Text(
                                text = "Back to Login",
                                color = Navy
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 392, heightDp = 800)
@Composable
fun CreateAccountScreenPreview() {
    MaterialTheme {
        CreateAccountScreenContent(onBack = {})
    }
}