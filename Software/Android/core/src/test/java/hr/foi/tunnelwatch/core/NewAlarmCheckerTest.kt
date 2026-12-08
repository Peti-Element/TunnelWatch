package hr.foi.tunnelwatch.core

import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarms.Alarm
import hr.foi.tunnelwatch.core.alarms.IAlarmNotifier
import hr.foi.tunnelwatch.core.alarms.IAlarmRepository
import hr.foi.tunnelwatch.core.alarms.IShownAlarmStore
import hr.foi.tunnelwatch.core.alarms.NewAlarmChecker
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class NewAlarmCheckerTest{
    private val start = Instant.parse("2026-12-08T10:00:00Z")

    private var active = emptyList<Alarm>()
    private val repository = object : IAlarmRepository {
        override suspend fun getActive() = active
    }

    private val shownNotifications = mutableListOf<Int>()
    private val notifier = object : IAlarmNotifier {
        override fun show(alarm: Alarm) {
            shownNotifications += alarm.id
        }
    }

    private var stored = emptySet<Int>()
    private val store = object : IShownAlarmStore {
        override fun load() = stored
        override fun save(ids: Set<Int>) {
            stored = ids
        }
    }

    private val checker = NewAlarmChecker(repository, notifier, store)

    private fun alarm(id: Int, secondsAfterStart: Long = 0) = Alarm(
        id = id,
        ruleId = id,
        gatewayId = "tdce-01",
        signalName = "engine_speed",
        value = 1700.0,
        unit = "rpm",
        severity = AlarmSeverity.WARNING,
        raisedAt = start.plusSeconds(secondsAfterStart),
        isSimulated = false,
    )

    @Test
    fun newAlarm_isShown() = runTest {
        active = listOf(alarm(1))

        checker.check()

        assertEquals(listOf(1), shownNotifications)
    }

    @Test
    fun sameAlarmTwice_isShownOnce() = runTest {
        active = listOf(alarm(1))

        checker.check()
        checker.check()

        assertEquals(listOf(1), shownNotifications)
    }

    @Test
    fun alarmShownBeforeRestart_isNotShownAgain() = runTest {
        stored = setOf(1)
        active = listOf(alarm(1))

        val result = checker.check()

        assertTrue(result.isEmpty())
        assertTrue(shownNotifications.isEmpty())
    }

    @Test
    fun severalNewAlarms_areShownOldestFirst() = runTest {
        active = listOf(alarm(3, secondsAfterStart = 20), alarm(2, secondsAfterStart = 10))

        checker.check()

        assertEquals(listOf(2, 3), shownNotifications)
    }

    @Test
    fun resolvedAlarms_areForgotten() = runTest {
        active = listOf(alarm(1), alarm(2))
        checker.check()

        active = listOf(alarm(2))
        checker.check()

        assertEquals(setOf(2), stored)
    }

    @Test
    fun noActiveAlarms_nothingShown() = runTest {
        checker.check()

        assertTrue(shownNotifications.isEmpty())
        assertTrue(stored.isEmpty())
    }
}