package hr.foi.tunnelwatch.core

import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarms.Alarm
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class AlarmTest {
    private fun alarm(value: Double, unit: String?) = Alarm(
        id = 1,
        ruleId = 1,
        gatewayId = "tdce-01",
        signalName = "engine_coolant_temperature",
        value = value,
        unit = unit,
        severity = AlarmSeverity.CRITICAL,
        raisedAt = Instant.parse("2026-12-08T10:00:00Z"),
        isSimulated = false,
    )

    @Test
    fun valueText_wholeValueWithUnit() {
        assertEquals("1600 rpm", alarm(1600.0, "rpm").valueText)
    }

    @Test
    fun valueText_decimalValue_keepsDecimals() {
        assertEquals("3.5 bar", alarm(3.5, "bar").valueText)
    }

    @Test
    fun valueText_degC_isShownAsDegreeSign() {
        assertEquals("97 °C", alarm(97.0, "degC").valueText)
    }

    @Test
    fun valueText_withoutUnit_isOnlyNumber() {
        assertEquals("1", alarm(1.0, null).valueText)
        assertEquals("1", alarm(1.0, " ").valueText)
    }
}