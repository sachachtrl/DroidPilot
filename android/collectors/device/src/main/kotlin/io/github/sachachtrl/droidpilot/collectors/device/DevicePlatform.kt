package io.github.sachachtrl.droidpilot.collectors.device

import android.app.ActivityManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Build
import android.os.storage.StorageManager

/** Raw Android values. Any member may throw; [DeviceCollector] handles failures. */
internal interface DevicePlatform {
    val manufacturer: String?
    val brand: String?
    val model: String?
    val codename: String?
    val androidVersion: String?
    val apiLevel: Int
    val securityPatch: String?
    val buildNumber: String?
    val buildFingerprint: String?
    val kernelVersion: String?
    val socManufacturer: String?
    val socModel: String?
    val supportedAbis: List<String>
    val processorCount: Int
    val storageTotalBytes: Long
    val storageFreeBytes: Long
    val memoryTotalBytes: Long
    val memoryAvailableBytes: Long
}

internal class AndroidDevicePlatform(private val context: Context) : DevicePlatform {
    override val manufacturer: String? get() = Build.MANUFACTURER
    override val brand: String? get() = Build.BRAND
    override val model: String? get() = Build.MODEL
    override val codename: String? get() = Build.DEVICE
    override val androidVersion: String? get() = Build.VERSION.RELEASE
    override val apiLevel get() = Build.VERSION.SDK_INT
    override val securityPatch: String? get() = Build.VERSION.SECURITY_PATCH
    override val buildNumber: String? get() = Build.DISPLAY
    override val buildFingerprint: String? get() = Build.FINGERPRINT
    override val kernelVersion: String? get() = System.getProperty("os.version")
    override val socManufacturer: String? get() = Build.SOC_MANUFACTURER
    override val socModel: String? get() = Build.SOC_MODEL
    override val supportedAbis get() = Build.SUPPORTED_ABIS.toList()
    override val processorCount get() = Runtime.getRuntime().availableProcessors()

    // The volume-wide queries of StorageStatsManager need no permission, unlike per-app ones.
    override val storageTotalBytes
        get() = storageStats().getTotalBytes(StorageManager.UUID_DEFAULT)
    override val storageFreeBytes
        get() = storageStats().getFreeBytes(StorageManager.UUID_DEFAULT)

    override val memoryTotalBytes get() = memoryInfo().totalMem
    override val memoryAvailableBytes get() = memoryInfo().availMem

    private fun storageStats() = context.getSystemService(StorageStatsManager::class.java)

    private fun memoryInfo() = ActivityManager.MemoryInfo().also {
        context.getSystemService(ActivityManager::class.java).getMemoryInfo(it)
    }
}
