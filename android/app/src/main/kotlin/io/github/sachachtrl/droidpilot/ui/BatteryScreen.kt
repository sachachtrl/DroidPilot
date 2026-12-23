package io.github.sachachtrl.droidpilot.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sachachtrl.droidpilot.R
import io.github.sachachtrl.droidpilot.collectors.battery.BatteryHealth
import io.github.sachachtrl.droidpilot.collectors.battery.BatteryInfo
import io.github.sachachtrl.droidpilot.collectors.battery.ChargeStatus
import io.github.sachachtrl.droidpilot.collectors.battery.PowerSource
import io.github.sachachtrl.droidpilot.integrations.shizuku.AppBatteryUsage

@Composable
fun BatteryScreen(
    state: CollectorState<BatteryInfo>,
    onRefresh: () -> Unit,
    /** Null while extended access is not ready. */
    usage: CollectorState<List<AppBatteryUsage>>?,
    onRefreshUsage: () -> Unit,
    onOpenExtendedAccess: () -> Unit,
) {
    ScreenColumn(R.string.nav_battery) {
        CollectedContent(state, onRefresh) { info ->
            Section(R.string.section_charge) {
                ReadingRow(R.string.level, info.levelPercent) { stringResource(R.string.percent, it) }
                ReadingRow(R.string.status, info.status) { stringResource(it.label) }
                ReadingRow(R.string.power_source, info.powerSource) { stringResource(it.label) }
                ReadingRow(R.string.remaining_charge, info.remainingChargeMicroampHours) {
                    stringResource(R.string.milliamp_hours, it / 1000)
                }
            }
            Section(R.string.section_measurements) {
                ReadingRow(R.string.temperature, info.temperatureCelsius) {
                    stringResource(R.string.celsius, it)
                }
                ReadingRow(R.string.voltage, info.voltageMillivolts) {
                    stringResource(R.string.volts, it / 1000.0)
                }
                ReadingRow(R.string.current, info.currentMicroamps) {
                    stringResource(R.string.milliamps, it / 1000)
                }
            }
            Section(R.string.section_wear) {
                ReadingRow(R.string.health, info.health) { stringResource(it.label) }
                ReadingRow(R.string.cycle_count, info.cycleCount)
                ReadingRow(R.string.technology, info.technology)
            }
        }
        Section(R.string.consumption_per_app) {
            if (usage == null) {
                ExtendedAccessNeeded(onOpenExtendedAccess)
            } else {
                Text(stringResource(R.string.consumption_explanation))
                CollectedContent(usage, onRefreshUsage) { apps ->
                    if (apps.isEmpty()) Text(stringResource(R.string.none))
                    apps.forEach { UsageRow(it) }
                }
            }
        }
    }
}

@Composable
private fun UsageRow(usage: AppBatteryUsage) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(usage.name, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
        Text(stringResource(R.string.milliamp_hours_precise, usage.milliampHours))
    }
}

@get:StringRes
val ChargeStatus.label: Int
    get() = when (this) {
        ChargeStatus.CHARGING -> R.string.status_charging
        ChargeStatus.DISCHARGING -> R.string.status_discharging
        ChargeStatus.NOT_CHARGING -> R.string.status_not_charging
        ChargeStatus.FULL -> R.string.status_full
    }

@get:StringRes
private val PowerSource.label: Int
    get() = when (this) {
        PowerSource.BATTERY -> R.string.source_battery
        PowerSource.AC -> R.string.source_ac
        PowerSource.USB -> R.string.source_usb
        PowerSource.WIRELESS -> R.string.source_wireless
        PowerSource.DOCK -> R.string.source_dock
    }

@get:StringRes
private val BatteryHealth.label: Int
    get() = when (this) {
        BatteryHealth.GOOD -> R.string.health_good
        BatteryHealth.OVERHEAT -> R.string.health_overheat
        BatteryHealth.DEAD -> R.string.health_dead
        BatteryHealth.OVER_VOLTAGE -> R.string.health_over_voltage
        BatteryHealth.FAILURE -> R.string.health_failure
        BatteryHealth.COLD -> R.string.health_cold
    }
