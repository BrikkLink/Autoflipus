package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.firebase.configureAppCheck
import com.example.ui.AutoFlipApp
import com.example.ui.theme.AutoFlipTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or ViewModel initialization
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge and render AutoFlip Pro BE/DE terminal
        enableEdgeToEdge()
        setContent {
            AutoFlipTheme {
                AutoFlipApp()
            }
        }
    }
}
