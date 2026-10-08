package com.scampy_hippos.deals

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.scampy_hippos.deals.ui.components.DocumentUploadSection
import com.scampy_hippos.deals.ui.components.PhotoUploadSection
import com.scampy_hippos.deals.ui.components.UploadedFilesSection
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
//                MainScreen()
//            }
//        }
//    }
//}
//
//@OptIn(ExperimentalMaterial3Api::class)
//@Composable
//fun MainScreen() {
//    Scaffold(
//        modifier = Modifier.fillMaxSize(),
//        topBar = {
//            TopAppBar(
//                title = {
//                    Text(
//                        text = "DEALS App",
//                        fontWeight = FontWeight.Bold
//                    )
//                },
//                colors = TopAppBarDefaults.topAppBarColors(
//                    containerColor = MaterialTheme.colorScheme.primaryContainer,
//                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
//                )
//            )
//        }
//    ) { innerPadding ->
//        Column(
//            modifier = Modifier
//                .fillMaxSize()
//                .padding(innerPadding)
//                .verticalScroll(rememberScrollState())
//        ) {
//            Spacer(modifier = Modifier.height(16.dp))
//
//            // Photo Upload Section Component
//           PhotoUploadSection()
//
//            Spacer(modifier = Modifier.height(8.dp))
//
//            // Document Upload Section Component (.pdf, .txt, .mp3, etc.)
//            DocumentUploadSection()
//
//            Spacer(modifier = Modifier.height(8.dp))
//
//           // Uploaded Files History & Gallery Section
//            UploadedFilesSection()
//
//            Spacer(modifier = Modifier.height(16.dp))
//        }
//    }
//}
//
//@Preview(showBackground = true)
//@Composable
//fun MainScreenPreview() {
//    DEALSTheme {
//        MainScreen()
//    }
//}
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
