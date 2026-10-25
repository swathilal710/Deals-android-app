package com.scampy_hippos.deals.ui.auth

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.viewmodel.RegisterViewModel

@Composable
// onSecureApp TEMPORARY ACCESS !!!
fun RegisterScreen(viewModel: RegisterViewModel = hiltViewModel(),
                   onBack: () -> Unit, onSecureApp: () -> Unit) {
    val context = LocalContext.current

    // 1. Local state for form text inputs
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    // 2. Observe the LiveData from your ViewModel
    val registrationResult by viewModel.registrationResult.observeAsState()

    // 3. Handle the result whenever it changes
    LaunchedEffect(registrationResult) {
        registrationResult?.let { (isSuccess, message) ->
            if (isSuccess) {
                Toast.makeText(context, "Registration Successful!", Toast.LENGTH_SHORT).show()
                // TODO: Navigate to the home/dashboard screen here
            } else {
                Toast.makeText(context, message ?: "Registration Failed", Toast.LENGTH_LONG).show()
            }
        }
    }

    // 4. Layout and Input Fields
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Create Account", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { viewModel.register(email, username, password) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Register")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Back to Home")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onSecureApp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Enter Secure App")
        }
    }
}