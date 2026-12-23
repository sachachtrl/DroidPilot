package io.github.sachachtrl.droidpilot.report

import io.github.sachachtrl.droidpilot.collectors.apps.AppInfo
import io.github.sachachtrl.droidpilot.collectors.apps.AppPermission
import io.github.sachachtrl.droidpilot.collectors.battery.BatteryInfo
import io.github.sachachtrl.droidpilot.collectors.device.DeviceInfo
import io.github.sachachtrl.droidpilot.collectors.network.NetworkInfo
import io.github.sachachtrl.droidpilot.collectors.security.SecurityInfo
import io.github.sachachtrl.droidpilot.core.Collector
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.integrations.shizuku.AppBatteryUsage
import io.github.sachachtrl.droidpilot.integrations.shizuku.Crash
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** What the user can choose to put in a report. */
enum class ReportPart {
    DEVICE,
    SECURITY,
    APPS,
    BATTERY,
    NETWORK,

    /** IP addresses and DNS servers. Has no effect without [NETWORK]. */
    NETWORK_ADDRESSES,
    BATTERY_USAGE,
    CRASHES,
}

data class Report(val fileName: String, val json: String)

/**
 * Collects fresh data and writes it as JSON. Every field is listed explicitly, so new collector
 * fields are never shared by accident. The format is mirrored by mcp-server/src/report.ts.
 */
class ReportExporter(
    private val appVersion: String,
    private val device: Collector<DeviceInfo>,
    private val security: Collector<SecurityInfo>,
    private val apps: Collector<List<AppInfo>>,
    private val battery: Collector<BatteryInfo>,
    private val network: Collector<NetworkInfo>,
    private val batteryUsage: Collector<List<AppBatteryUsage>>,
    private val crashes: Collector<List<Crash>>,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun export(parts: Set<ReportPart>): Report = withContext(Dispatchers.Default) {
        val addresses = ReportPart.NETWORK_ADDRESSES in parts
        val sections = JSONObject()
            .put("device", section(ReportPart.DEVICE in parts, device, ::deviceJson))
            .put("security", section(ReportPart.SECURITY in parts, security, ::securityJson))
            .put("apps", section(ReportPart.APPS in parts, apps) { list -> array(list, ::appJson) })
            .put("battery", section(ReportPart.BATTERY in parts, battery, ::batteryJson))
            .put("network", section(ReportPart.NETWORK in parts, network) { networkJson(it, addresses) })
            .put(
                "batteryUsage",
                section(ReportPart.BATTERY_USAGE in parts, batteryUsage) { array(it, ::usageJson) },
            )
            .put("crashes", section(ReportPart.CRASHES in parts, crashes) { array(it, ::crashJson) })
        val now = Instant.ofEpochMilli(clock()).truncatedTo(ChronoUnit.SECONDS)
        val json = JSONObject()
            .put("format", "droidpilot-report")
            .put("formatVersion", 1)
            .put("appVersion", appVersion)
            .put("exportedAt", now.toString())
            .put("sections", sections)
        Report("droidpilot-report-${FILE_TIME.format(now)}.json", json.toString(2))
    }

    /** Parts left out by the user are not even collected. */
    private suspend fun <T> section(
        included: Boolean,
        collector: Collector<T>,
        write: (T) -> Any,
    ): JSONObject {
        if (!included) {
            return collector.checkAvailability()?.let(::unavailableJson) ?: excluded()
        }
        return when (val result = collector.collect()) {
            is Reading.Unavailable -> unavailableJson(result)
            is Reading.Available -> JSONObject()
                .put("collectedAt", time(result.value.collectedAtMillis))
                .put("data", write(result.value.data))
        }
    }

    private companion object {
        /** Sorts by time, which the MCP server relies on to find the newest report. */
        val FILE_TIME: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC)
    }
}

private fun deviceJson(info: DeviceInfo) = JSONObject()
    .put("manufacturer", value(info.manufacturer))
    .put("brand", value(info.brand))
    .put("model", value(info.model))
    .put("codename", value(info.codename))
    .put("androidVersion", value(info.androidVersion))
    .put("apiLevel", value(info.apiLevel))
    .put("securityPatch", value(info.securityPatch))
    .put("buildNumber", value(info.buildNumber))
    .put("buildFingerprint", value(info.buildFingerprint))
    .put("kernelVersion", value(info.kernelVersion))
    .put("socManufacturer", value(info.socManufacturer))
    .put("socModel", value(info.socModel))
    .put("supportedAbis", value(info.supportedAbis) { JSONArray(it) })
    .put("processorCount", value(info.processorCount))
    .put("storageTotalBytes", value(info.storageTotalBytes))
    .put("storageFreeBytes", value(info.storageFreeBytes))
    .put("memoryTotalBytes", value(info.memoryTotalBytes))
    .put("memoryAvailableBytes", value(info.memoryAvailableBytes))

