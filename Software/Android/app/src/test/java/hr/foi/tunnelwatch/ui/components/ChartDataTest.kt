package hr.foi.tunnelwatch.ui.components

import hr.foi.tunnelwatch.domain.SignalPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartDataTest {

    private fun points(vararg values: Double) =
        values.mapIndexed { i, v -> SignalPoint(i * 1_000L, v) }

    @Test
    fun `value range is min to max`() {
        assertEquals(10.0..30.0, valueRange(points(20.0, 10.0, 30.0)))
    }

    @Test
    fun `flat signal gets padding around its value`() {
        assertEquals(90.0..110.0, valueRange(points(100.0, 100.0)))
    }

    @Test
    fun `flat zero signal gets fixed padding`() {
        assertEquals(-1.0..1.0, valueRange(points(0.0, 0.0)))
    }

    @Test
    fun `small list is not downsampled`() {
        val input = points(1.0, 2.0, 3.0)

        assertEquals(input, downsample(input, maxBuckets = 10))
    }

    @Test
    fun `large list is reduced to at most two points per bucket`() {
        val input = List(1_000) { SignalPoint(it.toLong(), it.toDouble()) }

        val result = downsample(input, maxBuckets = 100)

        assertTrue(result.size <= 200)
    }

    @Test
    fun `spike is kept after downsampling`() {
        val input = List(1_000) { SignalPoint(it.toLong(), if (it == 500) 999.0 else 1.0) }

        val result = downsample(input, maxBuckets = 10)

        assertTrue(result.any { it.value == 999.0 })
    }

    @Test
    fun `downsampled points stay in timestamp order`() {
        val input = List(1_000) { SignalPoint(it.toLong(), (it % 7).toDouble()) }

        val result = downsample(input, maxBuckets = 50)

        assertEquals(result.sortedBy { it.timestamp }, result)
    }

    @Test
    fun `value is formatted without trailing zeros`() {
        assertEquals("769.63", formatValue(769.625))
        assertEquals("41.6", formatValue(41.6))
        assertEquals("100", formatValue(100.0))
    }

    @Test
    fun `downsampled line ends at the newest point`() {
        val input = List(1_000) { SignalPoint(it.toLong(), if (it == 999) 5.0 else (it % 10).toDouble()) }

        val result = downsample(input, maxBuckets = 10)

        assertEquals(input.last(), result.last())
    }

    @Test
    fun `negative value rounded to zero is shown as zero`() {
        assertEquals("0", formatValue(-0.001))
    }
}