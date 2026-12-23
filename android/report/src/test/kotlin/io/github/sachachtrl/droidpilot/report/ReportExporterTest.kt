package io.github.sachachtrl.droidpilot.report

import io.github.sachachtrl.droidpilot.collectors.apps.AppInfo
import io.github.sachachtrl.droidpilot.collectors.apps.AppPermission
import io.github.sachachtrl.droidpilot.collectors.battery.BatteryHealth
import io.github.sachachtrl.droidpilot.collectors.battery.BatteryInfo
import io.github.sachachtrl.droidpilot.collectors.battery.ChargeStatus
import io.github.sachachtrl.droidpilot.collectors.battery.PowerSource
import io.github.sachachtrl.droidpilot.collectors.device.DeviceInfo
import io.github.sachachtrl.droidpilot.collectors.network.ActiveNetwork
import io.github.sachachtrl.droidpilot.collectors.network.NetworkInfo
import io.github.sachachtrl.droidpilot.collectors.network.PrivateDns
import io.github.sachachtrl.droidpilot.collectors.network.Transport
import io.github.sachachtrl.droidpilot.collectors.security.SecurityInfo
import io.github.sachachtrl.droidpilot.core.Collector
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.Reading.Available
import io.github.sachachtrl.droidpilot.core.Snapshot
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import io.github.sachachtrl.droidpilot.integrations.shizuku.AppBatteryUsage
import io.github.sachachtrl.droidpilot.integrations.shizuku.Crash
import io.github.sachachtrl.droidpilot.integrations.shizuku.CrashKind
import java.io.File
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReportExporterTest {
    private val collected = mutableListOf<String>()

    /** The MCP server is tested with the same file, so both sides agree on the format. */
    @Test
    fun `matches the report read by the MCP server`() = runTest {
        val report = exporter().export(ReportPart.entries.toSet() - ReportPart.NETWORK_ADDRESSES - ReportPart.CRASHES)
        val expected = File("../../tests/fixtures/${report.fileName}").readText()

        assertEquals(JSONObject(expected).toString(2), JSONObject(report.json).toString(2))
    }

    @Test
    fun `parts left out are neither collected nor written`() = runTest {
        val report = exporter().export(setOf(ReportPart.BATTERY))

        assertEquals(listOf("battery"), collected)
        val sections = JSONObject(report.json).getJSONObject("sections")
        assertEquals("excluded_by_user", sections.getJSONObject("apps").getString("unavailable"))
        assertFalse(report.json.contains("org.example.maps"))
    }

    @Test
    fun `addresses are written only on request`() = runTest {
        val without = exporter().export(ReportPart.entries.toSet() - ReportPart.NETWORK_ADDRESSES).json
        val with = exporter().export(ReportPart.entries.toSet()).json

        listOf("192.0.2.10/24", "192.0.2.1", "dns.example", "wlan0").forEach {
            // JSON may escape the slash, so only the part before it is compared.
            val text = it.substringBefore('/')
            assertFalse(text, without.contains(text))
            assertEquals(text, true, with.contains(text))
        }
    }

    @Test
    fun `a restricted part stays restricted when it is left out`() = runTest {
        val restricted = Reading.Unavailable(UnavailableReason.RESTRICTED)
        val json = exporter(crashes = FakeCollector("crashes", emptyList(), restricted)).export(emptySet()).json

        assertEquals(
            "restricted",
            JSONObject(json).getJSONObject("sections").getJSONObject("crashes").getString("unavailable"),
        )
    }

    private fun exporter(
        crashes: Collector<List<Crash>> = FakeCollector(
            "crashes",
            listOf(Crash(0, null, CrashKind.JAVA, "java.lang.Error")),
        ),
    ) = ReportExporter(
        appVersion = "1.2.3",
        device = FakeCollector("device", DEVICE),
        security = FakeCollector("security", SECURITY),
        apps = FakeCollector("apps", APPS),
        battery = FakeCollector("battery", BATTERY),
        network = FakeCollector("network", NETWORK),
        batteryUsage = FakeCollector("usage", listOf(AppBatteryUsage(10162, "Maps", 1.5))),
        crashes = crashes,
        clock = { millis("2026-12-23T08:00:00.123Z") },
    )

    private inner class FakeCollector<T>(
        private val name: String,
        private val data: T,
        private val unavailable: Reading.Unavailable? = null,
    ) : Collector<T> {
        override val requiredPermissions = emptySet<String>()

        override fun checkAvailability() = unavailable

        override suspend fun collect(): Reading<Snapshot<T>> {
            collected += name
            return unavailable ?: Available(Snapshot(data, millis("2026-12-23T07:59:58Z")))
        }
    }
}