private fun securityJson(info: SecurityInfo) = JSONObject()
    .put("developerOptions", value(info.developerOptions))
    .put("usbDebugging", value(info.usbDebugging))
    .put("screenLock", value(info.screenLock))
    .put("storageEncrypted", value(info.storageEncrypted))

private fun appJson(app: AppInfo): JSONObject {
    fun names(sensitive: Boolean, granted: Boolean) = JSONArray(
        app.permissions
            .filter { it.isSensitive == sensitive && it.isGranted == granted }
            .map(AppPermission::name),
    )
    return JSONObject()
        .put("packageName", app.packageName)
        .put("label", app.label)
        .put("versionName", value(app.versionName))
        .put("versionCode", app.versionCode)
        .put("targetSdk", app.targetSdk)
        .put("isSystem", app.isSystem)
        .put("isEnabled", app.isEnabled)
        .put("installedBy", value(app.installedBy))
        .put("firstInstalledAt", time(app.firstInstalledMillis))
        .put("lastUpdatedAt", time(app.lastUpdatedMillis))
        .put(
            "permissions",
            JSONObject()
                .put("sensitiveGranted", names(sensitive = true, granted = true))
                .put("sensitiveNotGranted", names(sensitive = true, granted = false))
                .put("otherGranted", names(sensitive = false, granted = true))
                .put("otherNotGranted", names(sensitive = false, granted = false)),
        )
}

private fun batteryJson(info: BatteryInfo) = JSONObject()
    .put("levelPercent", value(info.levelPercent))
    .put("status", value(info.status, ::name))
    .put("powerSource", value(info.powerSource, ::name))
    .put("health", value(info.health, ::name))
    .put("temperatureCelsius", value(info.temperatureCelsius))
    .put("voltageMillivolts", value(info.voltageMillivolts))
    .put("currentMicroamps", value(info.currentMicroamps))
    .put("remainingChargeMicroampHours", value(info.remainingChargeMicroampHours))
    .put("cycleCount", value(info.cycleCount))
    .put("technology", value(info.technology))

private fun networkJson(info: NetworkInfo, addresses: Boolean): JSONObject {
    val active = info.active ?: return JSONObject().put("connected", false)
    fun private(json: Any) = if (addresses) json else excluded()
    return JSONObject()
        .put("connected", true)
        .put("transports", value(active.transports) { set -> JSONArray(set.map(::name)) })
        .put("internetValidated", value(active.internetValidated))
        .put("captivePortal", value(active.captivePortal))
        .put("metered", value(active.metered))
        .put("signalStrengthDbm", value(active.signalStrengthDbm))
        .put("mtu", value(active.mtu))
        .put("privateDnsActive", value(active.privateDns) { it.active })
        .put("interfaceName", private(value(active.interfaceName)))
        .put("addresses", private(value(active.addresses) { JSONArray(it) }))
        .put("gateways", private(value(active.gateways) { JSONArray(it) }))
        .put("dnsServers", private(value(active.dnsServers) { JSONArray(it) }))
        .put(
            "privateDnsServerName",
            private(value(active.privateDns) { it.serverName ?: unavailable("not_reported") }),
        )
}

private fun usageJson(usage: AppBatteryUsage) = JSONObject()
    .put("name", usage.name)
    .put("uid", usage.uid)
    .put("milliampHours", usage.milliampHours)

private fun crashJson(crash: Crash) = JSONObject()
    .put("time", time(crash.timeMillis))
    .put("process", crash.process ?: unavailable("not_reported"))
    .put("kind", name(crash.kind))
    .put("summary", crash.summary)

private fun <T : Any> value(reading: Reading<T>, write: (T) -> Any = { it }): Any = when (reading) {
    is Reading.Available -> write(reading.value)
    is Reading.Unavailable -> unavailableJson(reading)
}

private fun unavailableJson(reading: Reading.Unavailable) =
    unavailable(name(reading.reason)).putOpt("detail", reading.detail)

private fun excluded() = unavailable("excluded_by_user")

private fun unavailable(reason: String) = JSONObject().put("unavailable", reason)

private fun <T> array(items: List<T>, write: (T) -> JSONObject) = JSONArray(items.map(write))

private fun name(value: Enum<*>): String = value.name.lowercase()

private fun time(millis: Long): String = Instant.ofEpochMilli(millis).toString()
