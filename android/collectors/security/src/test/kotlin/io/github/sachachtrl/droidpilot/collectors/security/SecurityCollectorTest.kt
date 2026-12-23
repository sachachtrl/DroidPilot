package io.github.sachachtrl.droidpilot.collectors.security

import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.provider.Settings
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 36])
class SecurityCollectorTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `reads the security settings`() = runTest {
        Settings.Global.putInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 1)
        Settings.Global.putInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0)
        shadowOf(context.getSystemService(KeyguardManager::class.java)).setIsDeviceSecure(true)
        shadowOf(context.getSystemService(DevicePolicyManager::class.java))
            .setStorageEncryptionStatus(DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER)

        assertEquals(
            SecurityInfo(
                developerOptions = Reading.Available(true),
                usbDebugging = Reading.Available(false),
                screenLock = Reading.Available(true),
                storageEncrypted = Reading.Available(true),
            ),
            collect(),
        )
    }

    @Test
    fun `a setting that was never written is not assumed to be off`() = runTest {
        Settings.Global.putString(context.contentResolver, Settings.Global.ADB_ENABLED, null)

        assertEquals(Reading.Unavailable(UnavailableReason.NOT_REPORTED), collect().usbDebugging)
    }

    @Test
    fun `since Android 17 a disabled setting is unknown`() = runTest {
        Settings.Global.putInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 1)
        Settings.Global.putInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0)
        val info = collect(sdk = 37)

        assertEquals(Reading.Available(true), info.developerOptions)
        assertEquals(Reading.Unavailable(UnavailableReason.RESTRICTED), info.usbDebugging)
    }

    private suspend fun collect(sdk: Int = 36): SecurityInfo =
        (SecurityCollector(context, sdk).collect() as Reading.Available).value.data
}
