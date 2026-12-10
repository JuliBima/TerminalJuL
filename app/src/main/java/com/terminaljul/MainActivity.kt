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
        val workspace = getExternalFilesDir("workspace") ?: filesDir.resolve("workspace")
        workspace.mkdirs()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF75D6A1),
                    secondary = Color(0xFF8DB7E8),
                    background = Color(0xFF0D1117),
                    surface = Color(0xFF161B22)
                )
            ) {
                TerminalJuLApp(
                    workspace = workspace,
                    termuxInstalled = TermuxBridge.isInstalled(this),
                    onOpenTermux = { TermuxBridge.openTermux(this) }
                )
            }
        }
    }
}
