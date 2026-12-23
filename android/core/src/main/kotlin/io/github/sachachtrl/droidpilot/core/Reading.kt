package io.github.sachachtrl.droidpilot.core

import kotlin.coroutines.cancellation.CancellationException

/** A single observed fact, or an explicit statement that it could not be observed. */
sealed interface Reading<out T> {
    data class Available<out T>(val value: T) : Reading<T>

    data class Unavailable(
        val reason: UnavailableReason,
        val detail: String? = null,
    ) : Reading<Nothing>
}

enum class UnavailableReason {
    /** The API answered, but the device supplied no meaningful value. */
    NOT_REPORTED,

    /** The API does not exist on this Android version. */
    UNSUPPORTED,

    /** Android denied access to the information. */
    RESTRICTED,

    /** The API failed unexpectedly. */
    ERROR,
}

/**
 * Runs [block] and turns every outcome into a [Reading]: null means not reported, and
 * exceptions are reported instead of being swallowed.
 */
inline fun <T : Any> readingOf(block: () -> T?): Reading<T> =
    try {
        block()?.let { Reading.Available(it) }
            ?: Reading.Unavailable(UnavailableReason.NOT_REPORTED)
    } catch (e: CancellationException) {
        throw e
    } catch (e: SecurityException) {
        Reading.Unavailable(UnavailableReason.RESTRICTED, e.message)
    } catch (e: UnsupportedOperationException) {
        Reading.Unavailable(UnavailableReason.UNSUPPORTED, e.message)
    } catch (e: Exception) {
        Reading.Unavailable(UnavailableReason.ERROR, e.message ?: e.javaClass.simpleName)
    }
