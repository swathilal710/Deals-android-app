package com.scampy_hippos.deals

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.ui.theme.DEALSTheme
import com.scampy_hippos.deals.ui.login.LoginScreen
import com.scampy_hippos.deals.ui.signup.CreateAccountScreen
//import com.scampy_hippos.deals.ui.login.PasscodeLoginScreen


//Base class for all the UI activities
class MainActivity : ComponentActivity() {
    private val authRepository = AuthRepository()  //Initialize an authentication repository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            DEALSTheme {    //applies app's theme to all UI components

                //toggle to check if the user is viewing the login or Create Account screen
                var showCreateAccount by remember {
                    mutableStateOf(false)
                }

                //displays CreateAccountScreen
                if (showCreateAccount) {
                    CreateAccountScreen(
                        onBack = {  //allows users to return to the login screen with the "Back to Login" button
                            showCreateAccount = false
                        }
                    )
                } else {    //displays LoginScreen
                    LoginScreen(
                        authRepository = authRepository,
                        onCreateAccount = {
                            showCreateAccount = true
                        }
                    )
                }
            }
        }
    }
}