package io.github.sachachtrl.droidpilot.ui

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.sachachtrl.droidpilot.R
import io.github.sachachtrl.droidpilot.collectors.apps.AppInfo
import io.github.sachachtrl.droidpilot.collectors.battery.BatteryInfo
import io.github.sachachtrl.droidpilot.collectors.device.DeviceInfo
import io.github.sachachtrl.droidpilot.collectors.network.NetworkInfo
import io.github.sachachtrl.droidpilot.collectors.security.SecurityInfo
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.integrations.shizuku.ShizukuState

@Composable
fun DashboardScreen(
    device: CollectorState<DeviceInfo>,
    apps: CollectorState<List<AppInfo>>,
    battery: CollectorState<BatteryInfo>,
    network: CollectorState<NetworkInfo>,
    security: CollectorState<SecurityInfo>,
    shizuku: ShizukuState,
    onRefresh: () -> Unit,
    onOpen: (Destination) -> Unit,
) {
    ScreenColumn(R.string.app_name) {
        TextButton(onRefresh) { Text(stringResource(R.string.refresh_all)) }
        SummarySection(R.string.nav_device, device, { onOpen(Destination.Device) }) { info ->
            ReadingRow(R.string.model, info.model)
            ReadingRow(R.string.android_version, info.androidVersion)
            ReadingRow(R.string.security_patch, info.securityPatch)
        }
        SummarySection(R.string.nav_apps, apps, { onOpen(Destination.Apps) }) { list ->
            ReadingRow(R.string.apps_installed, Reading.Available(list.count { !it.isSystem }))
            ReadingRow(R.string.apps_system, Reading.Available(list.count { it.isSystem }))
        }
        SummarySection(R.string.nav_battery, battery, { onOpen(Destination.Battery) }) { info ->
            ReadingRow(R.string.level, info.levelPercent) { stringResource(R.string.percent, it) }
            ReadingRow(R.string.status, info.status) { stringResource(it.label) }
        }
        SummarySection(R.string.nav_network, network, { onOpen(Destination.Network) }) { info ->
            val active = info.active
            if (active == null) {
                Text(stringResource(R.string.no_network))
            } else {
                ReadingRow(R.string.connection_type, active.transports) { transportNames(it) }
                ReadingRow(R.string.internet_validated, active.internetValidated) { yesNo(it) }
            }
        }
        SummarySection(R.string.nav_security, security, { onOpen(Destination.Security) }) { info ->
            ReadingRow(R.string.screen_lock, info.screenLock) { yesNo(it) }
            ReadingRow(R.string.usb_debugging, info.usbDebugging) { yesNo(it) }
        }
        Section(R.string.nav_extended) {
            Text(stringResource(shizuku.label))
            TextButton({ onOpen(Destination.Extended) }) { Text(stringResource(R.string.view_details)) }
            TextButton({ onOpen(Destination.Crashes) }) { Text(stringResource(R.string.nav_crashes)) }
        }
        Section(R.string.nav_report) {
            Text(stringResource(R.string.report_summary))
            TextButton({ onOpen(Destination.Report) }) { Text(stringResource(R.string.report_create)) }
        }
        TextButton({ onOpen(Destination.About) }) { Text(stringResource(R.string.nav_about)) }
    }
}
