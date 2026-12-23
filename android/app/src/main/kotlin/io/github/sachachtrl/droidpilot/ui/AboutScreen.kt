package io.github.sachachtrl.droidpilot.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.sachachtrl.droidpilot.R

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
