package io.github.sachachtrl.droidpilot.collectors.battery

import io.github.sachachtrl.droidpilot.core.Reading

data class BatteryInfo(
    val levelPercent: Reading<Int>,
    val status: Reading<ChargeStatus>,
    val powerSource: Reading<PowerSource>,
    val health: Reading<BatteryHealth>,
    val temperatureCelsius: Reading<Double>,
    val voltageMillivolts: Reading<Int>,
    /** Instantaneous current. Positive when charging, but some devices invert the sign. */
    val currentMicroamps: Reading<Int>,
    val remainingChargeMicroampHours: Reading<Int>,
    val cycleCount: Reading<Int>,
    val technology: Reading<String>,
    /** Always restricted: Android reserves these statistics for system apps. */
    val consumptionPerApp: Reading<Nothing>,
)

enum class ChargeStatus { CHARGING, DISCHARGING, NOT_CHARGING, FULL }

enum class PowerSource { BATTERY, AC, USB, WIRELESS, DOCK }

enum class BatteryHealth { GOOD, OVERHEAT, DEAD, OVER_VOLTAGE, FAILURE, COLD }
