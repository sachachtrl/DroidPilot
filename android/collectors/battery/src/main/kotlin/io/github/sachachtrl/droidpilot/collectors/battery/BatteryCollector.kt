package io.github.sachachtrl.droidpilot.collectors.battery

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import io.github.sachachtrl.droidpilot.core.Collector
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.Snapshot
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import io.github.sachachtrl.droidpilot.core.readingOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BatteryCollector(context: Context) : Collector<BatteryInfo> {
    private val context = context.applicationContext

    override val requiredPermissions = emptySet<String>()

    override fun checkAvailability(): Reading.Unavailable? = null

    override suspend fun collect(): Reading<Snapshot<BatteryInfo>> = withContext(Dispatchers.IO) {
        readingOf {
            // The battery broadcast is sticky: a null receiver returns the latest one immediately.
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?.let { Snapshot(read(it), System.currentTimeMillis()) }
        }
    }

    private fun read(battery: Intent): BatteryInfo {
        val manager = context.getSystemService(BatteryManager::class.java)
        return BatteryInfo(
            levelPercent = readingOf {
                val level = battery.int(BatteryManager.EXTRA_LEVEL)
                val scale = battery.int(BatteryManager.EXTRA_SCALE)?.takeIf { it > 0 }
                if (level != null && scale != null) level * 100 / scale else null
            },
            status = readingOf {
                when (battery.int(BatteryManager.EXTRA_STATUS)) {
                    BatteryManager.BATTERY_STATUS_CHARGING -> ChargeStatus.CHARGING
                    BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargeStatus.DISCHARGING
                    BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargeStatus.NOT_CHARGING
                    BatteryManager.BATTERY_STATUS_FULL -> ChargeStatus.FULL
                    else -> null
                }
            },
            powerSource = readingOf {
                when (battery.int(BatteryManager.EXTRA_PLUGGED)) {
                    0 -> PowerSource.BATTERY
                    BatteryManager.BATTERY_PLUGGED_AC -> PowerSource.AC
                    BatteryManager.BATTERY_PLUGGED_USB -> PowerSource.USB
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> PowerSource.WIRELESS
                    BatteryManager.BATTERY_PLUGGED_DOCK -> PowerSource.DOCK
                    else -> null
                }
            },
            health = readingOf {
                when (battery.int(BatteryManager.EXTRA_HEALTH)) {
                    BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealth.GOOD
                    BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealth.OVERHEAT
                    BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealth.DEAD
                    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealth.OVER_VOLTAGE
                    BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealth.FAILURE
                    BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealth.COLD
                    else -> null
                }
            },
            temperatureCelsius = readingOf {
                battery.int(BatteryManager.EXTRA_TEMPERATURE)?.let { it / 10.0 }
            },
            voltageMillivolts = readingOf {
                battery.int(BatteryManager.EXTRA_VOLTAGE)?.takeIf { it > 0 }
            },
            currentMicroamps = readingOf {
                manager.property(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            },
            remainingChargeMicroampHours = readingOf {
                manager.property(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)?.takeIf { it > 0 }
            },
            cycleCount = readingOf {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    throw UnsupportedOperationException()
                }
                battery.int(BatteryManager.EXTRA_CYCLE_COUNT)?.takeIf { it >= 0 }
            },
            technology = readingOf {
                battery.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.ifBlank { null }
            },
            consumptionPerApp = Reading.Unavailable(UnavailableReason.RESTRICTED),
        )
    }

    private fun Intent.int(name: String): Int? =
        if (hasExtra(name)) getIntExtra(name, 0) else null

    /** Android returns Int.MIN_VALUE for a property the hardware does not support. */
    private fun BatteryManager.property(id: Int): Int? =
        getIntProperty(id).takeIf { it != Int.MIN_VALUE }
}
