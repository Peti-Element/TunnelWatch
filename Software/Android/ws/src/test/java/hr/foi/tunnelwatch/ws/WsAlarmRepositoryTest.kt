package hr.foi.tunnelwatch.ws

import hr.foi.tunnelwatch.ws.models.AlarmResponseDto
import hr.foi.tunnelwatch.ws.repositories.WsAlarmRepository
import hr.foi.tunnelwatch.ws.services.IAlarmsService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WsAlarmRepositoryTest {
    private class FakeAlarmsService : IAlarmsService {
        var alarms: List<AlarmResponseDto> = emptyList()

        override suspend fun getActive() = alarms
    }

    private val service = FakeAlarmsService()
    private val repository = WsAlarmRepository(service)

    private fun dto(id: Int) = AlarmResponseDto(
        id = id,
        ruleId = id,
        gatewayId = "tdce-01",
        signalName = "engine_speed",
        value = 1700.0,
        unit = "rpm",
        severity = "Warning",
        raisedAt = "2026-12-08T10:00:00+00:00",
        isSimulated = true,
    )

    @Test
    fun getActive_returnsAlarmsInBackendOrder() = runBlocking {
        service.alarms = listOf(dto(2), dto(1))

        assertEquals(listOf(2, 1), repository.getActive().map { it.id })
    }

    @Test
    fun getActive_noAlarms_returnsEmptyList() = runBlocking {
        assertTrue(repository.getActive().isEmpty())
    }
}