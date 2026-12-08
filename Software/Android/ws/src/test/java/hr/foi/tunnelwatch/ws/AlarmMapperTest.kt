package hr.foi.tunnelwatch.ws

import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarms.Alarm
import hr.foi.tunnelwatch.ws.models.AlarmResponseDto
import hr.foi.tunnelwatch.ws.repositories.AlarmMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class AlarmMapperTest {
    private val dto = AlarmResponseDto(
        id = 5,
        ruleId = 1,
        gatewayId = "tdce-01",
        signalName = "engine_coolant_temperature",
        value = 97.0,
        unit = "degC",
        severity = "Critical",
        raisedAt = "2026-12-08T10:00:00+00:00",
        isSimulated = false,
    )

    @Test
    fun toDomain_mapsAllFields() {
        val expected = Alarm(
            id = 5,
            ruleId = 1,
            gatewayId = "tdce-01",
            signalName = "engine_coolant_temperature",
            value = 97.0,
            unit = "degC",
            severity = AlarmSeverity.CRITICAL,
            raisedAt = Instant.parse("2026-12-08T10:00:00Z"),
            isSimulated = false,
        )

        assertEquals(expected, AlarmMapper.toDomain(dto))
    }

    @Test
    fun toDomain_timeWithOffsetAndFraction_isConvertedToUtc() {
        val alarm = AlarmMapper.toDomain(dto.copy(raisedAt = "2026-12-08T11:00:00.5+01:00"))

        assertEquals(Instant.parse("2026-12-08T10:00:00.500Z"), alarm.raisedAt)
    }

    @Test
    fun toDomain_ruleDeletedAndNoUnit_staysNull() {
        val alarm = AlarmMapper.toDomain(dto.copy(ruleId = null, unit = null))

        assertNull(alarm.ruleId)
        assertNull(alarm.unit)
    }

    @Test
    fun toDomain_severityIsCaseInsensitive() {
        assertEquals(AlarmSeverity.WARNING, AlarmMapper.toDomain(dto.copy(severity = "warning")).severity)
    }

    @Test(expected = IllegalArgumentException::class)
    fun toDomain_unknownSeverity_throws() {
        AlarmMapper.toDomain(dto.copy(severity = "Fatal"))
    }
}