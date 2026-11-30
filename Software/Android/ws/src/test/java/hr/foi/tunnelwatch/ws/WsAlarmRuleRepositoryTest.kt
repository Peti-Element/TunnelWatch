package hr.foi.tunnelwatch.ws

import hr.foi.tunnelwatch.core.alarmrules.AlarmRule
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarmrules.ComparisonOperator
import hr.foi.tunnelwatch.ws.models.AlarmRuleRequestDto
import hr.foi.tunnelwatch.ws.models.AlarmRuleResponseDto
import hr.foi.tunnelwatch.ws.repositories.WsAlarmRuleRepository
import hr.foi.tunnelwatch.ws.services.AlarmRulesService
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class WsAlarmRuleRepositoryTest {

    private class FakeAlarmRulesService : AlarmRulesService {
        var rules: List<AlarmRuleResponseDto> = emptyList()
        var getRuleResponse: Response<AlarmRuleResponseDto> = Response.success(null)
        var deleteResponse: Response<Unit> = Response.success(Unit)
        var lastRequest: AlarmRuleRequestDto? = null
        var lastId: Int? = null

        override suspend fun getRules() = rules

        override suspend fun getRule(id: Int): Response<AlarmRuleResponseDto> {
            lastId = id
            return getRuleResponse
        }

        override suspend fun createRule(request: AlarmRuleRequestDto): AlarmRuleResponseDto {
            lastRequest = request
            return request.toResponse(id = 42)
        }

        override suspend fun updateRule(id: Int, request: AlarmRuleRequestDto): AlarmRuleResponseDto {
            lastId = id
            lastRequest = request
            return request.toResponse(id)
        }

        override suspend fun deleteRule(id: Int): Response<Unit> {
            lastId = id
            return deleteResponse
        }

        private fun AlarmRuleRequestDto.toResponse(id: Int) = AlarmRuleResponseDto(
            id, gatewayId, signalName, operator, threshold, durationSeconds,
            hysteresis, severity, repeatSuppressionSeconds, enabled
        )
    }

    private val service = FakeAlarmRulesService()
    private val repository = WsAlarmRuleRepository(service)

    private val dto = AlarmRuleResponseDto(
        id = 1,
        gatewayId = "tdce-01",
        signalName = "engine_speed",
        operator = ">=",
        threshold = 1600.0,
        durationSeconds = 10,
        hysteresis = 50.0,
        severity = "Warning",
        repeatSuppressionSeconds = 300,
        enabled = true
    )

    private val rule = AlarmRule(
        id = 1,
        gatewayId = "tdce-01",
        signalName = "engine_speed",
        operator = ComparisonOperator.GREATER_OR_EQUAL,
        threshold = 1600.0,
        durationSeconds = 10,
        hysteresis = 50.0,
        severity = AlarmSeverity.WARNING,
        repeatSuppressionSeconds = 300,
        enabled = true
    )

    private fun <T> errorResponse(code: Int): Response<T> = Response.error(code, "".toResponseBody())

    @Test
    fun getAll_mapsEveryRule() = runBlocking {
        service.rules = listOf(dto, dto.copy(id = 2, enabled = false))

        assertEquals(listOf(rule, rule.copy(id = 2, enabled = false)), repository.getAll())
    }

    @Test
    fun getById_found_returnsRule() = runBlocking {
        service.getRuleResponse = Response.success(dto)

        assertEquals(rule, repository.getById(1))
        assertEquals(1, service.lastId)
    }

    @Test
    fun getById_notFound_returnsNull() = runBlocking {
        service.getRuleResponse = errorResponse(404)

        assertNull(repository.getById(99))
    }

    @Test
    fun getById_serverError_throws() = runBlocking {
        service.getRuleResponse = errorResponse(500)

        try {
            repository.getById(1)
            fail("Očekivan HttpException")
        } catch (e: HttpException) {
            assertEquals(500, e.code())
        }
    }

    @Test
    fun create_sendsRequestAndReturnsRuleWithNewId() = runBlocking {
        val created = repository.create(rule.copy(id = 0))

        assertEquals(">=", service.lastRequest?.operator)
        assertEquals("Warning", service.lastRequest?.severity)
        assertEquals(rule.copy(id = 42), created)
    }

    @Test
    fun update_sendsIdInUrlAndWholeRule() = runBlocking {
        val updated = repository.update(rule.copy(enabled = false))

        assertEquals(1, service.lastId)
        assertEquals(false, service.lastRequest?.enabled)
        assertEquals(rule.copy(enabled = false), updated)
    }

    @Test
    fun delete_success_callsServiceWithId() = runBlocking {
        repository.delete(7)

        assertEquals(7, service.lastId)
    }

    @Test
    fun delete_notFound_throws() = runBlocking {
        service.deleteResponse = errorResponse(404)

        try {
            repository.delete(7)
            fail("Očekivan HttpException")
        } catch (e: HttpException) {
            assertEquals(404, e.code())
        }
    }
}