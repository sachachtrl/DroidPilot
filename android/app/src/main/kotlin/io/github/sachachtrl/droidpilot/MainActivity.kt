package io.github.sachachtrl.droidpilot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.sachachtrl.droidpilot.ui.DeviceViewModel
import io.github.sachachtrl.droidpilot.ui.DroidPilotApp
import io.github.sachachtrl.droidpilot.ui.DroidPilotTheme

class MainActivity : ComponentActivity() {
    private val deviceViewModel: DeviceViewModel by viewModels {
        viewModelFactory {
            initializer { DeviceViewModel((application as DroidPilotApplication).deviceCollector) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DroidPilotTheme { DroidPilotApp(deviceViewModel) }
        }
    }
}
