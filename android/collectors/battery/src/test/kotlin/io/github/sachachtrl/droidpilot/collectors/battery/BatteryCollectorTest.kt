package io.github.sachachtrl.droidpilot.collectors.battery

import android.content.Intent
import android.os.BatteryManager
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@Suppress("DEPRECATION") // Sticky broadcasts are how Android itself publishes battery state.
class BatteryCollectorTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `converts the battery broadcast`() = runTest {
        val info = collect(
            Intent(Intent.ACTION_BATTERY_CHANGED)
                .putExtra(BatteryManager.EXTRA_LEVEL, 40)
                .putExtra(BatteryManager.EXTRA_SCALE, 200)
                .putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
                .putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_USB)
                .putExtra(BatteryManager.EXTRA_TEMPERATURE, 253)
                .putExtra(BatteryManager.EXTRA_CYCLE_COUNT, 0),
        )

        assertEquals(Reading.Available(20), info.levelPercent)
        assertEquals(Reading.Available(ChargeStatus.CHARGING), info.status)
        assertEquals(Reading.Available(PowerSource.USB), info.powerSource)
        assertEquals(Reading.Available(25.3), info.temperatureCelsius)
        assertEquals(Reading.Available(0), info.cycleCount)
    }

    @Test
    fun `missing and unknown values are not reported`() = runTest {
        val info = collect(
            Intent(Intent.ACTION_BATTERY_CHANGED)
                .putExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN),
        )
        val notReported = Reading.Unavailable(UnavailableReason.NOT_REPORTED)

        assertEquals(notReported, info.levelPercent)
        assertEquals(notReported, info.health)
        assertEquals(notReported, info.temperatureCelsius)
    }

    @Test
    @Config(sdk = [31])
    fun `cycle count is unsupported before Android 14`() = runTest {
        assertEquals(
            Reading.Unavailable(UnavailableReason.UNSUPPORTED),
            collect(Intent(Intent.ACTION_BATTERY_CHANGED)).cycleCount,
        )
    }

    private suspend fun collect(broadcast: Intent): BatteryInfo {
        context.sendStickyBroadcast(broadcast)
        return (BatteryCollector(context).collect() as Reading.Available).value.data
    }
}
