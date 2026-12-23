package io.github.sachachtrl.droidpilot

import android.app.Application
import io.github.sachachtrl.droidpilot.collectors.apps.AppsCollector
import io.github.sachachtrl.droidpilot.collectors.battery.BatteryCollector
import io.github.sachachtrl.droidpilot.collectors.device.DeviceCollector
import io.github.sachachtrl.droidpilot.collectors.network.NetworkCollector

class DroidPilotApplication : Application() {
    val deviceCollector by lazy { DeviceCollector(this) }
    val appsCollector by lazy { AppsCollector(this) }
    val batteryCollector by lazy { BatteryCollector(this) }
    val networkCollector by lazy { NetworkCollector(this) }
}
