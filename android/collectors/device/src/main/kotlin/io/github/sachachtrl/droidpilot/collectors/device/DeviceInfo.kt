package io.github.sachachtrl.droidpilot.collectors.device

import io.github.sachachtrl.droidpilot.core.Reading

data class DeviceInfo(
    val manufacturer: Reading<String>,
    val brand: Reading<String>,
    val model: Reading<String>,
    val codename: Reading<String>,
    val androidVersion: Reading<String>,
    val apiLevel: Reading<Int>,
    /** As declared by the operating system, normally YYYY-MM-DD. */
    val securityPatch: Reading<String>,
    val buildNumber: Reading<String>,
    val buildFingerprint: Reading<String>,
    val kernelVersion: Reading<String>,
    val socManufacturer: Reading<String>,
    val socModel: Reading<String>,
    val supportedAbis: Reading<List<String>>,
    val processorCount: Reading<Int>,
    val storageTotalBytes: Reading<Long>,
    val storageFreeBytes: Reading<Long>,
    /** Memory visible to the kernel, which is lower than the advertised amount. */
    val memoryTotalBytes: Reading<Long>,
    val memoryAvailableBytes: Reading<Long>,
)
