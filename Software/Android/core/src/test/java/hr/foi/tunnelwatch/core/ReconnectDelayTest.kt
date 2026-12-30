package hr.foi.tunnelwatch.core

import hr.foi.tunnelwatch.core.signals.reconnectDelayMillis
import org.junit.Assert.assertEquals
import org.junit.Test

class ReconnectDelayTest {

    @Test
    fun `delay grows and then stays at 30 seconds`() {
        val delays = (1..8).map {reconnectDelayMillis(it)}

        assertEquals(
            listOf(1_000L, 2_000L, 4_000L, 8_000L, 16_000L, 30_000L, 30_000L, 30_000L),
            delays
        )
    }
}