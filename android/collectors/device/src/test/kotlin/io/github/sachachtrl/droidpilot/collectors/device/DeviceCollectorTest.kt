package io.github.sachachtrl.droidpilot.collectors.device

import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceCollectorTest {
    @Test
    fun `reports platform values with their collection time`() = runTest {
        val snapshot = collect(FakePlatform())

        assertEquals(1234L, snapshot.collectedAtMillis)
        assertEquals(Reading.Available("Pixel 9"), snapshot.data.model)
        assertEquals(Reading.Available(36), snapshot.data.apiLevel)
        assertEquals(Reading.Available(100L), snapshot.data.storageTotalBytes)
    }

    @Test
    fun `placeholder values are not presented as facts`() = runTest {
        val info = collect(
            FakePlatform(model = "unknown", securityPatch = "", abis = emptyList(), memoryTotal = 0),
        ).data
        val notReported = Reading.Unavailable(UnavailableReason.NOT_REPORTED)

        assertEquals(notReported, info.model)
        assertEquals(notReported, info.securityPatch)
        assertEquals(notReported, info.supportedAbis)
        assertEquals(notReported, info.memoryTotalBytes)
    }

    @Test
    fun `one failing API does not hide the other values`() = runTest {
        val info = collect(FakePlatform(storage = { throw SecurityException("denied") })).data

        assertEquals(
            Reading.Unavailable(UnavailableReason.RESTRICTED, "denied"),
            info.storageTotalBytes,
        )
        assertEquals(Reading.Available("Pixel 9"), info.model)
    }

    @Test
    fun `full storage is a valid observation`() = runTest {
        assertEquals(Reading.Available(0L), collect(FakePlatform()).data.storageFreeBytes)
    }

    private suspend fun TestScope.collect(platform: DevicePlatform) =
        (DeviceCollector(platform, StandardTestDispatcher(testScheduler)) { 1234L }
            .collect() as Reading.Available).value
}

private class FakePlatform(
    override val model: String? = "Pixel 9",
    override val securityPatch: String? = "2026-12-05",
    abis: List<String> = listOf("arm64-v8a"),
    memoryTotal: Long = 50,
    private val storage: () -> Long = { 100 },
) : DevicePlatform {
    override val manufacturer = "Google"
    override val brand = "google"
    override val codename = "tokay"
    override val androidVersion = "16"
    override val apiLevel = 36
    override val buildNumber = "TEST.1"
    override val buildFingerprint = "google/tokay/test"
    override val kernelVersion = "6.6"
    override val socManufacturer = "Google"
    override val socModel = "Tensor G4"
    override val supportedAbis = abis
    override val processorCount = 8
    override val storageTotalBytes get() = storage()
    override val storageFreeBytes = 0L
    override val memoryTotalBytes = memoryTotal
    override val memoryAvailableBytes = 25L
}
