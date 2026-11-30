package hr.foi.tunnelwatch.core.alarmrules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmRuleValidatorTest {

    private val validForm = AlarmRuleForm(
        gatewayId = "tdce-01",
        signalName = "engine_coolant_temperature",
        operator = ComparisonOperator.GREATER_THAN,
        threshold = "95",
        durationSeconds = "10",
        hysteresis = "3",
        severity = AlarmSeverity.CRITICAL,
        repeatSuppressionSeconds = "300",
    )

    private fun errorFor(form: AlarmRuleForm, field: AlarmRuleField) =
        AlarmRuleValidator.validate(form).errors[field]

    @Test
    fun validForm_returnsRuleWithParsedValues() {
        val result = AlarmRuleValidator.validate(validForm)

        assertTrue(result.isValid)
        val expected = AlarmRule(
            gatewayId = "tdce-01",
            signalName = "engine_coolant_temperature",
            operator = ComparisonOperator.GREATER_THAN,
            threshold = 95.0,
            durationSeconds = 10,
            hysteresis = 3.0,
            severity = AlarmSeverity.CRITICAL,
            repeatSuppressionSeconds = 300,
        )
        assertEquals(expected, result.rule)
    }

    @Test
    fun emptyForm_reportsAllRequiredFields() {
        val result = AlarmRuleValidator.validate(AlarmRuleForm())

        assertFalse(result.isValid)
        assertNull(result.rule)
        assertEquals(AlarmRuleField.entries.toSet(), result.errors.keys)
        assertTrue(result.errors.values.all { it == AlarmRuleFieldError.REQUIRED })
    }

    @Test
    fun blankText_onlySpaces_isRequired() {
        assertEquals(AlarmRuleFieldError.REQUIRED, errorFor(validForm.copy(gatewayId = "   "), AlarmRuleField.GATEWAY_ID))
        assertEquals(AlarmRuleFieldError.REQUIRED, errorFor(validForm.copy(signalName = " "), AlarmRuleField.SIGNAL_NAME))
    }

    @Test
    fun textFields_areTrimmed() {
        val rule = AlarmRuleValidator.validate(validForm.copy(gatewayId = " tdce-01 ", signalName = " rpm ")).rule
        assertEquals("tdce-01", rule?.gatewayId)
        assertEquals("rpm", rule?.signalName)
    }

    @Test
    fun tooLongText_isTooLong() {
        val gateway = "g".repeat(AlarmRuleValidator.MAX_GATEWAY_ID_LENGTH + 1)
        val signal = "s".repeat(AlarmRuleValidator.MAX_SIGNAL_NAME_LENGTH + 1)
        assertEquals(AlarmRuleFieldError.TOO_LONG, errorFor(validForm.copy(gatewayId = gateway), AlarmRuleField.GATEWAY_ID))
        assertEquals(AlarmRuleFieldError.TOO_LONG, errorFor(validForm.copy(signalName = signal), AlarmRuleField.SIGNAL_NAME))
    }

    @Test
    fun maxLengthText_isValid() {
        val form = validForm.copy(
            gatewayId = "g".repeat(AlarmRuleValidator.MAX_GATEWAY_ID_LENGTH),
            signalName = "s".repeat(AlarmRuleValidator.MAX_SIGNAL_NAME_LENGTH),
        )
        assertTrue(AlarmRuleValidator.validate(form).isValid)
    }

    @Test
    fun negativeThreshold_isAllowed() {
        assertEquals(-20.5, AlarmRuleValidator.validate(validForm.copy(threshold = "-20.5")).rule?.threshold)
    }

    @Test
    fun decimalComma_isAccepted() {
        val rule = AlarmRuleValidator.validate(validForm.copy(threshold = "95,5", hysteresis = "1,5")).rule
        assertEquals(95.5, rule?.threshold)
        assertEquals(1.5, rule?.hysteresis)
    }

    @Test
    fun nonNumericThreshold_isNotANumber() {
        assertEquals(AlarmRuleFieldError.NOT_A_NUMBER, errorFor(validForm.copy(threshold = "abc"), AlarmRuleField.THRESHOLD))
        assertEquals(AlarmRuleFieldError.NOT_A_NUMBER, errorFor(validForm.copy(threshold = "NaN"), AlarmRuleField.THRESHOLD))
        assertEquals(AlarmRuleFieldError.NOT_A_NUMBER, errorFor(validForm.copy(threshold = "Infinity"), AlarmRuleField.THRESHOLD))
    }

    @Test
    fun negativeDuration_isNegative() {
        assertEquals(AlarmRuleFieldError.NEGATIVE, errorFor(validForm.copy(durationSeconds = "-1"), AlarmRuleField.DURATION_SECONDS))
    }

    @Test
    fun negativeHysteresis_isNegative() {
        assertEquals(AlarmRuleFieldError.NEGATIVE, errorFor(validForm.copy(hysteresis = "-0.5"), AlarmRuleField.HYSTERESIS))
    }

    @Test
    fun negativeRepeatSuppression_isNegative() {
        assertEquals(
            AlarmRuleFieldError.NEGATIVE,
            errorFor(validForm.copy(repeatSuppressionSeconds = "-60"), AlarmRuleField.REPEAT_SUPPRESSION_SECONDS),
        )
    }

    @Test
    fun zeroValues_areValid() {
        val form = validForm.copy(durationSeconds = "0", hysteresis = "0", repeatSuppressionSeconds = "0")
        assertTrue(AlarmRuleValidator.validate(form).isValid)
    }

    @Test
    fun decimalDuration_isNotAWholeNumber() {
        assertEquals(
            AlarmRuleFieldError.NOT_A_WHOLE_NUMBER,
            errorFor(validForm.copy(durationSeconds = "1,5"), AlarmRuleField.DURATION_SECONDS),
        )
    }

    @Test
    fun nonNumericDuration_isNotANumber() {
        assertEquals(AlarmRuleFieldError.NOT_A_NUMBER, errorFor(validForm.copy(durationSeconds = "deset"), AlarmRuleField.DURATION_SECONDS))
    }

    @Test
    fun formFromRule_validatesBackToSameRule() {
        val rule = AlarmRule(
            id = 7,
            gatewayId = "tdce-01",
            signalName = "engine_speed",
            operator = ComparisonOperator.LESS_OR_EQUAL,
            threshold = 1600.0,
            durationSeconds = 5,
            hysteresis = 12.5,
            severity = AlarmSeverity.INFO,
            repeatSuppressionSeconds = 60,
            enabled = false,
        )
        assertEquals(rule, AlarmRuleValidator.validate(AlarmRuleForm.from(rule)).rule)
    }
}