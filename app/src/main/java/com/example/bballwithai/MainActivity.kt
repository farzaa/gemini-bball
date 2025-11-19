package com.example.bballwithai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.bballwithai.ui.navigation.AppNavigation
import com.example.bballwithai.ui.theme.BballwithaiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BballwithaiTheme {
                AppNavigation()
            }
        }
    }
}
