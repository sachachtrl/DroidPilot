package io.github.sachachtrl.droidpilot.integrations.shizuku

private const val UIDS_PER_USER = 100_000
private const val FIRST_APP_UID = 10_000

/** Per-app lines look like `9,10163,l,pwi,uid,1.25,...`: version, uid, ..., mAh. */
private val BATTERY_LINE = Regex("""\d+,(\d+),l,pwi,uid,([0-9.Ee-]+)(?:,.*)?""")

/** `1798006940.963 10162  3373  3373 F DEBUG   : message`. System uids can appear as names. */
private val LOG_LINE = Regex("""\s*(\d+)\.(\d{3})\d*\s+(\S+)\s+(\d+)\s+\d+\s+[A-Z]\s+(.*?)\s*: (.*)""")

private val NATIVE_PROCESS = Regex(""">>> (.+) <<<""")
private val JAVA_PROCESS = Regex("""Process: (.+), PID: \d+""")

/** Apps of the caller's Android user, plus system components shared by all users. */
internal fun isVisibleUid(uid: Int, callerUid: Int): Boolean =
    uid < FIRST_APP_UID || uid / UIDS_PER_USER == callerUid / UIDS_PER_USER

internal fun isVisibleBatteryLine(line: String, callerUid: Int): Boolean =
    BATTERY_LINE.matchEntire(line)?.let { isVisibleUid(it.groupValues[1].toInt(), callerUid) } ?: false

/** Stack frames are dropped too: they are bulky and unused. */
internal fun isVisibleCrashLine(line: String, callerUid: Int): Boolean {
    val match = LOG_LINE.matchEntire(line) ?: return false
    val uid = uidOf(match.groupValues[3]) ?: return false
    return isVisibleUid(uid, callerUid) && !match.groupValues[6].startsWith("\tat ")
}

/** Accepts `10162`, `u10_a162` and system names such as `shell`. */
private fun uidOf(token: String): Int? {
    token.toIntOrNull()?.let { return it }
    val app = Regex("""u(\d+)_a(\d+)""").matchEntire(token)
    if (app != null) {
        return app.groupValues[1].toInt() * UIDS_PER_USER + FIRST_APP_UID + app.groupValues[2].toInt()
    }
    // Any other per-user form is unknown, so it is hidden rather than attributed to the system.
    return if (Regex("""u\d+_.*""").matches(token)) null else 0
}

internal fun parseBatteryUsage(output: String): Map<Int, Double> = output.lineSequence()
    .mapNotNull { BATTERY_LINE.matchEntire(it) }
    .groupBy({ it.groupValues[1].toInt() }, { it.groupValues[2].toDoubleOrNull() ?: 0.0 })
    .mapValues { it.value.sum() }

/** Most recent first. */
internal fun parseCrashes(output: String): List<Crash> {
    val crashes = mutableListOf<Crash>()
    // Lines of concurrent crashes can interleave, so each writing process is tracked separately.
    val processes = mutableMapOf<String, String?>()
    for (line in output.lineSequence()) {
        val (seconds, millis, _, pid, tag, message) =
            LOG_LINE.matchEntire(line)?.destructured ?: continue
        fun add(kind: CrashKind) {
            val time = seconds.toLong() * 1000 + millis.toLong()
            crashes += Crash(time, processes.remove(pid), kind, message.trim())
        }
        when (tag) {
            "AndroidRuntime" -> when {
                message.startsWith("FATAL EXCEPTION") -> processes[pid] = null
                pid !in processes -> Unit
                else -> {
                    val process = JAVA_PROCESS.matchEntire(message)
                    if (process != null) processes[pid] = process.groupValues[1] else add(CrashKind.JAVA)
                }
            }
            "DEBUG" -> {
                NATIVE_PROCESS.find(message)?.let { processes[pid] = it.groupValues[1] }
                if (pid in processes && message.startsWith("signal ")) add(CrashKind.NATIVE)
            }
        }
    }
    return crashes.sortedByDescending { it.timeMillis }
}
