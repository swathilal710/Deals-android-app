package com.scampy_hippos.deals.ui.coverapp

import com.scampy_hippos.deals.ui.auth.RegisterScreen
import com.scampy_hippos.deals.ui.secureapp.SecureApp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

private val PlumPurple = Color(0xFFA5479B)
//private val LightPurple = Color(0xFFC6ABF4)
//private val LightGreen = Color(0xFFB3D6BE)
//private val DarkGreen = Color(0xFF87CCA3)
//private val NavyBlue = Color(0xFF2E416C)
//private val Black = Color(0xFF1E1E1E)


enum class Screen {
    HOME,
    CART,
    PROFILE,
    SECURE
}

@Composable
fun HomeScreen() {

    var currentScreen by remember {
        mutableStateOf(Screen.HOME)
    }

    when (currentScreen) {
        Screen.HOME -> {
            HomeContent(
                onCartClick = { currentScreen = Screen.CART },
                onProfileClick = { currentScreen = Screen.PROFILE }
            )
        }

        Screen.CART -> {
            CartScreen(
                onBack = { currentScreen = Screen.HOME }
            )
        }

        Screen.PROFILE -> {
            RegisterScreen(
                onBack = {
                    currentScreen = Screen.HOME
                },
                onSecureApp = {
                    currentScreen = Screen.SECURE
                }
            )
        }

        Screen.SECURE -> {
            SecureApp()
        }
    }
}
@Composable
fun HomeContent(
    onCartClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Scaffold(
        bottomBar = {
            BottomNavigationBar(
                onCartClick = onCartClick,
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp)
        ) {

            Text("DEALS")

            Spacer(modifier = Modifier.height(20.dp))

            Text("All the best deals in one place")
        }
    }
}

@Composable
fun BottomNavigationBar(
    onCartClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {

        Button(onClick = { }) {
            Text("Home")
        }

        Button(onClick = { }) {
            Text("Search")
        }

        Button(onClick = onCartClick) {
            Text("Cart")
        }

        Button(onClick = { }) {
            Text("♥")
        }

        Button(onClick = onProfileClick) {
            Text("Profile")
        }
    }
}

@Composable
fun CartScreen(
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(30.dp)
    ) {

        Text("Shopping Cart")

        Spacer(modifier = Modifier.height(30.dp))

        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = PlumPurple)
        ) {
            Text("Back to Home")
        }
    }
}

/*@Composable
fun ProfileScreen(
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(30.dp)
    ) {

        Text("Profile")

        Spacer(modifier = Modifier.height(30.dp))

        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = PlumPurple)
        ) {
            Text("Back to Home")
        }
    }
}*/

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    HomeScreen()
}