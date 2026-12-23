package io.github.sachachtrl.droidpilot.integrations.shizuku

import android.content.Context
import io.github.sachachtrl.droidpilot.core.Collector
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.Snapshot
import io.github.sachachtrl.droidpilot.core.readingOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppBatteryUsage(
    val uid: Int,
    /** App name, or the shared system identity when no single app matches. */
    val name: String,
    /** Android's own estimate since the last full charge. */
    val milliampHours: Double,
)

/** Highest consumption first. Entries below [MINIMUM_MILLIAMP_HOURS] are left out. */
class AppBatteryUsageCollector(
    context: Context,
    private val shizuku: ShizukuAccess,
) : Collector<List<AppBatteryUsage>> {
    private val packages = context.applicationContext.packageManager

    override val requiredPermissions = emptySet<String>()

    override fun checkAvailability() = shizuku.unavailability()

    override suspend fun collect(): Reading<Snapshot<List<AppBatteryUsage>>> =
        withContext(Dispatchers.IO) {
            checkAvailability() ?: readingOf {
                val usage = parseBatteryUsage(shizuku.read { it.readBatteryUsage() })
                    .filterValues { it >= MINIMUM_MILLIAMP_HOURS }
                    .map { (uid, amount) -> AppBatteryUsage(uid, nameOf(uid), amount) }
                    .sortedByDescending { it.milliampHours }
                Snapshot(usage, System.currentTimeMillis())
            }
        }

    private fun nameOf(uid: Int): String {
        val app = packages.getPackagesForUid(uid)?.singleOrNull()
            ?: return packages.getNameForUid(uid)?.substringBefore(':') ?: "UID $uid"
        return packages.getApplicationLabel(packages.getApplicationInfo(app, 0)).toString()
    }

    companion object {
        const val MINIMUM_MILLIAMP_HOURS = 0.01
    }
}

class CrashCollector(private val shizuku: ShizukuAccess) : Collector<List<Crash>> {
    override val requiredPermissions = emptySet<String>()

    override fun checkAvailability() = shizuku.unavailability()

    override suspend fun collect(): Reading<Snapshot<List<Crash>>> = withContext(Dispatchers.IO) {
        checkAvailability() ?: readingOf {
            Snapshot(parseCrashes(shizuku.read { it.readCrashLog() }), System.currentTimeMillis())
        }
    }
}
