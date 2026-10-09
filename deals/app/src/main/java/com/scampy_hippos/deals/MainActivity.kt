package com.scampy_hippos.deals

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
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
import com.scampy_hippos.deals.ui.theme.DEALSTheme
import com.scampy_hippos.deals.ui.theme.MintBackground
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.data.repository.AuthRepository
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.tooling.preview.Preview
import com.scampy_hippos.deals.ui.coverapp.HomeScreen
import com.scampy_hippos.deals.ui.theme.White
//import androidx.compose.foundation.layout.width


class MainActivity : ComponentActivity() {
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            DEALSTheme {
                HomeScreen(
                    onCartClick = {
                        // Cart navigation later
                    },
                    onProfileClick = {
                        // Profile navigation later
                    }
                )
            }
        }
    }
}
//
////                var showCreateAccount by remember {
////                    mutableStateOf(false)
////                }
////
////                if (showCreateAccount) {
////
////                    CreateAccountScreen(
////                        onBack = {
////                            showCreateAccount = false
////                        }
////                    )
////
////                } else {
////
////                    LoginScreen(
////                        authRepository = authRepository,
////                        onCreateAccount = {
////                            showCreateAccount = true
////                        }
////                    )
////                }
//            }
//        }
//
//@Composable
//fun LoginScreen(
//    authRepository: AuthRepository,
//    onCreateAccount: () -> Unit
//) {
//    //Remember user inputs
//    var email by remember { mutableStateOf("") }
//    var password by remember { mutableStateOf("") }
//
//    //Password visibility state
//    var passwordVisible by remember { mutableStateOf(false) }
//
//    var isLoggingIn by remember { mutableStateOf(false) }
//    var loginError by remember { mutableStateOf<String?>(null) }
//    var loginSuccess by remember { mutableStateOf(false) }
//
//    //frame layout
//    Box(
//        modifier = Modifier
//            .fillMaxSize()
//            .background(MintBackground),
//        contentAlignment = Alignment.TopCenter
//    ) {
//
//        //Everything on the background goes here
//        Column(
//            modifier = Modifier
//                .fillMaxWidth()
//                .padding(top = 80.dp),
//            horizontalAlignment = Alignment.CenterHorizontally,
//            verticalArrangement = Arrangement.Top
//        ) {
//
//            //Hippo logo with white circular background
//            Box(
//                modifier = Modifier
//                    .size(140.dp)
//                    .background(
//                        color = Color.White,
//                        shape = CircleShape
//                    ),
//                contentAlignment = Alignment.Center
//            ) {
//
//                Image(
//                    painter = painterResource(id = R.drawable.hippo_mascot),
//                    contentDescription = "Hippo mascot",
//                    modifier = Modifier.size(300.dp)
//                )
//            }
//
//            Spacer(modifier = Modifier.height(18.dp))
//
//            //Page title
//            Text("Let's Get Shopping!")
//
//            Spacer(modifier = Modifier.height(60.dp))
//
//            //Create the Glass card: transparent panel with rounded corners that contains the login things
//            Surface(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .padding(horizontal = 24.dp)
//                    .border(
//                        width = 1.dp,
//                        color = White.copy(alpha = 0.4f),
//                        shape = RoundedCornerShape(35.dp)
//                    ),
//                shape = RoundedCornerShape(35.dp),
//                color = White.copy(alpha = 0.45f)
//            ) {
//
//                Column(
//                    modifier = Modifier.padding(30.dp)
//                ) {
//
//
//                    //Outline input boxes
//                    OutlinedTextField(
//                        value = email,
//                        //updates val from user input
//                        onValueChange = { email = it },
//                        label = {
//                            Text("Email/Username")
//                        },
//                        modifier = Modifier.fillMaxWidth(),
//                        shape = RoundedCornerShape(15.dp)
//                    )
//
//                    Spacer(modifier = Modifier.height(16.dp))
//
//
//                    OutlinedTextField(
//                        value = password,
//                        onValueChange = { password = it },
//                        label = {
//                            Text("Password")
//                        },
//                        modifier = Modifier.fillMaxWidth(),
//                        shape = RoundedCornerShape(15.dp),
//
//                        //Password visibility toggle
//                        visualTransformation = if (passwordVisible) {
//                            VisualTransformation.None   //pass text appears visible
//                        } else {
//                            PasswordVisualTransformation() //pass appears hidden
//                        },
//
//                        //Puts the eye icon inside the right side of the text field
//                        trailingIcon = {
//                            IconButton(
//                                onClick = {
//                                    passwordVisible = !passwordVisible //flip password visibility state
//                                }
//                            ) {
//                                Icon(
//                                    imageVector =
//                                        if (passwordVisible) {
//                                            Icons.Filled.VisibilityOff
//                                        } else {
//                                            Icons.Filled.Visibility
//                                        },
//                                    contentDescription =
//                                        if (passwordVisible) {
//                                            "Hide password"
//                                        } else {
//                                            "Show password"
//                                        }
//                                )
//                            }
//                        }
//                    )
//
//                    Spacer(modifier = Modifier.height(8.dp))
//
//                    Text("Forgot Password?")
//
//                    Spacer(modifier = Modifier.height(20.dp))
//
//                    //Log in button
//                    Button(
//                        onClick = {
//
//                            //Check that email was entered
//                            if (email.isBlank()) {
//                                loginError = "Please enter your email."
//                                return@Button
//                            }
//
//                            //Check that password was entered
//                            if (password.isBlank()) {
//                                loginError = "Please enter your password."
//                                return@Button
//                            }
//
//                            //Start login
//                            isLoggingIn = true
//                            loginError = null
//                            loginSuccess = false
//
//                            //calls Firebase backend func
//                            authRepository.loginUser(
//                                email = email.trim(),
//                                password = password
//                            ) { success, message -> isLoggingIn = false
//
//                                if (success) {
//                                    loginSuccess = true
//                                } else {
//                                    loginError =
//                                        message ?: "Login failed. Please try again."
//                                }
//                            }
//                        },
//
//                        modifier = Modifier.fillMaxWidth(),
//
//                        colors = ButtonDefaults.buttonColors(
//                            containerColor = Navy
//                        ),
//
//                        shape = RoundedCornerShape(35.dp)
//                    ) {
//
//                        Text(
//                            text = if (isLoggingIn) {
//                                "Logging in..."
//                            } else {
//                                "Log in"
//                            }
//                        )
//                    }
//
//                    //Display login error
//                    if (loginError != null) {
//
//                        Spacer(modifier = Modifier.height(8.dp))
//
//                        Text(
//                            text = loginError ?: "",
//                            color = Color.Red
//                        )
//                    }
//
//                    //Display login success
//                    if (loginSuccess) {
//
//                        Spacer(modifier = Modifier.height(12.dp))
//
//                        Text(
//                            text = "Login successful!",
//                            color = Navy
//                        )
//                    }
//
//                    Spacer(modifier = Modifier.height(12.dp))
//
//                    //Create New Account button
//                    Button(
//                        onClick = {
//                            onCreateAccount()
//                            //Navigation to Create Account will go here
//                        },
//
//                        modifier = Modifier.fillMaxWidth(),
//
//                        colors = ButtonDefaults.buttonColors(
//                            containerColor = Navy.copy(alpha = 0.5f)
//                        ),
//
//                        shape = RoundedCornerShape(18.dp)
//                    ) {
//
//                        Text("Create New Account")
//                    }
//                }
//            }
//        }
//    }
//}
//
//
//@Composable
//fun CreateAccountScreen(
//    onBack: () -> Unit
//) {
//    //Remember user inputs
//    var username by remember { mutableStateOf("") }
//    var email by remember { mutableStateOf("") }
//    var password by remember { mutableStateOf("") }
//    var confirmPassword by remember { mutableStateOf("") }
//    var passwordVisible by remember { mutableStateOf(false) }
//    var confirmPasswordVisible by remember { mutableStateOf(false) }
//
//    Box(
//        modifier = Modifier
//            .fillMaxSize()
//            .background(MintBackground),
//        contentAlignment = Alignment.TopCenter
//    ) {
//
//        Column(
//            modifier = Modifier
//                .fillMaxWidth()
//                .padding(
//                    top = 100.dp,
//                    start = 24.dp,
//                    end = 24.dp
//                ),
//            horizontalAlignment = Alignment.CenterHorizontally
//        ) {
//
//            Text(
//                text = "Create New Account",
//                color = Navy
//            )
//
//            Spacer(
//                modifier = Modifier.height(50.dp)
//            )
//
//            Surface(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .border(
//                        width = 1.dp,
//                        color = White.copy(alpha = 0.4f),
//                        shape = RoundedCornerShape(35.dp)
//                    ),
//                shape = RoundedCornerShape(35.dp),
//                color = White.copy(alpha = 0.45f)
//            ) {
//
//                Column(
//                    modifier = Modifier.padding(30.dp)
//                ) {
//
//                    Text("Account Type")
//
//                    Spacer(
//                        modifier = Modifier.height(16.dp)
//                    )
//
//                    Button(
//                        onClick = {
//                            // We will make the dropdown here next
//                        },
//                        modifier = Modifier.fillMaxWidth(),
//                        colors = ButtonDefaults.buttonColors(
//                            containerColor = PaleLavenderCard.copy(alpha = 1.0f)
//                        ),
//                        shape = RoundedCornerShape(15.dp)
//                    ) {
//                        Text("Select Account Type")
//                    }
//
//                    Spacer(
//                        modifier = Modifier.height(16.dp)
//                    )
//
//                    OutlinedTextField(
//                        value = username,
//                        onValueChange = { username = it },
//                        label = {
//                            Text("Username")
//                        },
//                        modifier = Modifier.fillMaxWidth(),
//                        shape = RoundedCornerShape(15.dp)
//                    )
//
//                    Spacer(
//                        modifier = Modifier.height(16.dp)
//                    )
//
//                    OutlinedTextField(
//                        value = email,
//                        onValueChange = { email = it },
//                        label = {
//                            Text("Email")
//                        },
//                        modifier = Modifier.fillMaxWidth(),
//                        shape = RoundedCornerShape(15.dp)
//                    )
//
//                    Spacer(
//                        modifier = Modifier.height(16.dp)
//                    )
//
//                    OutlinedTextField(
//                        value = password,
//                        onValueChange = { password = it },
//                        label = {
//                            Text("Password")
//                        },
//                        modifier = Modifier.fillMaxWidth(),
//                        shape = RoundedCornerShape(15.dp),
//                        visualTransformation = if (passwordVisible) {
//                            VisualTransformation.None
//                        } else {
//                            PasswordVisualTransformation()
//                        },
//                        trailingIcon = {
//                            IconButton(
//                                onClick = { passwordVisible = !passwordVisible }
//                            ) {
//                                Icon(
//                                    imageVector = if (passwordVisible) {
//                                        Icons.Filled.VisibilityOff
//                                    } else {
//                                        Icons.Filled.Visibility
//                                    },
//                                    contentDescription =
//                                        if (passwordVisible) "Hide password"
//                                        else "Show password"
//                                )
//                            }
//                        }
//                    )
//
//                    Spacer(
//                        modifier = Modifier.height(16.dp)
//                    )
//
//                    OutlinedTextField(
//                        value = confirmPassword,
//                        onValueChange = { confirmPassword = it },
//                        label = {
//                            Text("Confirm Password")
//                        },
//                        modifier = Modifier.fillMaxWidth(),
//                        shape = RoundedCornerShape(15.dp),
//                        visualTransformation = if (confirmPasswordVisible) {
//                            VisualTransformation.None
//                        } else {
//                            PasswordVisualTransformation()
//                        },
//                        trailingIcon = {
//                            IconButton(
//                                onClick = { confirmPasswordVisible = !confirmPasswordVisible }
//                            ) {
//                                Icon(
//                                    imageVector = if (confirmPasswordVisible) {
//                                        Icons.Filled.VisibilityOff
//                                    } else {
//                                        Icons.Filled.Visibility
//                                    },
//                                    contentDescription = if (confirmPasswordVisible) "Hide password" else "Show password"
//                                )
//                            }
//                        }
//                    )
//
//                    Spacer(
//                        modifier = Modifier.height(25.dp)
//                    )
//
//                    Button(
//                        onClick = {
//                            // Firebase registration will go here later
//                        },
//                        modifier = Modifier.fillMaxWidth(),
//                        colors = ButtonDefaults.buttonColors(
//                            containerColor = Navy
//                        ),
//                        shape = RoundedCornerShape(35.dp)
//                    ) {
//                        Text("Create Account")
//                    }
//
//                    Spacer(
//                        modifier = Modifier.height(10.dp)
//                    )
//
//                    Button(
//                        onClick = {
//                            onBack()
//                        },
//                        modifier = Modifier.fillMaxWidth(),
//                        colors = ButtonDefaults.buttonColors(
//                            containerColor = Color.Transparent
//                        )
//                    ) {
//                        Text(
//                            text = "Back to Login",
//                            color = Navy
//                        )
//                    }
//                }
//            }
//        }
//    }
//}
