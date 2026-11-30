package hr.foi.tunnelwatch.ws

import hr.foi.tunnelwatch.core.alarmrules.AlarmRule
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarmrules.ComparisonOperator
import hr.foi.tunnelwatch.ws.models.AlarmRuleRequestDto
import hr.foi.tunnelwatch.ws.models.AlarmRuleResponseDto
import hr.foi.tunnelwatch.ws.repositories.AlarmRuleMapper
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmRuleMapperTest {

    private val dto = AlarmRuleResponseDto(
        id = 1,
        gatewayId = "tdce-01",
        signalName = "engine_coolant_temperature",
        operator = ">",
        threshold = 95.0,
        durationSeconds = 10,
        hysteresis = 3.0,
        severity = "Critical",
        repeatSuppressionSeconds = 300,
        enabled = true,
    )

    private val rule = AlarmRule(
        id = 1,
        gatewayId = "tdce-01",
        signalName = "engine_coolant_temperature",
        operator = ComparisonOperator.GREATER_THAN,
        threshold = 95.0,
        durationSeconds = 10,
        hysteresis = 3.0,
        severity = AlarmSeverity.CRITICAL,
        repeatSuppressionSeconds = 300,
        enabled = true,
    )

    @Test
    fun toDomain_mapsAllFields() {
        assertEquals(rule, AlarmRuleMapper.toDomain(dto))
    }

    @Test
    fun toRequest_mapsAllFieldsWithoutId() {
        val expected = AlarmRuleRequestDto(
            gatewayId = "tdce-01",
            signalName = "engine_coolant_temperature",
            operator = ">",
            threshold = 95.0,
            durationSeconds = 10,
            hysteresis = 3.0,
            severity = "Critical",
            repeatSuppressionSeconds = 300,
            enabled = true,
        )
        assertEquals(expected, AlarmRuleMapper.toRequest(rule))
    }

    @Test
    fun operators_mapBothWays() {
        val apiSymbols = mapOf(
            ">" to ComparisonOperator.GREATER_THAN,
            ">=" to ComparisonOperator.GREATER_OR_EQUAL,
            "<" to ComparisonOperator.LESS_THAN,
            "<=" to ComparisonOperator.LESS_OR_EQUAL,
        )
        apiSymbols.forEach { (symbol, operator) ->
            assertEquals(operator, AlarmRuleMapper.toDomain(dto.copy(operator = symbol)).operator)
            assertEquals(symbol, AlarmRuleMapper.toRequest(rule.copy(operator = operator)).operator)
        }
    }

    @Test
    fun severities_mapBothWays() {
        val apiNames = mapOf(
            "Info" to AlarmSeverity.INFO,
            "Warning" to AlarmSeverity.WARNING,
            "Critical" to AlarmSeverity.CRITICAL,
        )
        apiNames.forEach { (name, severity) ->
            assertEquals(severity, AlarmRuleMapper.toDomain(dto.copy(severity = name)).severity)
            assertEquals(name, AlarmRuleMapper.toRequest(rule.copy(severity = severity)).severity)
        }
    }

    @Test
    fun severity_fromApi_ignoresCase() {
        assertEquals(AlarmSeverity.WARNING, AlarmRuleMapper.toDomain(dto.copy(severity = "warning")).severity)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownOperator_throws() {
        AlarmRuleMapper.toDomain(dto.copy(operator = "=="))
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownSeverity_throws() {
        AlarmRuleMapper.toDomain(dto.copy(severity = "Fatal"))
    }
}