package hr.foi.tunnelwatch.core.alarmrules

data class AlarmRule(val id: Int = 0, val gatewayId: String, val signalName: String, val operator: ComparisonOperator, val threshold: Double, val durationSeconds: Int, val hysteresis: Double,  val severity: AlarmSeverity,  val repeatSuppressionSeconds: Int,  val enabled: Boolean = true){
    val conditionText: String get() = "$signalName ${operator.symbol} ${formatNumber(threshold)}"
}

internal fun formatNumber(value: Double): String = if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()