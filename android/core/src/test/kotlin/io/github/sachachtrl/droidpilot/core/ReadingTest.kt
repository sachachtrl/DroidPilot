package io.github.sachachtrl.droidpilot.core

import kotlin.coroutines.cancellation.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ReadingTest {
    @Test
    fun `value is available`() {
        assertEquals(Reading.Available(42), readingOf { 42 })
    }

    @Test
    fun `null is not reported`() {
        assertEquals(
            Reading.Unavailable(UnavailableReason.NOT_REPORTED),
            readingOf<String> { null },
        )
    }

    @Test
    fun `security exception is restricted`() {
        assertEquals(
            Reading.Unavailable(UnavailableReason.RESTRICTED, "denied"),
            readingOf<String> { throw SecurityException("denied") },
        )
    }

    @Test
    fun `unsupported operation is unsupported`() {
        assertEquals(
            Reading.Unavailable(UnavailableReason.UNSUPPORTED),
            readingOf<String> { throw UnsupportedOperationException() },
        )
    }

    @Test
    fun `other exception is an error and never loses its cause`() {
        assertEquals(
            Reading.Unavailable(UnavailableReason.ERROR, "IllegalStateException"),
            readingOf<String> { throw IllegalStateException() },
        )
    }

    @Test
    fun `coroutine cancellation is propagated`() {
        assertThrows(CancellationException::class.java) {
            readingOf<String> { throw CancellationException() }
        }
    }
}
