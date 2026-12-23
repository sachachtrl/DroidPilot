package io.github.sachachtrl.droidpilot.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.sachachtrl.droidpilot.R
import io.github.sachachtrl.droidpilot.collectors.security.SecurityInfo

@Composable
fun SecurityScreen(state: CollectorState<SecurityInfo>, onRefresh: () -> Unit) {
    ScreenColumn(R.string.nav_security) {
        CollectedContent(state, onRefresh) { info ->
            Section(R.string.section_protection) {
                ReadingRow(R.string.screen_lock, info.screenLock) { yesNo(it) }
                ReadingRow(R.string.storage_encrypted, info.storageEncrypted) { yesNo(it) }
            }
            Section(R.string.section_debugging) {
                ReadingRow(R.string.developer_options, info.developerOptions) { yesNo(it) }
                ReadingRow(R.string.usb_debugging, info.usbDebugging) { yesNo(it) }
                Text(stringResource(R.string.usb_debugging_explanation))
            }
        }
    }
}
