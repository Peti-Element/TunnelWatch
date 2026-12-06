package hr.foi.tunnelwatch.ws.repositories

import hr.foi.tunnelwatch.core.alarmrules.AlarmRule
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarmrules.ComparisonOperator
import hr.foi.tunnelwatch.ws.models.AlarmRuleRequestDto
import hr.foi.tunnelwatch.ws.models.AlarmRuleResponseDto

internal object AlarmRuleMapper {

    private val operatorToApi = mapOf(
        ComparisonOperator.GREATER_THAN to ">",
        ComparisonOperator.GREATER_OR_EQUAL to ">=",
        ComparisonOperator.LESS_THAN to "<",
        ComparisonOperator.LESS_OR_EQUAL to "<=",
    )

    private val severityToApi = mapOf(
        AlarmSeverity.INFO to "Info",
        AlarmSeverity.WARNING to "Warning",
        AlarmSeverity.CRITICAL to "Critical",
    )

    fun toDomain(dto: AlarmRuleResponseDto) = AlarmRule(
        id = dto.id,
        gatewayId = dto.gatewayId,
        signalName = dto.signalName,
        operator = operatorFromApi(dto.operator),
        threshold = dto.threshold,
        durationSeconds = dto.durationSeconds,
        hysteresis = dto.hysteresis,
        severity = severityFromApi(dto.severity),
        repeatSuppressionSeconds = dto.repeatSuppressionSeconds,
        enabled = dto.enabled,
    )

    fun toRequest(rule: AlarmRule) = AlarmRuleRequestDto(
        gatewayId = rule.gatewayId,
        signalName = rule.signalName,
        operator = operatorToApi.getValue(rule.operator),
        threshold = rule.threshold,
        durationSeconds = rule.durationSeconds,
        hysteresis = rule.hysteresis,
        severity = severityToApi.getValue(rule.severity),
        repeatSuppressionSeconds = rule.repeatSuppressionSeconds,
        enabled = rule.enabled,
    )

    private fun operatorFromApi(value: String): ComparisonOperator =
        operatorToApi.entries.firstOrNull { it.value == value }?.key
            ?: throw IllegalArgumentException("Nepoznat operator s backenda: $value")

    private fun severityFromApi(value: String): AlarmSeverity =
        severityToApi.entries.firstOrNull { it.value.equals(value, ignoreCase = true) }?.key
            ?: throw IllegalArgumentException("Nepoznata ozbiljnost s backenda: $value")
}