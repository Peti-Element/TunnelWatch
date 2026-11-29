package hr.foi.tunnelwatch.core.alarmrules

enum class AlarmRuleField {
    GATEWAY_ID,
    SIGNAL_NAME,
    THRESHOLD,
    DURATION_SECONDS,
    HYSTERESIS,
    REPEAT_SUPPRESSION_SECONDS,
}

enum class AlarmRuleFieldError {
    REQUIRED,
    TOO_LONG,
    NOT_A_NUMBER,
    NOT_A_WHOLE_NUMBER,
    NEGATIVE,
}

data class AlarmRuleValidationResult(
    val errors: Map<AlarmRuleField, AlarmRuleFieldError>,
    val rule: AlarmRule?,
) {
    val isValid: Boolean get() = errors.isEmpty()
}

/** Provjerava formu pravila po istim pravilima kao backend (POST/PUT /api/rules), da korisnik grešku vidi odmah, a ne tek kao odgovor 400. */
object AlarmRuleValidator {
    const val MAX_GATEWAY_ID_LENGTH = 100
    const val MAX_SIGNAL_NAME_LENGTH = 200

    fun validate(form: AlarmRuleForm): AlarmRuleValidationResult {
        val errors = mutableMapOf<AlarmRuleField, AlarmRuleFieldError>()

        val gatewayId = form.gatewayId.trim()
        textError(gatewayId, MAX_GATEWAY_ID_LENGTH)?.let { errors[AlarmRuleField.GATEWAY_ID] = it }

        val signalName = form.signalName.trim()
        textError(signalName, MAX_SIGNAL_NAME_LENGTH)?.let { errors[AlarmRuleField.SIGNAL_NAME] = it }

        val threshold = parseDecimal(form.threshold, allowNegative = true)
        threshold.error?.let { errors[AlarmRuleField.THRESHOLD] = it }

        val duration = parseWholeNumber(form.durationSeconds)
        duration.error?.let { errors[AlarmRuleField.DURATION_SECONDS] = it }

        val hysteresis = parseDecimal(form.hysteresis, allowNegative = false)
        hysteresis.error?.let { errors[AlarmRuleField.HYSTERESIS] = it }

        val repeatSuppression = parseWholeNumber(form.repeatSuppressionSeconds)
        repeatSuppression.error?.let { errors[AlarmRuleField.REPEAT_SUPPRESSION_SECONDS] = it }

        if (errors.isNotEmpty()) return AlarmRuleValidationResult(errors, rule = null)

        val rule = AlarmRule(
            id = form.id,
            gatewayId = gatewayId,
            signalName = signalName,
            operator = form.operator,
            threshold = requireNotNull(threshold.value),
            durationSeconds = requireNotNull(duration.value),
            hysteresis = requireNotNull(hysteresis.value),
            severity = form.severity,
            repeatSuppressionSeconds = requireNotNull(repeatSuppression.value),
            enabled = form.enabled,
        )
        return AlarmRuleValidationResult(errors, rule)
    }

    private fun textError(value: String, maxLength: Int): AlarmRuleFieldError? = when {
        value.isEmpty() -> AlarmRuleFieldError.REQUIRED
        value.length > maxLength -> AlarmRuleFieldError.TOO_LONG
        else -> null
    }

    private class Parsed<T>(val value: T?, val error: AlarmRuleFieldError?)

    private fun parseDecimal(text: String, allowNegative: Boolean): Parsed<Double> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return Parsed(null, AlarmRuleFieldError.REQUIRED)
        val number = trimmed.replace(',', '.').toDoubleOrNull()
        return when {
            number == null || !number.isFinite() -> Parsed(null, AlarmRuleFieldError.NOT_A_NUMBER)
            !allowNegative && number < 0 -> Parsed(null, AlarmRuleFieldError.NEGATIVE)
            else -> Parsed(number, null)
        }
    }

    private fun parseWholeNumber(text: String): Parsed<Int> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return Parsed(null, AlarmRuleFieldError.REQUIRED)
        val number = trimmed.toIntOrNull()
        return when {
            number != null && number < 0 -> Parsed(null, AlarmRuleFieldError.NEGATIVE)
            number != null -> Parsed(number, null)
            trimmed.replace(',', '.').toDoubleOrNull() != null -> Parsed(null, AlarmRuleFieldError.NOT_A_WHOLE_NUMBER)
            else -> Parsed(null, AlarmRuleFieldError.NOT_A_NUMBER)
        }
    }
}