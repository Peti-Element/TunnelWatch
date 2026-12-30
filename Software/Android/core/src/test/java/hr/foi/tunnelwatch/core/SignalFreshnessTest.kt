package hr.foi.tunnelwatch.core

import hr.foi.tunnelwatch.core.signals.SignalFreshness
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalFreshnessTest {
    private var now = 0L
    private val freshness = SignalFreshness(now = { now })

    @Test
    fun `signal becomes stale after 10 seconds without a new value`() {
        freshness.onReceived("can0:engine_speed")
        now = 9_999
        assertFalse(freshness.isStale("can0:engine_speed"))
        now = 10_000
        assertTrue(freshness.isStale("can0:engine_speed"))
    }

    @Test
    fun `new value clears the stale state`() {
        freshness.onReceived("can0:engine_speed")
        now = 10_000
        assertTrue(freshness.isStale("can0:engine_speed"))
        freshness.onReceived("can0:engine_speed")
        assertFalse(freshness.isStale("can0:engine_speed"))
    }

    @Test
    fun `signal that never arrived is not stale`() {
        assertFalse(freshness.isStale("can0:engine_speed"))
    }
}