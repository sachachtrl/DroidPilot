package io.github.sachachtrl.droidpilot.ui

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.sachachtrl.droidpilot.R

@Composable
fun DashboardScreen(state: DeviceUiState, onRefresh: () -> Unit, onOpenDevice: () -> Unit) {
    ScreenColumn(R.string.app_name) {
        DeviceContent(state, onRefresh) { info ->
            Section(R.string.nav_device) {
                ReadingRow(R.string.model, info.model)
                ReadingRow(R.string.android_version, info.androidVersion)
                ReadingRow(R.string.security_patch, info.securityPatch)
            }
            Section(R.string.section_storage) {
                ReadingRow(R.string.free, info.storageFreeBytes) { bytes(it) }
            }
            Section(R.string.section_memory) {
                ReadingRow(R.string.available, info.memoryAvailableBytes) { bytes(it) }
            }
            Button(onOpenDevice) { Text(stringResource(R.string.view_details)) }
        }
    }
}

@Composable
fun DeviceScreen(state: DeviceUiState, onRefresh: () -> Unit) {
    ScreenColumn(R.string.nav_device) {
        DeviceContent(state, onRefresh) { info ->
            Section(R.string.section_identity) {
                ReadingRow(R.string.manufacturer, info.manufacturer)
                ReadingRow(R.string.brand, info.brand)
                ReadingRow(R.string.model, info.model)
                ReadingRow(R.string.codename, info.codename)
            }
            Section(R.string.section_system) {
                ReadingRow(R.string.android_version, info.androidVersion)
                ReadingRow(R.string.api_level, info.apiLevel)
                ReadingRow(R.string.security_patch, info.securityPatch)
                ReadingRow(R.string.build_number, info.buildNumber)
                ReadingRow(R.string.build_fingerprint, info.buildFingerprint)
                ReadingRow(R.string.kernel_version, info.kernelVersion)
            }
            Section(R.string.section_processor) {
                ReadingRow(R.string.soc_manufacturer, info.socManufacturer)
                ReadingRow(R.string.soc_model, info.socModel)
                ReadingRow(R.string.supported_abis, info.supportedAbis) { it.joinToString() }
                ReadingRow(R.string.processor_count, info.processorCount)
            }
            Section(R.string.section_storage) {
                ReadingRow(R.string.total, info.storageTotalBytes) { bytes(it) }
                ReadingRow(R.string.free, info.storageFreeBytes) { bytes(it) }
            }
            Section(R.string.section_memory) {
                ReadingRow(R.string.total, info.memoryTotalBytes) { bytes(it) }
                ReadingRow(R.string.available, info.memoryAvailableBytes) { bytes(it) }
            }
        }
    }
}

@Composable
fun AboutScreen() {
    val context = LocalContext.current
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
    ScreenColumn(R.string.nav_about) {
        Section(R.string.about_privacy_title) { Text(stringResource(R.string.about_privacy)) }
        Section(R.string.about_readonly_title) { Text(stringResource(R.string.about_readonly)) }
        Section(R.string.about_license_title) { Text(stringResource(R.string.about_license)) }
        Section(R.string.version) { Text(version.orEmpty()) }
    }
}
