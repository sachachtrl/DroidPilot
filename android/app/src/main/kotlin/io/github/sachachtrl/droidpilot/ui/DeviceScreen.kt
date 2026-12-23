package io.github.sachachtrl.droidpilot.ui

import androidx.compose.runtime.Composable
import io.github.sachachtrl.droidpilot.R
import io.github.sachachtrl.droidpilot.collectors.device.DeviceInfo

@Composable
fun DeviceScreen(state: CollectorState<DeviceInfo>, onRefresh: () -> Unit) {
    ScreenColumn(R.string.nav_device) {
        CollectedContent(state, onRefresh) { info ->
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
