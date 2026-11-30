package hr.foi.tunnelwatch.alarm_rules.ui.components

import androidx.compose.runtime.Composable
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import androidx.compose.ui.res.stringResource
import hr.foi.tunnelwatch.alarm_rules.R

@Composable
fun severityText(severity: AlarmSeverity): String = stringResource(
    when (severity) {
        AlarmSeverity.INFO -> R.string.severity_info
        AlarmSeverity.WARNING -> R.string.severity_warning
        AlarmSeverity.CRITICAL -> R.string.severity_critical
    }
)