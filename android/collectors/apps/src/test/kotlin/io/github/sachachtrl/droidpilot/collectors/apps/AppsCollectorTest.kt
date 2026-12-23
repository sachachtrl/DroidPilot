package io.github.sachachtrl.droidpilot.collectors.apps

import android.Manifest
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PermissionInfo
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 36])
class AppsCollectorTest {
    private val context = RuntimeEnvironment.getApplication()
    private val packages = shadowOf(context.packageManager)

    @Test
    fun `reads an app and separates requested from granted permissions`() = runTest {
        shadowOf(context).grantPermissions(Manifest.permission.QUERY_ALL_PACKAGES)
        definePermission("test.SENSITIVE", PermissionInfo.PROTECTION_DANGEROUS)
        definePermission("test.SENSITIVE_DENIED", PermissionInfo.PROTECTION_DANGEROUS)
        definePermission("test.ORDINARY", PermissionInfo.PROTECTION_NORMAL)
        packages.installPackage(
            PackageInfo().apply {
                packageName = "org.example"
                versionName = "1.2"
                longVersionCode = 12
                applicationInfo = ApplicationInfo().apply {
                    packageName = "org.example"
                    nonLocalizedLabel = "Example"
                }
                requestedPermissions =
                    arrayOf("test.SENSITIVE", "test.SENSITIVE_DENIED", "test.ORDINARY", "test.UNDEFINED")
                requestedPermissionsFlags = intArrayOf(
                    PackageInfo.REQUESTED_PERMISSION_GRANTED,
                    0,
                    PackageInfo.REQUESTED_PERMISSION_GRANTED,
                    0,
                )
            },
        )

        val app = (AppsCollector(context).collect() as Reading.Available)
            .value.data.single { it.packageName == "org.example" }

        assertEquals("Example", app.label)
        assertEquals(Reading.Available("1.2"), app.versionName)
        assertEquals(12L, app.versionCode)
        assertFalse(app.isSystem)
        assertTrue(app.isEnabled)
        assertEquals(1, app.grantedSensitiveCount)
        assertEquals(
            listOf(
                AppPermission("test.SENSITIVE", isGranted = true, isSensitive = true),
                AppPermission("test.SENSITIVE_DENIED", isGranted = false, isSensitive = true),
                AppPermission("test.ORDINARY", isGranted = true, isSensitive = false),
                AppPermission("test.UNDEFINED", isGranted = false, isSensitive = false),
            ),
            app.permissions,
        )
    }

    @Test
    fun `an inventory that would be partial is refused`() = runTest {
        shadowOf(context).denyPermissions(Manifest.permission.QUERY_ALL_PACKAGES)
        assertEquals(
            Reading.Unavailable(
                UnavailableReason.RESTRICTED,
                Manifest.permission.QUERY_ALL_PACKAGES,
            ),
            AppsCollector(context).collect(),
        )
    }

    private fun definePermission(permission: String, level: Int) {
        packages.addPermissionInfo(
            @Suppress("DEPRECATION")
            PermissionInfo().apply {
                name = permission
                packageName = "android"
                protectionLevel = level
            },
        )
    }
}
