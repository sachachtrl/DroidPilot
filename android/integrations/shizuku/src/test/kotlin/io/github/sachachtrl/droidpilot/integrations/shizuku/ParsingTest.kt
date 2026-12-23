package io.github.sachachtrl.droidpilot.integrations.shizuku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val CALLER = 1_010_162 // An app of Android user 10.

class ParsingTest {
    @Test
    fun `only the caller's user and shared system uids are visible`() {
        assertTrue(isVisibleUid(1_010_200, CALLER))
        assertTrue(isVisibleUid(1000, CALLER))
        assertFalse(isVisibleUid(10_200, CALLER))
        assertFalse(isVisibleUid(1_110_200, CALLER))
    }

    @Test
    fun `battery lines of other users and other records are dropped`() {
        assertTrue(isVisibleBatteryLine("9,1010200,l,pwi,uid,1.5,1,0,0", CALLER))
        assertFalse(isVisibleBatteryLine("9,10200,l,pwi,uid,1.5,1,0,0", CALLER))
        assertFalse(isVisibleBatteryLine("9,0,i,uid,10200,com.private.app", CALLER))
        assertFalse(isVisibleBatteryLine("9,0,l,pwi,scrn,3,1,0,0", CALLER))
    }

    @Test
    fun `crash lines of other users are dropped whatever the uid format`() {
        fun line(uid: String, message: String = "FATAL EXCEPTION: main") =
            "         1798006938.970 $uid  1357  1357 E AndroidRuntime: $message"

        assertTrue(isVisibleCrashLine(line("1010200"), CALLER))
        assertTrue(isVisibleCrashLine(line("u10_a200"), CALLER))
        assertTrue(isVisibleCrashLine(line("shell"), CALLER))
        assertFalse(isVisibleCrashLine(line("10200"), CALLER))
        assertFalse(isVisibleCrashLine(line("u0_a200"), CALLER))
        assertFalse(isVisibleCrashLine(line("u0_i5"), CALLER))
        assertFalse(isVisibleCrashLine(line("u10_a200", "\tat a.b.C(C.java:1)"), CALLER))
        assertFalse(isVisibleCrashLine("--------- beginning of crash", CALLER))
    }

    @Test
    fun `battery usage is summed per uid`() {
        assertEquals(
            mapOf(1000 to 2.0, 10163 to 0.0000950),
            parseBatteryUsage(
                "9,1000,l,pwi,uid,1.5,1,0,0\n9,1000,l,pwi,uid,0.5,1,0,0\n9,10163,l,pwi,uid,9.50E-5,1,0,0",
            ),
        )
    }

    @Test
    fun `java and native crashes are read from real log lines`() {
        val log = """
         1798006938.970  1000  1357  1357 E AndroidRuntime: FATAL EXCEPTION: main
         1798006938.970  1000  1357  1357 E AndroidRuntime: Process: com.android.settings, PID: 1357
         1798006938.970  1000  1357  1357 E AndroidRuntime: java.lang.IllegalStateException: a: b
         1798006938.970  1000  1357  1357 E AndroidRuntime: Caused by: java.lang.Error
         1798006941.136 10162  2585  2585 F libc    : Fatal signal 11 (SIGSEGV), code 0
         1798006941.414 10162  3409  3409 F DEBUG   : Cmdline: org.example
         1798006941.414 10162  3409  3409 F DEBUG   : pid: 2585, ppid: 453, tid: 2585, name: example  >>> org.example <<<
         1798006941.414 10162  3409  3409 F DEBUG   : signal 11 (SIGSEGV), code 0
        """.trimIndent()

        assertEquals(
            listOf(
                Crash(1798006941414, "org.example", CrashKind.NATIVE, "signal 11 (SIGSEGV), code 0"),
                Crash(
                    1798006938970,
                    "com.android.settings",
                    CrashKind.JAVA,
                    "java.lang.IllegalStateException: a: b",
                ),
            ),
            parseCrashes(log),
        )
    }

    @Test
    fun `empty output has no crash`() = assertEquals(emptyList<Crash>(), parseCrashes(""))
}
