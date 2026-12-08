package hr.foi.tunnelwatch.data

import hr.foi.tunnelwatch.domain.SignalKey
import hr.foi.tunnelwatch.domain.SignalPoint
import hr.foi.tunnelwatch.domain.SignalValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalHistoryBufferTest {

    private val engineSpeed = SignalKey("can0", "engine_speed")

    private fun value(
        timestamp: Long,
        value: Double,
        port: String = "can0",
        tag: String = "engine_speed",
    ) = SignalValue(port, tag, "Engine speed", value, "rpm", timestamp)

    @Test
    fun `unknown signal has no points`() {
        val buffer = SignalHistoryBuffer()

        assertTrue(buffer.pointsFor(engineSpeed).isEmpty())
    }

    @Test
    fun `points are returned in timestamp order`() {
        val buffer = SignalHistoryBuffer()

        buffer.add(value(1_000, 1.0))
        buffer.add(value(2_000, 2.0))

        assertEquals(
            listOf(SignalPoint(1_000, 1.0), SignalPoint(2_000, 2.0)),
            buffer.pointsFor(engineSpeed),
        )
    }

    @Test
    fun `points older than the window are removed`() {
        val buffer = SignalHistoryBuffer(windowMillis = 1_000)

        buffer.add(value(0, 1.0))
        buffer.add(value(500, 2.0))
        buffer.add(value(1_500, 3.0))

        assertEquals(listOf(500L, 1_500L), buffer.pointsFor(engineSpeed).map { it.timestamp })
    }

    @Test
    fun `point exactly at the window edge is kept`() {
        val buffer = SignalHistoryBuffer(windowMillis = 1_000)

        buffer.add(value(0, 1.0))
        buffer.add(value(1_000, 2.0))

        assertEquals(2, buffer.pointsFor(engineSpeed).size)
    }

    @Test
    fun `late point is inserted at the right position`() {
        val buffer = SignalHistoryBuffer()

        buffer.add(value(1_000, 1.0))
        buffer.add(value(3_000, 3.0))
        buffer.add(value(2_000, 2.0))

        assertEquals(listOf(1_000L, 2_000L, 3_000L), buffer.pointsFor(engineSpeed).map { it.timestamp })
    }

    @Test
    fun `signals are kept separately by port and tag`() {
        val buffer = SignalHistoryBuffer()

        buffer.add(value(1_000, 1.0))
        buffer.add(value(1_000, 2.0, port = "can1"))
        buffer.add(value(1_000, 3.0, tag = "coolant_temp"))

        assertEquals(listOf(SignalPoint(1_000, 1.0)), buffer.pointsFor(engineSpeed))
        assertEquals(listOf(SignalPoint(1_000, 2.0)), buffer.pointsFor(SignalKey("can1", "engine_speed")))
        assertEquals(listOf(SignalPoint(1_000, 3.0)), buffer.pointsFor(SignalKey("can0", "coolant_temp")))
    }

    @Test
    fun `oldest points are dropped when the limit is reached`() {
        val buffer = SignalHistoryBuffer(maxPointsPerSignal = 3)

        (1..5).forEach { buffer.add(value(it * 1_000L, it.toDouble())) }

        assertEquals(listOf(3_000L, 4_000L, 5_000L), buffer.pointsFor(engineSpeed).map { it.timestamp })
    }

    @Test
    fun `NaN and infinite values are ignored`() {
        val buffer = SignalHistoryBuffer()

        buffer.add(value(1_000, Double.NaN))
        buffer.add(value(2_000, Double.POSITIVE_INFINITY))

        assertTrue(buffer.pointsFor(engineSpeed).isEmpty())
    }

    @Test
    fun `returned list does not change when new points arrive`() {
        val buffer = SignalHistoryBuffer()
        buffer.add(value(1_000, 1.0))

        val snapshot = buffer.pointsFor(engineSpeed)
        buffer.add(value(2_000, 2.0))

        assertEquals(1, snapshot.size)
    }

    @Test
    fun `clear removes all signals`() {
        val buffer = SignalHistoryBuffer()
        buffer.add(value(1_000, 1.0))

        buffer.clear()

        assertTrue(buffer.pointsFor(engineSpeed).isEmpty())
    }

    @Test
    fun `latest value is kept per signal`() {
        val buffer = SignalHistoryBuffer()

        buffer.add(value(1_000, 1.0))
        buffer.add(value(2_000, 2.0))

        assertEquals(2.0, buffer.latestValue(engineSpeed)?.value)
        assertEquals("rpm", buffer.latestValue(engineSpeed)?.unit)
    }

    @Test
    fun `late point does not replace latest value`() {
        val buffer = SignalHistoryBuffer()

        buffer.add(value(2_000, 2.0))
        buffer.add(value(1_000, 1.0))

        assertEquals(2.0, buffer.latestValue(engineSpeed)?.value)
    }
}