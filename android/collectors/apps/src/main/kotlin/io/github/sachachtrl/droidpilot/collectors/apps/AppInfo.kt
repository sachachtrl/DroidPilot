package io.github.sachachtrl.droidpilot.collectors.apps

import io.github.sachachtrl.droidpilot.core.Reading

data class AppInfo(
    val packageName: String,
    val label: String,
    val versionName: Reading<String>,
    val versionCode: Long,
    val targetSdk: Int,
    val isSystem: Boolean,
    val isEnabled: Boolean,
    /** Package that installed the app. Often absent for system and manually installed apps. */
    val installedBy: Reading<String>,
    val firstInstalledMillis: Long,
    val lastUpdatedMillis: Long,
    val permissions: List<AppPermission>,
) {
    /** A fact about access, not a judgement: legitimate apps need sensitive permissions too. */
    val grantedSensitiveCount: Int = permissions.count { it.isGranted && it.isSensitive }
}

data class AppPermission(
    val name: String,
    val isGranted: Boolean,
    /** Classified as "dangerous" by the operating system running on this device. */
    val isSensitive: Boolean,
)
