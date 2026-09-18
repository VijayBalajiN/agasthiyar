package com.agasthiyar.guard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.agasthiyar.guard.ui.AgasthiyarApp
import com.agasthiyar.guard.ui.theme.AgasthiyarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AgasthiyarTheme {
                AgasthiyarApp()
            }
        }
    }
}
