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

class MainActivity : ComponentActivity() {
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            DEALSTheme {
                var showCreateAccount by remember {
                    mutableStateOf(false)
                }

                if (showCreateAccount) {
                    CreateAccountScreen(
                        onBack = {
                            showCreateAccount = false
                        }
                    )
                } else {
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