package hr.foi.tunnelwatch.core.alarmrules

data class AlarmRuleForm(val id: Int = 0, val gatewayId: String = "", val signalName: String = "", val operator: ComparisonOperator = ComparisonOperator.GREATER_THAN, val threshold: String = "", val durationSeconds: String = "", val hysteresis: String = "", val severity: AlarmSeverity = AlarmSeverity.WARNING, val repeatSuppressionSeconds: String = "", val enabled: Boolean = true,) {
    companion object {
        fun from(rule: AlarmRule) = AlarmRuleForm(
            id = rule.id,
            gatewayId = rule.gatewayId,
            signalName = rule.signalName,
            operator = rule.operator,
            threshold = formatNumber(rule.threshold),
            durationSeconds = rule.durationSeconds.toString(),
            hysteresis = formatNumber(rule.hysteresis),
            severity = rule.severity,
            repeatSuppressionSeconds = rule.repeatSuppressionSeconds.toString(),
            enabled = rule.enabled,
        )
    }
}