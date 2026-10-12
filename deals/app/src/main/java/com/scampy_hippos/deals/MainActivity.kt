package com.scampy_hippos.deals

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.scampy_hippos.deals.ui.DealsApp
import com.scampy_hippos.deals.ui.theme.DEALSTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DEALSTheme {
                DealsApp()
            }
        }
    }
}
