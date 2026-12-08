package hr.foi.tunnelwatch.core.alarms

import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarmrules.formatNumber
import java.time.Instant

data class Alarm(
    val id: Int,
    val ruleId: Int?,
    val gatewayId: String,
    val signalName: String,
    val value: Double,
    val unit: String?,
    val severity: AlarmSeverity,
    val raisedAt: Instant,
    val isSimulated: Boolean
){
    val valueText: String get() = listOfNotNull(formatNumber(value), displayUnit(unit)).joinToString(" ")
}

internal fun displayUnit(unit: String?): String? = when(unit?.trim()){
    null, "" -> null
    "degC" -> "°C"
    "degF" -> "°F"
    else -> unit.trim()
}