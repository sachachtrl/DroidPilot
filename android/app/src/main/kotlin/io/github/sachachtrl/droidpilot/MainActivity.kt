package io.github.sachachtrl.droidpilot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.sachachtrl.droidpilot.ui.DroidPilotApp
import io.github.sachachtrl.droidpilot.ui.DroidPilotTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DroidPilotTheme { DroidPilotApp(application as DroidPilotApplication) }
        }
    }
}
