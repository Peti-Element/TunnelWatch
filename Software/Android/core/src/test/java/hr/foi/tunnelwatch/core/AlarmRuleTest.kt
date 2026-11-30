package hr.foi.tunnelwatch.core

import hr.foi.tunnelwatch.core.alarmrules.AlarmRule
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarmrules.ComparisonOperator
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmRuleTest {
    private fun rule(operator: ComparisonOperator, threshold: Double) = AlarmRule(
        gatewayId = "tdce-01",
        signalName = "engine_speed",
        operator = operator,
        threshold = threshold,
        durationSeconds = 10,
        hysteresis = 50.0,
        severity = AlarmSeverity.WARNING,
        repeatSuppressionSeconds = 300,
    )

    @Test
    fun conditionText_wholeThreshold_hasNoDecimals() {
        assertEquals("engine_speed > 1600", rule(ComparisonOperator.GREATER_THAN, 1600.0).conditionText)
    }

    @Test
    fun conditionText_decimalThreshold_keepsDecimals() {
        assertEquals("engine_speed ≤ 95.5", rule(ComparisonOperator.LESS_OR_EQUAL, 95.5).conditionText)
    }

    @Test
    fun newRule_hasIdZeroAndIsEnabled() {
        val rule = rule(ComparisonOperator.GREATER_OR_EQUAL, 1.0)
        assertEquals(0, rule.id)
        assertEquals(true, rule.enabled)
    }
}