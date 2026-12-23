package io.github.sachachtrl.droidpilot

import android.app.Application
import io.github.sachachtrl.droidpilot.collectors.device.DeviceCollector

class DroidPilotApplication : Application() {
    val deviceCollector by lazy { DeviceCollector(this) }
}
