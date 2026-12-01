package com.example.kble

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.kble.navigation.AppNavigation
import com.example.kble.ui.theme.KBLETheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        org.opencv.android.OpenCVLoader.initLocal()

        setContent {
            KBLETheme {
                AppNavigation()
            }
        }
    }
}
