package io.github.sachachtrl.droidpilot

import android.app.Application
import io.github.sachachtrl.droidpilot.collectors.apps.AppsCollector
import io.github.sachachtrl.droidpilot.collectors.battery.BatteryCollector
import io.github.sachachtrl.droidpilot.collectors.device.DeviceCollector
import io.github.sachachtrl.droidpilot.collectors.network.NetworkCollector
import io.github.sachachtrl.droidpilot.collectors.security.SecurityCollector
import io.github.sachachtrl.droidpilot.integrations.shizuku.AppBatteryUsageCollector
import io.github.sachachtrl.droidpilot.integrations.shizuku.CrashCollector
import io.github.sachachtrl.droidpilot.integrations.shizuku.ShizukuAccess
import io.github.sachachtrl.droidpilot.report.ReportExporter

class DroidPilotApplication : Application() {
    val deviceCollector by lazy { DeviceCollector(this) }
    val appsCollector by lazy { AppsCollector(this) }
    val batteryCollector by lazy { BatteryCollector(this) }
    val networkCollector by lazy { NetworkCollector(this) }
    val securityCollector by lazy { SecurityCollector(this) }

    val shizuku by lazy { ShizukuAccess(this) }
    val appBatteryUsageCollector by lazy { AppBatteryUsageCollector(this, shizuku) }
    val crashCollector by lazy { CrashCollector(shizuku) }

    val reportExporter by lazy {
        ReportExporter(
            appVersion = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty(),
            device = deviceCollector,
            security = securityCollector,
            apps = appsCollector,
            battery = batteryCollector,
            network = networkCollector,
            batteryUsage = appBatteryUsageCollector,
            crashes = crashCollector,
        )
    }
}
