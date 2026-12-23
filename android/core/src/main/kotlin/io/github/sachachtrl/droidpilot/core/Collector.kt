package io.github.sachachtrl.droidpilot.core

/** Collects one category of device information. Implementations must be read-only. */
interface Collector<out T> {
    /** Android permissions this collector needs. Empty when none are required. */
    val requiredPermissions: Set<String>

    /** Returns why the collector cannot run on this device, or null when it can. */
    fun checkAvailability(): Reading.Unavailable?

    /** Safe to call from the main thread. Individual missing values are reported inside [T]. */
    suspend fun collect(): Reading<Snapshot<T>>
}

data class Snapshot<out T>(
    val data: T,
    val collectedAtMillis: Long,
)
