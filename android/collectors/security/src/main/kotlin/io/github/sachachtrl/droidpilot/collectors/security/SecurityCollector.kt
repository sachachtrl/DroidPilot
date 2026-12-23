package io.github.sachachtrl.droidpilot.collectors.security

import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import io.github.sachachtrl.droidpilot.core.Collector
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.Snapshot
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import io.github.sachachtrl.droidpilot.core.readingOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SecurityCollector(
    context: Context,
    private val sdk: Int = Build.VERSION.SDK_INT,
) : Collector<SecurityInfo> {
    private val context = context.applicationContext

    override val requiredPermissions = emptySet<String>()

    override fun checkAvailability(): Reading.Unavailable? = null

    override suspend fun collect(): Reading<Snapshot<SecurityInfo>> = withContext(Dispatchers.IO) {
        readingOf {
            Snapshot(
                SecurityInfo(
                    developerOptions = setting(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED),
                    usbDebugging = setting(Settings.Global.ADB_ENABLED),
                    screenLock = readingOf {
                        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure
                    },
                    storageEncrypted = readingOf {
                        when (
                            context.getSystemService(DevicePolicyManager::class.java)
                                ?.storageEncryptionStatus
                        ) {
                            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE,
                            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_DEFAULT_KEY,
                            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER,
                            -> true
                            DevicePolicyManager.ENCRYPTION_STATUS_INACTIVE,
                            DevicePolicyManager.ENCRYPTION_STATUS_UNSUPPORTED,
                            -> false
                            else -> null
                        }
                    },
                ),
                System.currentTimeMillis(),
            )
        }
    }

    /**
     * A setting that was never written is not reported, rather than assumed to be off.
     * Since Android 17, apps read "0" for debugging settings even when they are on.
     */
    private fun setting(name: String): Reading<Boolean> {
        val value = readingOf {
            when (Settings.Global.getString(context.contentResolver, name)) {
                "0" -> false
                "1" -> true
                else -> null
            }
        }
        return if (value == Reading.Available(false) && sdk >= ANDROID_17) {
            Reading.Unavailable(UnavailableReason.RESTRICTED)
        } else {
            value
        }
    }

    private companion object {
        const val ANDROID_17 = 37
    }
}
