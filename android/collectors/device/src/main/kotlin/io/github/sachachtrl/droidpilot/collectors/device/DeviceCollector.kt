package io.github.sachachtrl.droidpilot.collectors.device

import android.content.Context
import android.os.Build
import io.github.sachachtrl.droidpilot.core.Collector
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.Snapshot
import io.github.sachachtrl.droidpilot.core.readingOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DeviceCollector internal constructor(
    private val platform: DevicePlatform,
    private val dispatcher: CoroutineDispatcher,
    private val clock: () -> Long,
) : Collector<DeviceInfo> {

    constructor(context: Context) : this(
        platform = AndroidDevicePlatform(context.applicationContext),
        dispatcher = Dispatchers.IO,
        clock = System::currentTimeMillis,
    )

    override val requiredPermissions = emptySet<String>()

    /** Every API used here exists since the minimum supported Android version. */
    override fun checkAvailability(): Reading.Unavailable? = null

    override suspend fun collect(): Reading<Snapshot<DeviceInfo>> = withContext(dispatcher) {
        checkAvailability() ?: Reading.Available(Snapshot(readDevice(), clock()))
    }

    private fun readDevice() = DeviceInfo(
        manufacturer = text { platform.manufacturer },
        brand = text { platform.brand },
        model = text { platform.model },
        codename = text { platform.codename },
        androidVersion = text { platform.androidVersion },
        apiLevel = readingOf { platform.apiLevel },
        securityPatch = text { platform.securityPatch },
        buildNumber = text { platform.buildNumber },
        buildFingerprint = text { platform.buildFingerprint },
        kernelVersion = text { platform.kernelVersion },
        socManufacturer = text { platform.socManufacturer },
        socModel = text { platform.socModel },
        supportedAbis = readingOf { platform.supportedAbis.ifEmpty { null } },
        processorCount = readingOf { platform.processorCount },
        storageTotalBytes = size { platform.storageTotalBytes },
        storageFreeBytes = readingOf { platform.storageFreeBytes },
        memoryTotalBytes = size { platform.memoryTotalBytes },
        memoryAvailableBytes = readingOf { platform.memoryAvailableBytes },
    )

    /** Android uses the literal "unknown" when a build property is missing. */
    private inline fun text(read: () -> String?): Reading<String> =
        readingOf { read()?.takeUnless { it.isBlank() || it == Build.UNKNOWN } }

    /** A total of zero means the platform had nothing to report. */
    private inline fun size(read: () -> Long): Reading<Long> =
        readingOf { read().takeIf { it > 0 } }
}
