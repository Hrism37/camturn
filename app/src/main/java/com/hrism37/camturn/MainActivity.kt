package com.hrism37.camturn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.hrism37.camturn.ui.CamTurnApp
import com.hrism37.camturn.ui.CamTurnTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CamTurnTheme {
                CamTurnApp()
            }
        }
    }
}
