package hr.foi.tunnelwatch.alarm_rules

import hr.foi.tunnelwatch.alarm_rules.viewmodels.AlarmDetailsViewModel
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarms.Alarm
import hr.foi.tunnelwatch.core.alarms.IAlarmRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmDetailsViewModelTest {
    private var fail = false
    private var active = emptyList<Alarm>()
    private val repository = object : IAlarmRepository {
        override suspend fun getActive(): List<Alarm> {
            if (fail) throw IOException("Nema veze")
            return active
        }
    }

    private fun alarm(id: Int) = Alarm(
        id = id,
        ruleId = 1,
        gatewayId = "tdce-sim",
        signalName = "engine_coolant_temperature",
        value = 97.0,
        unit = "degC",
        severity = AlarmSeverity.CRITICAL,
        raisedAt = Instant.parse("2026-12-08T10:00:00Z"),
        isSimulated = true,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun load_activeAlarm_isShown() {
        active = listOf(alarm(4), alarm(5))
        val viewModel = AlarmDetailsViewModel(repository, alarmId = 5)

        viewModel.load()

        assertEquals(5, viewModel.state.alarm?.id)
        assertFalse(viewModel.state.isLoading)
        assertFalse(viewModel.state.notActive)
    }

    @Test
    fun load_alarmAlreadyResolved_isNotActive() {
        active = listOf(alarm(4))
        val viewModel = AlarmDetailsViewModel(repository, alarmId = 5)

        viewModel.load()

        assertTrue(viewModel.state.notActive)
        assertEquals(null, viewModel.state.alarm)
    }

    @Test
    fun load_noConnection_failsAndRetryWorks() {
        fail = true
        active = listOf(alarm(5))
        val viewModel = AlarmDetailsViewModel(repository, alarmId = 5)

        viewModel.load()
        assertTrue(viewModel.state.loadFailed)

        fail = false
        viewModel.load()
        assertFalse(viewModel.state.loadFailed)
        assertEquals(5, viewModel.state.alarm?.id)
    }
}