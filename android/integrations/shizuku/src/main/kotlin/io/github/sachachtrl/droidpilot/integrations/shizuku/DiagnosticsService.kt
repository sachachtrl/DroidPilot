package io.github.sachachtrl.droidpilot.integrations.shizuku

import java.io.File
import kotlin.system.exitProcess

/**
 * Runs in a separate process with the identity of Shizuku (normally ADB), not of the app.
 * ADB sees every Android user, so lines of other users are dropped here, before they reach the app.
 */
internal class DiagnosticsService : IDiagnosticsService.Stub() {
    override fun destroy() {
        exitProcess(0)
    }

    override fun readBatteryUsage(): String {
        val caller = getCallingUid()
        return read("dumpsys", "batterystats", "--checkin") { isVisibleBatteryLine(it, caller) }
    }

    override fun readCrashLog(): String {
        val caller = getCallingUid()
        return read("logcat", "-d", "-b", "crash", "-v", "epoch", "-v", "uid", "-t", "5000") {
            isVisibleCrashLine(it, caller)
        }
    }

    private fun read(vararg command: String, keep: (String) -> Boolean): String {
        val process = ProcessBuilder("timeout", TIMEOUT_SECONDS, *command)
            .redirectError(File("/dev/null"))
            .start()
        val output = process.inputStream.bufferedReader().useLines { lines ->
            lines.filter(keep).joinToString("\n")
        }
        val exitCode = process.waitFor()
        check(exitCode == 0) { "${command.first()} exited with code $exitCode" }
        return output.takeLast(MAX_CHARS)
    }

    private companion object {
        const val TIMEOUT_SECONDS = "20"

        /** Stays well below the 1 MB limit of a binder transaction. */
        const val MAX_CHARS = 200_000
    }
}
