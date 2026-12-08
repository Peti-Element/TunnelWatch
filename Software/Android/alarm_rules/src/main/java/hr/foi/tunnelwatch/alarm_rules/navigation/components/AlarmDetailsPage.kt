package hr.foi.tunnelwatch.alarm_rules.navigation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.alarm_rules.R
import hr.foi.tunnelwatch.alarm_rules.ui.components.severityText
import hr.foi.tunnelwatch.alarm_rules.viewmodels.AlarmDetailsUiState
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarms.Alarm
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AlarmDetailsPage(state: AlarmDetailsUiState, onBack: () -> Unit, onRetry: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.alarm_details_back)) }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().weight(1f)) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.loadFailed -> LoadFailed(onRetry)
                state.alarm != null -> AlarmContent(state.alarm)
                else -> Text(
                    text = stringResource(R.string.alarm_details_not_active),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                )
            }
        }
    }
}

@Composable
private fun AlarmContent(alarm: Alarm) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(severityText(alarm.severity), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
        Text(alarm.signalName, style = MaterialTheme.typography.titleLarge)
        Text(alarm.valueText, style = MaterialTheme.typography.displaySmall)
        HorizontalDivider()
        DetailRow(stringResource(R.string.alarm_details_gateway), alarm.gatewayId)
        DetailRow(stringResource(R.string.alarm_details_raised_at), formatRaisedAt(alarm.raisedAt))
        if (alarm.isSimulated) {
            Text(stringResource(R.string.alarm_details_simulated), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value)
    }
}

@Composable
private fun LoadFailed(onRetry: () -> Unit){
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.alarm_details_load_error), textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRetry) { Text(stringResource(R.string.alarm_rules_retry)) }
    }
}

private val raisedAtFormatter = DateTimeFormatter.ofPattern("d.M.yyyy. HH:mm:ss")

internal fun formatRaisedAt(raisedAt: Instant, zone: ZoneId = ZoneId.systemDefault()): String = raisedAtFormatter.format(raisedAt.atZone(zone))

private val previewAlarm = Alarm(
    id = 5,
    ruleId = 1,
    gatewayId = "tdce-sim",
    signalName = "engine_coolant_temperature",
    value = 97.0,
    unit = "degC",
    severity = AlarmSeverity.CRITICAL,
    raisedAt = Instant.parse("2026-12-08T10:00:00Z"),
    isSimulated = true,
)

@Preview(showBackground = true)
@Composable
private fun AlarmDetailsPagePreview() {
    MaterialTheme { AlarmDetailsPage(AlarmDetailsUiState(alarm = previewAlarm, isLoading = false), onBack = {}, onRetry = {}) }
}

@Preview(showBackground = true)
@Composable
private fun AlarmDetailsPageNotActivePreview() {
    MaterialTheme { AlarmDetailsPage(AlarmDetailsUiState(isLoading = false, notActive = true), onBack = {}, onRetry = {}) }
}