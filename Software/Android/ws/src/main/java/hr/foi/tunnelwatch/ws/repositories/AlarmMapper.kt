package hr.foi.tunnelwatch.ws.repositories

import hr.foi.tunnelwatch.core.alarms.Alarm
import hr.foi.tunnelwatch.ws.models.AlarmResponseDto
import java.time.OffsetDateTime

internal object AlarmMapper {
    fun toDomain(dto: AlarmResponseDto) = Alarm(
        id = dto.id,
        ruleId = dto.ruleId,
        gatewayId = dto.gatewayId,
        signalName = dto.signalName,
        value = dto.value,
        unit = dto.unit,
        severity = AlarmRuleMapper.severityFromApi(dto.severity),
        raisedAt = OffsetDateTime.parse(dto.raisedAt).toInstant(),
        isSimulated = dto.isSimulated
    )
}