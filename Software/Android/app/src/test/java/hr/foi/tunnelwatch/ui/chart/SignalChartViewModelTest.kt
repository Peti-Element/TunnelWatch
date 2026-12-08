package hr.foi.tunnelwatch.ui.chart

import hr.foi.tunnelwatch.data.SignalHistoryBuffer
import hr.foi.tunnelwatch.domain.SignalKey
import hr.foi.tunnelwatch.domain.SignalValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalChartViewModelTest {

    private val key = SignalKey("can0", "engine_speed")
    private val buffer = SignalHistoryBuffer()
    private var now = 0L
    private val viewModel = SignalChartViewModel(buffer, key, now = { now })

    private fun add(timestamp: Long, value: Double, tag: String = "engine_speed") =
        buffer.add(SignalValue("can0", tag, "Engine speed", value, "rpm", timestamp))

    @Test
    fun `without data the tag is shown and nothing is stale`() {
        viewModel.refresh()

        val state = viewModel.state.value
        assertEquals("engine_speed", state.name)
        assertTrue(state.points.isEmpty())
        assertFalse(state.isStale)
    }

    @Test
    fun `name, unit and points come from the buffer`() {
        add(1_000, 700.0)
        add(2_000, 800.0)

        viewModel.refresh()

        val state = viewModel.state.value
        assertEquals("Engine speed", state.name)
        assertEquals("rpm", state.unit)
        assertEquals(listOf(1_000L, 2_000L), state.points.map { it.timestamp })
    }

    @Test
    fun `signal becomes stale when no new point arrives`() {
        add(1_000, 700.0)
        viewModel.refresh()

        now = SignalChartViewModel.STALE_AFTER_MILLIS - 1
        viewModel.refresh()
        assertFalse(viewModel.state.value.isStale)

        now = SignalChartViewModel.STALE_AFTER_MILLIS
        viewModel.refresh()
        assertTrue(viewModel.state.value.isStale)
    }

    @Test
    fun `new point clears the stale state`() {
        add(1_000, 700.0)
        viewModel.refresh()
        now = SignalChartViewModel.STALE_AFTER_MILLIS
        viewModel.refresh()

        add(2_000, 710.0)
        viewModel.refresh()

        assertFalse(viewModel.state.value.isStale)
    }

    @Test
    fun `other signals do not affect the chart`() {
        add(1_000, 90.0, tag = "coolant_temp")

        viewModel.refresh()

        assertTrue(viewModel.state.value.points.isEmpty())
    }
}