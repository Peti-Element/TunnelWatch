package hr.foi.tunnelwatch.notifications

import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarms.Alarm
import hr.foi.tunnelwatch.core.alarms.IAlarmNotifier
import hr.foi.tunnelwatch.core.alarms.IAlarmRepository
import hr.foi.tunnelwatch.core.alarms.IShownAlarmStore
import hr.foi.tunnelwatch.core.alarms.NewAlarmChecker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmNotificationPollingTest {
    private var calls = 0
    private var failNext = false
    private var active = emptyList<Alarm>()

    private val repository = object : IAlarmRepository {
        override suspend fun getActive(): List<Alarm> {
            calls++
            if (failNext) {
                failNext = false
                throw IOException("Nema veze")
            }
            return active
        }
    }

    private val shown = mutableListOf<Int>()
    private val notifier = object : IAlarmNotifier {
        override fun show(alarm: Alarm) {
            shown += alarm.id
        }
    }

    private val store = object : IShownAlarmStore {
        private var ids = emptySet<Int>()
        override fun load() = ids
        override fun save(ids: Set<Int>) {
            this.ids = ids
        }
    }

    private val polling = AlarmNotificationPolling(NewAlarmChecker(repository, notifier, store), intervalMillis = 1_000)

    private fun alarm(id: Int) = Alarm(
        id = id,
        ruleId = id,
        gatewayId = "tdce-sim",
        signalName = "engine_speed",
        value = 1700.0,
        unit = "rpm",
        severity = AlarmSeverity.WARNING,
        raisedAt = Instant.parse("2026-12-08T10:00:00Z"),
        isSimulated = true,
    )

    @Test
    fun checksImmediatelyAndThenEveryInterval() = runTest {
        val job = launch { polling.run() }

        runCurrent()
        assertEquals(1, calls)

        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(2, calls)

        job.cancel()
    }

    @Test
    fun errorDoesNotStopPolling() = runTest {
        failNext = true
        val job = launch { polling.run() }
        runCurrent()

        active = listOf(alarm(1))
        advanceTimeBy(1_000)
        runCurrent()

        assertEquals(listOf(1), shown)
        job.cancel()
    }
}