package io.github.sachachtrl.droidpilot.integrations.shizuku

data class Crash(
    val timeMillis: Long,
    /** Null when Android did not log the process name. */
    val process: String?,
    val kind: CrashKind,
    /** Exception or signal, as logged. It may contain data from the app that crashed. */
    val summary: String,
)

enum class CrashKind { JAVA, NATIVE }
