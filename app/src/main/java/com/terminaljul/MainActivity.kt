package com.terminaljul

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val workDir = getExternalFilesDir("workspace") ?: filesDir.resolve("workspace")
        workDir.mkdirs()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF44FF44),
                    background = Color.Black,
                    surface = Color(0xFF0A0A0A)
                )
            ) {
                TerminalJuLApp(workspace = workDir)
            }
        }
    }
}