private fun millis(time: String) = Instant.parse(time).toEpochMilli()

private val NOT_REPORTED = Reading.Unavailable(UnavailableReason.NOT_REPORTED)

private val DEVICE = DeviceInfo(
    manufacturer = Available("Google"),
    brand = Available("google"),
    model = Available("Pixel Test"),
    codename = Available("test"),
    androidVersion = Available("17"),
    apiLevel = Available(37),
    securityPatch = Available("2026-12-05"),
    buildNumber = Available("TEST.1"),
    buildFingerprint = Available("google/test"),
    kernelVersion = NOT_REPORTED,
    socManufacturer = Available("Google"),
    socModel = Available("Tensor"),
    supportedAbis = Available(listOf("arm64-v8a")),
    processorCount = Available(8),
    storageTotalBytes = Reading.Unavailable(UnavailableReason.ERROR, "disk"),
    storageFreeBytes = Available(50),
    memoryTotalBytes = Available(100),
    memoryAvailableBytes = Available(25),
)

private val SECURITY = SecurityInfo(
    developerOptions = Available(true),
    usbDebugging = Available(true),
    screenLock = Available(false),
    storageEncrypted = NOT_REPORTED,
)

private val APPS = listOf(
    AppInfo(
        packageName = "org.example.maps",
        label = "Maps",
        versionName = Available("1.2"),
        versionCode = 12,
        targetSdk = 37,
        isSystem = false,
        isEnabled = true,
        installedBy = NOT_REPORTED,
        firstInstalledMillis = millis("2026-12-01T00:00:00Z"),
        lastUpdatedMillis = millis("2026-12-02T00:00:00Z"),
        permissions = listOf(
            AppPermission("android.permission.ACCESS_FINE_LOCATION", isGranted = true, isSensitive = true),
            AppPermission("android.permission.CAMERA", isGranted = false, isSensitive = true),
            AppPermission("android.permission.INTERNET", isGranted = true, isSensitive = false),
        ),
    ),
    AppInfo(
        packageName = "com.android.settings",
        label = "Settings",
        versionName = Available("17"),
        versionCode = 37,
        targetSdk = 37,
        isSystem = true,
        isEnabled = true,
        installedBy = NOT_REPORTED,
        firstInstalledMillis = millis("2009-01-01T00:00:00Z"),
        lastUpdatedMillis = millis("2009-01-01T00:00:00Z"),
        permissions = emptyList(),
    ),
)

private val BATTERY = BatteryInfo(
    levelPercent = Available(20),
    status = Available(ChargeStatus.CHARGING),
    powerSource = Available(PowerSource.USB),
    health = Available(BatteryHealth.GOOD),
    temperatureCelsius = Available(25.3),
    voltageMillivolts = Available(3930),
    currentMicroamps = Available(513_000),
    remainingChargeMicroampHours = Available(1_087_000),
    cycleCount = Reading.Unavailable(UnavailableReason.UNSUPPORTED),
    technology = Available("Li-ion"),
)

private val NETWORK = NetworkInfo(
    ActiveNetwork(
        transports = Available(setOf(Transport.WIFI, Transport.VPN)),
        internetValidated = Available(true),
        captivePortal = Available(false),
        metered = Available(false),
        signalStrengthDbm = Available(-33),
        interfaceName = Available("wlan0"),
        addresses = Available(listOf("192.0.2.10/24")),
        gateways = Available(listOf("192.0.2.1")),
        dnsServers = Available(listOf("192.0.2.1")),
        privateDns = Available(PrivateDns(true, "dns.example")),
        mtu = NOT_REPORTED,
    ),
)
