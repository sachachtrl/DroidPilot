package io.github.sachachtrl.droidpilot.collectors.apps

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import io.github.sachachtrl.droidpilot.core.Collector
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.Snapshot
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import io.github.sachachtrl.droidpilot.core.readingOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lists the apps of the current Android user. Other profiles are not visible. */
class AppsCollector(context: Context) : Collector<List<AppInfo>> {
    private val context = context.applicationContext
    private val packages = this.context.packageManager

    override val requiredPermissions = setOf(Manifest.permission.QUERY_ALL_PACKAGES)

    override fun checkAvailability(): Reading.Unavailable? = requiredPermissions
        .firstOrNull { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        ?.let { Reading.Unavailable(UnavailableReason.RESTRICTED, it) }

    override suspend fun collect(): Reading<Snapshot<List<AppInfo>>> = withContext(Dispatchers.IO) {
        checkAvailability() ?: readingOf {
            val sensitive = mutableMapOf<String, Boolean>()
            val apps = installedPackages().mapNotNull { info ->
                info.applicationInfo?.let { read(info, it, sensitive) }
            }
            Snapshot(apps, System.currentTimeMillis())
        }
    }

    private fun installedPackages(): List<PackageInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packages.getInstalledPackages(
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
            )
        } else {
            packages.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        }

    private fun read(
        info: PackageInfo,
        app: ApplicationInfo,
        sensitive: MutableMap<String, Boolean>,
    ) = AppInfo(
        packageName = info.packageName,
        label = app.loadLabel(packages).toString(),
        versionName = readingOf { info.versionName },
        versionCode = info.longVersionCode,
        targetSdk = app.targetSdkVersion,
        isSystem = app.flags and ApplicationInfo.FLAG_SYSTEM != 0,
        isEnabled = app.enabled,
        installedBy = readingOf {
            packages.getInstallSourceInfo(info.packageName).installingPackageName
        },
        firstInstalledMillis = info.firstInstallTime,
        lastUpdatedMillis = info.lastUpdateTime,
        permissions = info.requestedPermissions.orEmpty().mapIndexed { index, name ->
            val flags = info.requestedPermissionsFlags?.getOrNull(index) ?: 0
            AppPermission(
                name = name,
                isGranted = flags and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0,
                isSensitive = sensitive.getOrPut(name) { isSensitive(name) },
            )
        },
    )

    private fun isSensitive(permission: String): Boolean = try {
        packages.getPermissionInfo(permission, 0).protection == PermissionInfo.PROTECTION_DANGEROUS
    } catch (_: PackageManager.NameNotFoundException) {
        false // Not defined on this device, so it cannot give access to anything.
    }
}
